package org.dromara.portal.platform;

import java.util.List;
import java.util.Map;

/**
 * 推给公共 AI 平台申请中心的一类门户申请（入驻申请、学生认证）。实现类只管读本门户的表、记推送结果，
 * 推送、补推由 {@link PortalApplySync} 统一做。
 */
public interface ApplySummarySource {

    /**
     * 申请类型（settle / student）
     */
    String kind();

    /**
     * 一份申请的摘要：extApplyId、extUserId、title、applicant、contactPhone、status、auditRemark、submitTime、auditTime；
     * 不存在返回 null
     */
    Map<String, Object> summaryOf(Long applyId);

    /**
     * 还没推成功的申请ID（启动时和下一次推送成功后补推）
     */
    List<Long> pending(int limit);

    /**
     * 推送有了结果：note 是平台返回的发券说明（可能为空）；done 为 false 表示平台发券失败、要稍后重推（保留「未推送」）
     */
    void synced(Long applyId, String note, boolean done);

}
