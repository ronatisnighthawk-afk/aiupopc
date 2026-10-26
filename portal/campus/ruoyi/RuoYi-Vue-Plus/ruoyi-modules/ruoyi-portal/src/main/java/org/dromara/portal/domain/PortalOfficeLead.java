package org.dromara.portal.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.common.mybatis.core.domain.BaseEntity;

import java.time.LocalDateTime;

/**
 * AI 办公咨询线索表 portal_office_lead
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("portal_office_lead")
public class PortalOfficeLead extends BaseEntity {

    /**
     * 线索ID
     */
    @TableId(value = "lead_id")
    private Long leadId;

    /**
     * 产品ID
     */
    private Long productId;

    /**
     * 产品名称（提交时的快照）
     */
    private String productName;

    /**
     * 咨询类型（1申请试用 2采购咨询）
     */
    private String leadType;

    /**
     * 单位名称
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
     * 预计使用人数
     */
    private Integer seats;

    /**
     * 需求说明
     */
    private String message;

    /**
     * 推广渠道编码（来自推广链接）
     */
    private String refCode;

    /**
     * 来源站点（提交时访问的域名，如 ai.aiupopc.cn、park.aiupopc.cn）
     */
    private String sourceHost;

    /**
     * 来源版本（park 园区版 / edu 校园版）：两版门户的咨询由门户后端转到公共 AI 平台；空为平台自己的用户
     */
    private String extSource;

    /**
     * 来源版本里的用户ID
     */
    private Long extUserId;

    /**
     * 公共 AI 平台用户ID（我的申请按它查；门户转来的线索统一认证关联了才有）
     */
    private Long platformUserId;

    /**
     * 状态（0新线索 1跟进中 2已试用 3已成交 4无效）
     */
    private String status;

    /**
     * 跟进记录
     */
    private String followNote;

    /**
     * 最近跟进人
     */
    private Long followBy;

    /**
     * 最近跟进时间
     */
    private LocalDateTime followTime;

    /**
     * 备注
     */
    private String remark;

}
