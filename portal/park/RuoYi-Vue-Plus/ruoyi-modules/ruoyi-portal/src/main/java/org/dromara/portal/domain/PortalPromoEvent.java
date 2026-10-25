package org.dromara.portal.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 推广访问与点击记录 portal_promo_event（匿名访问也会记录，所以不继承 BaseEntity）
 */
@Data
@TableName("portal_promo_event")
public class PortalPromoEvent implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 经推广链接访问门户
     */
    public static final String VISIT = "visit";

    /**
     * 点击「了解产品」跳转厂商页面
     */
    public static final String CLICK = "click";

    /**
     * 记录ID
     */
    @TableId(value = "event_id")
    private Long eventId;

    /**
     * 类型（visit / click）
     */
    private String eventType;

    /**
     * 推广渠道编码
     */
    private String refCode;

    /**
     * 产品ID（click 时）
     */
    private Long productId;

    /**
     * 已登录时的用户ID
     */
    private Long userId;

    /**
     * 访客标识：IP 与浏览器信息的摘要，不存原始 IP，用于去重统计
     */
    private String visitor;

    /**
     * 访问页面
     */
    private String page;

    /**
     * 时间
     */
    private LocalDateTime createTime;

}
