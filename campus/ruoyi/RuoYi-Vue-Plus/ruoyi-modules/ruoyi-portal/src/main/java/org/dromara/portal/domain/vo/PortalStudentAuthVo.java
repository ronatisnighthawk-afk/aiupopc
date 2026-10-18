package org.dromara.portal.domain.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import org.dromara.common.translation.annotation.Translation;
import org.dromara.common.translation.constant.TransConstant;
import org.dromara.portal.domain.PortalStudentAuth;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 学生认证视图对象 portal_student_auth
 */
@Data
@AutoMapper(target = PortalStudentAuth.class)
public class PortalStudentAuthVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private Long authId;

    private String realName;

    private String school;

    private String college;

    private String degree;

    private Integer entryYear;

    private String chsiCode;

    private String contactPhone;

    private String track;

    private String status;

    private String auditRemark;

    private Long auditBy;

    /**
     * 审核人名称
     */
    @Translation(type = TransConstant.USER_ID_TO_NAME, mapper = "auditBy")
    private String auditByName;

    private LocalDateTime auditTime;

    private String quotaStatus;

    private String quotaRemark;

    private Long createBy;

    /**
     * 申请人账号
     */
    @Translation(type = TransConstant.USER_ID_TO_NAME, mapper = "createBy")
    private String createByName;

    private LocalDateTime createTime;

}
