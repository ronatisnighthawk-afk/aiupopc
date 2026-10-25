package org.dromara.portal.domain.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import org.dromara.portal.domain.PortalPromoChannel;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 推广渠道视图对象 portal_promo_channel，带推广效果统计
 */
@Data
@AutoMapper(target = PortalPromoChannel.class)
public class PortalPromoChannelVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private Long channelId;

    private String code;

    private String name;

    private String owner;

    private String contact;

    private String status;

    private String remark;

    private LocalDateTime createTime;

    /**
     * 经推广链接访问次数
     */
    private Long visitCount;

    /**
     * 访客数（去重）
     */
    private Long visitorCount;

    /**
     * 点击「了解产品」次数
     */
    private Long clickCount;

    /**
     * 咨询线索数
     */
    private Long leadCount;

    /**
     * 已成交线索数
     */
    private Long dealCount;

}
