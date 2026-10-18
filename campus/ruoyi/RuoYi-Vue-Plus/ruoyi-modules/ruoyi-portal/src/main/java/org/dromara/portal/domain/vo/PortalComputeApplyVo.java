package org.dromara.portal.domain.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import org.dromara.common.translation.annotation.Translation;
import org.dromara.common.translation.constant.TransConstant;
import org.dromara.portal.domain.PortalComputeApply;

import java.io.Serial;
import java.io.Serializable;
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

    private String status;

    private String auditRemark;

    private Long auditBy;

    /**
     * 审核人名称
     */
    @Translation(type = TransConstant.USER_ID_TO_NAME, mapper = "auditBy")
    private String auditByName;

    private LocalDateTime auditTime;

    private Long createBy;

    /**
     * 申请人账号
     */
    @Translation(type = TransConstant.USER_ID_TO_NAME, mapper = "createBy")
    private String createByName;

    private LocalDateTime createTime;

}
