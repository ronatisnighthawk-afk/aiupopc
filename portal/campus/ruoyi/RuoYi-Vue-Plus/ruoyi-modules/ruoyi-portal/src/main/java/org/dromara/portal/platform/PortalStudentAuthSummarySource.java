package org.dromara.portal.platform;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.portal.domain.PortalApplySummary;
import org.dromara.portal.domain.PortalStudentAuth;
import org.dromara.portal.mapper.PortalStudentAuthMapper;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 学生认证（校园版）的摘要，推给平台申请中心；平台返回的自动发券结果记在额度发放状态上（学生在认证页看得到）
 */
@RequiredArgsConstructor
@Component
public class PortalStudentAuthSummarySource implements ApplySummarySource {

    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final String QUOTA_GRANTED = "1";
    private static final String QUOTA_FAILED = "2";

    private final PortalStudentAuthMapper mapper;

    @Override
    public String kind() {
        return PortalApplySummary.STUDENT;
    }

    @Override
    public Map<String, Object> summaryOf(Long authId) {
        PortalStudentAuth auth = mapper.selectById(authId);
        if (auth == null) {
            return null;
        }
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("extApplyId", auth.getAuthId());
        out.put("extUserId", auth.getCreateBy() != null && auth.getCreateBy() > 0 ? auth.getCreateBy() : null);
        out.put("title", StringUtils.isBlank(auth.getCollege()) ? auth.getSchool() : auth.getSchool() + " · " + auth.getCollege());
        out.put("applicant", auth.getRealName());
        out.put("contactPhone", auth.getContactPhone());
        out.put("status", auth.getStatus());
        out.put("auditRemark", auth.getAuditRemark());
        out.put("submitTime", format(auth.getCreateTime()));
        out.put("auditTime", format(auth.getAuditTime()));
        return out;
    }

    @Override
    public List<Long> pending(int limit) {
        return mapper.selectList(new LambdaQueryWrapper<PortalStudentAuth>()
                .select(PortalStudentAuth::getAuthId)
                .and(w -> w.isNull(PortalStudentAuth::getPlatformSync).or().eq(PortalStudentAuth::getPlatformSync, "0"))
                .orderByAsc(PortalStudentAuth::getAuthId)
                .last("limit " + Math.max(1, limit)))
            .stream().map(PortalStudentAuth::getAuthId).toList();
    }

    @Override
    public void synced(Long authId, String note, boolean done) {
        LambdaUpdateWrapper<PortalStudentAuth> update = new LambdaUpdateWrapper<PortalStudentAuth>()
            .eq(PortalStudentAuth::getAuthId, authId)
            .set(PortalStudentAuth::getPlatformSync, done ? "1" : "0");
        if (StringUtils.isNotBlank(note)) {
            // 自动发券结果：发出了记「已发放」，没发成（发放失败、没有关联 AI 平台账号）记「发放失败」并写原因
            update.set(PortalStudentAuth::getQuotaStatus, done && note.startsWith("已自动发放") ? QUOTA_GRANTED : QUOTA_FAILED)
                .set(PortalStudentAuth::getQuotaRemark, StringUtils.substring(note, 0, 500));
        }
        // 实体传 null：不动更新人、更新时间
        mapper.update(null, update);
    }

    private static String format(LocalDateTime time) {
        return time == null ? null : time.format(TIME);
    }

}
