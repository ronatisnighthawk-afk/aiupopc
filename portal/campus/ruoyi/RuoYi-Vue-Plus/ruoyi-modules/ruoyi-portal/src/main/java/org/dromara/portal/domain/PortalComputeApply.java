package org.dromara.portal.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.common.mybatis.core.domain.BaseEntity;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 算力申请表 portal_compute_apply
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("portal_compute_apply")
public class PortalComputeApply extends BaseEntity {

    /**
     * 申请ID
     */
    @TableId(value = "apply_id")
    private Long applyId;

    /**
     * 算力资源ID
     */
    private Long computeId;

    /**
     * 产品名称（提交时的快照）
     */
    private String computeName;

    /**
     * 企业名称
     */
    private String companyName;

    /**
     * 联系人
     */
    private String contactName;

    /**
     * 联系电话
     */
    private String contactPhone;

    /**
     * 数量（台）
     */
    private Integer quantity;

    /**
     * 租用时长（月）
     */
    private Integer durationMonths;

    /**
     * 用途说明
     */
    private String purpose;

    /**
     * 来源站点（提交时访问的域名，如 ai.aiupopc.cn、park.aiupopc.cn）
     */
    private String sourceHost;

    /**
     * 来源版本（park 园区版 / edu 校园版）：两版门户的申请由门户后端转到公共 AI 平台；空为平台自己的用户
     */
    private String extSource;

    /**
     * 来源版本里的用户ID
     */
    private Long extUserId;

    /**
     * 公共 AI 平台用户ID（我的申请、算力券按它查；门户转来的申请统一认证关联了才有）
     */
    private Long platformUserId;

    /**
     * 状态（0待审核 1已通过 2已驳回 3已取消）
     */
    private String status;

    /**
     * 审核意见
     */
    private String auditRemark;

    /**
     * 审核人
     */
    private Long auditBy;

    /**
     * 审核时间
     */
    private LocalDateTime auditTime;

    /**
     * 审批时用算力券抵扣的金额（元）
     */
    private BigDecimal voucherAmount;

    /**
     * 备注
     */
    private String remark;

}
