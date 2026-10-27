package org.dromara.portal.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dromara.common.core.domain.PageResult;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.portal.domain.PortalApplySummary;
import org.dromara.portal.domain.vo.PortalApplyCenterVo;
import org.dromara.portal.mapper.PortalApplyCenterMapper;
import org.dromara.portal.mapper.PortalApplySummaryMapper;
import org.dromara.portal.mapper.PortalUserSiteMapper;
import org.dromara.portal.service.IPortalApplyCenterService;
import org.dromara.portal.service.IPortalVoucherService;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 申请中心 服务层实现（公共 AI 平台）
 */
@Slf4j
@RequiredArgsConstructor
@Service
public class PortalApplyCenterServiceImpl implements IPortalApplyCenterService {

    private static final Set<String> KINDS = Set.of("office", "compute", "coop", PortalApplySummary.SETTLE, PortalApplySummary.STUDENT);
    private static final Set<String> STAGES = Set.of("todo", "doing", "done", "closed");
    private static final Set<String> SUMMARY_KINDS = Set.of(PortalApplySummary.SETTLE, PortalApplySummary.STUDENT);
    private static final Set<String> STATUSES = Set.of("0", "1", "2", "3");
    private static final Set<String> SOURCES = Set.of("ai", "park", "edu");
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final PortalApplyCenterMapper centerMapper;
    private final PortalApplySummaryMapper summaryMapper;
    private final PortalUserSiteMapper siteMapper;
    private final IPortalVoucherService voucherService;
    private final PortalNotifyService notifyService;

    @Override
    public PageResult<PortalApplyCenterVo> queryPage(String kind, String stage, String source, String keyword, PageQuery pageQuery) {
        String k = oneOf(KINDS, kind);
        String s = oneOf(STAGES, stage);
        String src = oneOf(SOURCES, source);
        String kw = StringUtils.isBlank(keyword) ? null : keyword.trim();
        int size = Math.min(Math.max(pageQuery.getPageSize() == null ? 10 : pageQuery.getPageSize(), 1), 100);
        int num = Math.max(pageQuery.getPageNum() == null ? 1 : pageQuery.getPageNum(), 1);
        long total = centerMapper.selectCount(k, s, src, kw, null);
        List<PortalApplyCenterVo> rows = total == 0 ? List.of()
            : centerMapper.selectPage(k, s, src, kw, null, (long) (num - 1) * size, size);
        fillSummaries(rows);
        return PageResult.build(rows, total);
    }

    @Override
    public Map<String, Map<String, Long>> stageCounts() {
        Map<String, Map<String, Long>> out = new LinkedHashMap<>();
        for (Map<String, Object> row : centerMapper.selectStageCounts()) {
            out.computeIfAbsent(String.valueOf(row.get("kind")), x -> new LinkedHashMap<>())
                .put(String.valueOf(row.get("stage")), ((Number) row.get("n")).longValue());
        }
        return out;
    }

    @Override
    public PageResult<PortalApplyCenterVo> queryMine(Long platformUserId, String kind, PageQuery pageQuery) {
        String k = oneOf(KINDS, kind);
        int size = Math.min(Math.max(pageQuery.getPageSize() == null ? 10 : pageQuery.getPageSize(), 1), 50);
        int num = Math.max(pageQuery.getPageNum() == null ? 1 : pageQuery.getPageNum(), 1);
        long total = centerMapper.selectCount(k, null, null, null, platformUserId);
        List<PortalApplyCenterVo> rows = total == 0 ? List.of()
            : centerMapper.selectPage(k, null, null, null, platformUserId, (long) (num - 1) * size, size);
        fillSummaries(rows);
        rows.forEach(row -> {
            // AI 办公的跟进记录是运营内部信息；其他类型的审核意见本来就给申请人看
            if ("office".equals(row.getKind())) {
                row.setNote(null);
            }
            row.setPlatformUserId(null);
        });
        return PageResult.build(rows, total);
    }

    /**
     * 入驻、学生认证：补上门户里的申请ID和发券结果
     */
    private void fillSummaries(List<PortalApplyCenterVo> rows) {
        List<Long> ids = rows.stream().filter(r -> SUMMARY_KINDS.contains(r.getKind())).map(PortalApplyCenterVo::getRefId).toList();
        if (ids.isEmpty()) {
            return;
        }
        Map<Long, PortalApplySummary> map = summaryMapper.selectByIds(ids).stream()
            .collect(Collectors.toMap(PortalApplySummary::getSummaryId, Function.identity()));
        rows.forEach(row -> {
            PortalApplySummary summary = SUMMARY_KINDS.contains(row.getKind()) ? map.get(row.getRefId()) : null;
            if (summary != null) {
                row.setExtApplyId(summary.getExtApplyId());
                row.setVoucherNote(summary.getVoucherNote());
            }
        });
    }

    @Override
    public Map<String, Object> syncSummary(String source, SummaryBody body) {
        if (body == null || oneOf(SUMMARY_KINDS, body.kind()) == null || body.extApplyId() == null || oneOf(STATUSES, body.status()) == null) {
            throw new ServiceException("申请摘要不完整");
        }
        LocalDateTime now = LocalDateTime.now();
        PortalApplySummary old = summaryMapper.selectOne(new LambdaQueryWrapper<PortalApplySummary>()
            .eq(PortalApplySummary::getSource, source)
            .eq(PortalApplySummary::getApplyKind, body.kind())
            .eq(PortalApplySummary::getExtApplyId, body.extApplyId()));
        // row 就是 old（原地更新），先记下原来的审核状态和时间，下面判断要不要通知
        String oldStatus = old == null ? null : old.getStatus();
        LocalDateTime oldAuditTime = old == null ? null : old.getAuditTime();
        PortalApplySummary row = old != null ? old : new PortalApplySummary();
        row.setSource(source);
        row.setApplyKind(body.kind());
        row.setExtApplyId(body.extApplyId());
        row.setExtUserId(body.extUserId());
        row.setPlatformUserId(body.platformUserId());
        row.setTitle(StringUtils.substring(body.title(), 0, 200));
        row.setApplicant(StringUtils.substring(body.applicant(), 0, 100));
        row.setContactPhone(StringUtils.substring(body.contactPhone(), 0, 20));
        row.setStatus(body.status());
        row.setAuditRemark(StringUtils.substring(body.auditRemark(), 0, 500));
        row.setSubmitTime(parseTime(body.submitTime()));
        row.setAuditTime(parseTime(body.auditTime()));
        row.setUpdateTime(now);
        if (body.platformUserId() != null) {
            siteMapper.touch(body.platformUserId(), source, body.extUserId());
        }
        String note = null;
        boolean retry = false;
        if ("1".equals(body.status())) {
            // 审核通过：按开启的规则自动发券（同一条规则对同一份申请只发一次，重推也不会重复发）
            String trigger = source + "_" + body.kind();
            note = voucherService.issueForEvent(trigger, source + ":" + body.kind() + ":" + body.extApplyId(),
                body.platformUserId(), row.getAuditTime());
            if (note != null && note.startsWith(PortalVoucherServiceImpl.RETRY_MARK)) {
                retry = true;
                note = note.substring(PortalVoucherServiceImpl.RETRY_MARK.length());
            }
            if (note != null) {
                row.setVoucherNote(StringUtils.substring(note, 0, 500));
            }
        }
        if (old == null) {
            row.setCreateTime(now);
            summaryMapper.insert(row);
        } else {
            summaryMapper.updateById(row);
        }
        // 审核结果变了（含第一次推来就已审完的、驳回后改了再审的）才通知；同一次审核重推不再通知（去重键带审核时间）
        if (old == null || !Objects.equals(oldStatus, row.getStatus()) || !Objects.equals(oldAuditTime, row.getAuditTime())) {
            notifyService.applyResult(row);
        }
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("note", note);
        data.put("retry", retry);
        return data;
    }

    @Override
    public int touchMembers(String source, List<Map<String, Object>> members) {
        int n = 0;
        for (Map<String, Object> member : members == null ? List.<Map<String, Object>>of() : members) {
            Long platformUserId = toLong(member.get("platformUserId"));
            if (platformUserId != null) {
                siteMapper.touch(platformUserId, source, toLong(member.get("extUserId")));
                n++;
            }
        }
        return n;
    }

    /**
     * 取值在集合里就返回它，否则（含空）返回 null（Set.of 不接受 contains(null)）
     */
    private static String oneOf(Set<String> values, String value) {
        return value != null && values.contains(value) ? value : null;
    }

    private static LocalDateTime parseTime(String text) {
        if (StringUtils.isBlank(text)) {
            return null;
        }
        try {
            return LocalDateTime.parse(text.trim().replace('T', ' ').substring(0, Math.min(19, text.trim().length())), TIME);
        } catch (DateTimeParseException | StringIndexOutOfBoundsException e) {
            return null;
        }
    }

    private static Long toLong(Object value) {
        if (value instanceof Number n) {
            return n.longValue();
        }
        try {
            return value == null || StringUtils.isBlank(value.toString()) ? null : Long.valueOf(value.toString());
        } catch (NumberFormatException e) {
            return null;
        }
    }

}
