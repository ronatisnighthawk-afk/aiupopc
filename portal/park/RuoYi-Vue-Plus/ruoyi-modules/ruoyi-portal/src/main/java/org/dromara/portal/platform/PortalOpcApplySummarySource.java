package org.dromara.portal.platform;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.portal.domain.PortalApplySummary;
import org.dromara.portal.domain.PortalOpcApply;
import org.dromara.portal.mapper.PortalOpcApplyMapper;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 入驻申请（园区版）/ 加入申请（校园版）的摘要，推给平台申请中心
 */
@RequiredArgsConstructor
@Component
public class PortalOpcApplySummarySource implements ApplySummarySource {

    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final PortalOpcApplyMapper mapper;

    @Override
    public String kind() {
        return PortalApplySummary.SETTLE;
    }

    @Override
    public Map<String, Object> summaryOf(Long applyId) {
        PortalOpcApply apply = mapper.selectById(applyId);
        if (apply == null) {
            return null;
        }
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("extApplyId", apply.getApplyId());
        out.put("extUserId", apply.getCreateBy() != null && apply.getCreateBy() > 0 ? apply.getCreateBy() : null);
        out.put("title", apply.getProjectName());
        out.put("applicant", StringUtils.isBlank(apply.getCompanyName()) ? apply.getApplicantName()
            : apply.getApplicantName() + "（" + apply.getCompanyName() + "）");
        out.put("contactPhone", apply.getContactPhone());
        out.put("status", apply.getStatus());
        out.put("auditRemark", apply.getAuditRemark());
        out.put("submitTime", format(apply.getCreateTime()));
        out.put("auditTime", format(apply.getAuditTime()));
        return out;
    }

    @Override
    public List<Long> pending(int limit) {
        return mapper.selectList(new LambdaQueryWrapper<PortalOpcApply>()
                .select(PortalOpcApply::getApplyId)
                .and(w -> w.isNull(PortalOpcApply::getPlatformSync).or().eq(PortalOpcApply::getPlatformSync, "0"))
                .orderByAsc(PortalOpcApply::getApplyId)
                .last("limit " + Math.max(1, limit)))
            .stream().map(PortalOpcApply::getApplyId).toList();
    }

    @Override
    public void synced(Long applyId, String note, boolean done) {
        // 实体传 null：只改这一列，不动更新人、更新时间
        mapper.update(null, new LambdaUpdateWrapper<PortalOpcApply>()
            .eq(PortalOpcApply::getApplyId, applyId)
            .set(PortalOpcApply::getPlatformSync, done ? "1" : "0"));
    }

    private static String format(LocalDateTime time) {
        return time == null ? null : time.format(TIME);
    }

}
