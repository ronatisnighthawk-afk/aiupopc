package org.dromara.portal.service.impl;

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
import org.springframework.dao.DuplicateKeyException;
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
        PortalApplySummary old = findSummary(source, body);
        // 同一份摘要再推：不写行、不发券、不通知，把上次的发券说明原样返回
        if (isReplay(old, body)) {
            return syncResult(storedNote(old), false, true);
        }
        try {
            return writeSummary(source, body, old);
        } catch (DuplicateKeyException e) {
            // 两笔同时第一次推：唯一键拦住第二笔，按已经写下的那行再判一次
            PortalApplySummary raced = findSummary(source, body);
            if (raced == null) {
                throw e;
            }
            if (isReplay(raced, body)) {
                return syncResult(storedNote(raced), false, true);
            }
            return writeSummary(source, body, raced);
        }
    }

    /**
     * 写入或更新一条摘要。审核通过才发券；状态或审核时间变了才通知
     */
    private Map<String, Object> writeSummary(String source, SummaryBody body, PortalApplySummary old) {
        LocalDateTime now = LocalDateTime.now();
        // row 就是 old（原地更新），先记下原来的审核状态和时间，下面判断要不要通知
        String oldStatus = old == null ? null : old.getStatus();
        LocalDateTime oldAuditTime = old == null ? null : old.getAuditTime();
        boolean replay = sameSummary(old, body);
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
        // 内容没变时不再刷新「最近一次进入」（补推发券不算用户又进了一次门户）。放在写入成功之后，
        // 并发插入被唯一键拦住时不会给失败的那一笔再记一次进入
        if (body.platformUserId() != null && !replay) {
            siteMapper.touch(body.platformUserId(), source, body.extUserId());
        }
        // 审核结果变了（含第一次推来就已审完的、驳回后改了再审的）才通知；同一次审核重推不再通知（去重键带审核时间）
        if (old == null || !Objects.equals(oldStatus, row.getStatus()) || !Objects.equals(oldAuditTime, row.getAuditTime())) {
            notifyService.applyResult(row);
        }
        return syncResult(note, retry, false);
    }

    private PortalApplySummary findSummary(String source, SummaryBody body) {
        return summaryMapper.selectByBizKey(source, body.kind(), body.extApplyId());
    }

    /**
     * 幂等键已经对上，摘要内容也没变，并且不用补发券
     */
    private static boolean isReplay(PortalApplySummary old, SummaryBody body) {
        return sameSummary(old, body) && !voucherRetry(old);
    }

    /**
     * 和库里的行比的是截断、解析之后的内容，和写入时同一套规则
     */
    private static boolean sameSummary(PortalApplySummary row, SummaryBody body) {
        if (row == null) {
            return false;
        }
        return Objects.equals(row.getExtUserId(), body.extUserId())
            && Objects.equals(row.getPlatformUserId(), body.platformUserId())
            && Objects.equals(row.getTitle(), StringUtils.substring(body.title(), 0, 200))
            && Objects.equals(row.getApplicant(), StringUtils.substring(body.applicant(), 0, 100))
            && Objects.equals(row.getContactPhone(), StringUtils.substring(body.contactPhone(), 0, 20))
            && Objects.equals(row.getStatus(), body.status())
            && Objects.equals(row.getAuditRemark(), StringUtils.substring(body.auditRemark(), 0, 500))
            && Objects.equals(row.getSubmitTime(), parseTime(body.submitTime()))
            && Objects.equals(row.getAuditTime(), parseTime(body.auditTime()));
    }

    /**
     * 上次审核通过的自动发券没成功：门户会原样再推，这次还要再试，不能当成已经处理完
     */
    private static boolean voucherRetry(PortalApplySummary row) {
        return row != null && "1".equals(row.getStatus()) && row.getVoucherNote() != null
            && row.getVoucherNote().contains(PortalVoucherServiceImpl.RETRY_HINT);
    }

    /**
     * 重复推送时带回上次的发券说明。没发过券（待审核、驳回、取消）说明为空
     */
    private static String storedNote(PortalApplySummary row) {
        return row != null && "1".equals(row.getStatus()) ? row.getVoucherNote() : null;
    }

    private static Map<String, Object> syncResult(String note, boolean retry, boolean duplicate) {
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("note", note);
        data.put("retry", retry);
        data.put("duplicate", duplicate);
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
