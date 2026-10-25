package org.dromara.portal.domain.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import org.dromara.common.translation.annotation.Translation;
import org.dromara.common.translation.constant.TransConstant;
import org.dromara.portal.domain.PortalCooperationApply;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 合作申请视图对象 portal_cooperation_apply
 */
@Data
@AutoMapper(target = PortalCooperationApply.class)
public class PortalCooperationApplyVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private Long applyId;

    private String coopType;

    private String orgName;

    private String contactName;

    private String contactPhone;

    private String email;

    private String content;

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
     * 申请人账号
     */
    @Translation(type = TransConstant.USER_ID_TO_NAME, mapper = "createBy")
    private String createByName;

    private LocalDateTime createTime;

}
