package org.dromara.portal.domain.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import org.dromara.common.translation.annotation.Translation;
import org.dromara.common.translation.constant.TransConstant;
import org.dromara.portal.domain.PortalComputeApply;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 算力申请视图对象 portal_compute_apply
 */
@Data
@AutoMapper(target = PortalComputeApply.class)
public class PortalComputeApplyVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private Long applyId;

    private Long computeId;

    private String computeName;

    private String companyName;

    private String contactName;

    private String contactPhone;

    private Integer quantity;

    private Integer durationMonths;

    private String purpose;

    /**
     * 来源站点（提交时访问的域名）
     */
    private String sourceHost;

    /**
     * 来源版本（park / edu，空为平台自己的用户）
     */
    private String extSource;

    /**
     * 来源版本里的用户ID
     */
    private Long extUserId;

    /**
     * 公共 AI 平台用户ID（算力券按它查）
     */
    private Long platformUserId;

    private String status;

    private String auditRemark;

    private Long auditBy;

    /**
     * 审核人名称
     */
    @Translation(type = TransConstant.USER_ID_TO_NAME, mapper = "auditBy")
    private String auditByName;

    private LocalDateTime auditTime;

    /**
     * 审批时用算力券抵扣的金额（元）
     */
    private BigDecimal voucherAmount;

    private Long createBy;

    /**
     * 申请人账号
     */
    @Translation(type = TransConstant.USER_ID_TO_NAME, mapper = "createBy")
    private String createByName;

    private LocalDateTime createTime;

}
