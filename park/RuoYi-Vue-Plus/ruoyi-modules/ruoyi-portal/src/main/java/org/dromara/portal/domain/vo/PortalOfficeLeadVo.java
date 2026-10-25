package org.dromara.portal.domain.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import org.dromara.common.translation.annotation.Translation;
import org.dromara.common.translation.constant.TransConstant;
import org.dromara.portal.domain.PortalOfficeLead;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * AI 办公咨询线索视图对象 portal_office_lead
 */
@Data
@AutoMapper(target = PortalOfficeLead.class)
public class PortalOfficeLeadVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private Long leadId;

    private Long productId;

    private String productName;

    private String leadType;

    private String companyName;

    private String contactName;

    private String contactPhone;

    private Integer seats;

    private String message;

    private String refCode;

    /**
     * 推广渠道名称（后台列表按编码补上）
     */
    private String refName;

    /**
     * 来源站点
     */
    private String sourceHost;

    private String status;

    private String followNote;

    private Long followBy;

    /**
     * 最近跟进人名称
     */
    @Translation(type = TransConstant.USER_ID_TO_NAME, mapper = "followBy")
    private String followByName;

    private LocalDateTime followTime;

    private Long createBy;

    /**
     * 提交账号
     */
    @Translation(type = TransConstant.USER_ID_TO_NAME, mapper = "createBy")
    private String createByName;

    private LocalDateTime createTime;

}
