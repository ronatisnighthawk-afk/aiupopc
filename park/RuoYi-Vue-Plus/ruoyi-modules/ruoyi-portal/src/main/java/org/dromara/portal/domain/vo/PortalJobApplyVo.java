package org.dromara.portal.domain.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import org.dromara.common.translation.annotation.Translation;
import org.dromara.common.translation.constant.TransConstant;
import org.dromara.portal.domain.PortalJobApply;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 岗位投递视图对象 portal_job_apply
 */
@Data
@AutoMapper(target = PortalJobApply.class)
public class PortalJobApplyVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private Long applyId;

    private Long jobId;

    private String jobTitle;

    private String company;

    private String name;

    private String phone;

    private String email;

    private String education;

    private String school;

    private String major;

    private String graduationYear;

    private String selfIntro;

    private String resumeUrl;

    private String status;

    private String auditRemark;

    private Long auditBy;

    /**
     * 处理人名称
     */
    @Translation(type = TransConstant.USER_ID_TO_NAME, mapper = "auditBy")
    private String auditByName;

    private LocalDateTime auditTime;

    private Long createBy;

    /**
     * 投递账号
     */
    @Translation(type = TransConstant.USER_ID_TO_NAME, mapper = "createBy")
    private String createByName;

    private LocalDateTime createTime;

}
