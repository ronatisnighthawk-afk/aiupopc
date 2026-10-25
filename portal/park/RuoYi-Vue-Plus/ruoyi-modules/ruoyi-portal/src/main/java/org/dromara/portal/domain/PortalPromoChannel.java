package org.dromara.portal.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.common.mybatis.core.domain.BaseEntity;

/**
 * 推广渠道表 portal_promo_channel
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("portal_promo_channel")
public class PortalPromoChannel extends BaseEntity {

    /**
     * 渠道ID
     */
    @TableId(value = "channel_id")
    private Long channelId;

    /**
     * 渠道编码（推广链接里的 ref）
     */
    private String code;

    /**
     * 渠道名称
     */
    private String name;

    /**
     * 推广人 / 负责人
     */
    private String owner;

    /**
     * 联系方式
     */
    private String contact;

    /**
     * 状态（0正常 1停用）
     */
    private String status;

    /**
     * 备注
     */
    private String remark;

}
