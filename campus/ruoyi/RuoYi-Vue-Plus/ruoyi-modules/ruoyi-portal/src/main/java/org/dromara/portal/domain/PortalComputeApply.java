package org.dromara.portal.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.common.mybatis.core.domain.BaseEntity;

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
     * 备注
     */
    private String remark;

}
