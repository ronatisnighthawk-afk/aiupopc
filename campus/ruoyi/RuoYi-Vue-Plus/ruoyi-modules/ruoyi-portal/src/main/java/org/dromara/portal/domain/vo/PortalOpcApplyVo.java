package org.dromara.portal.domain.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import org.dromara.common.translation.annotation.Translation;
import org.dromara.common.translation.constant.TransConstant;
import org.dromara.portal.domain.PortalOpcApply;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * OPC 入驻申请视图对象 portal_opc_apply
 */
@Data
@AutoMapper(target = PortalOpcApply.class)
public class PortalOpcApplyVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private Long applyId;

    private String applicantName;

    private String contactPhone;

    private String email;

    private String entityType;

    private String companyName;

    private String creditCode;

    private String industry;

    private String settleType;

    private Integer teamSize;

    private String projectName;

    private String projectIntro;

    private String serviceNeeds;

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
