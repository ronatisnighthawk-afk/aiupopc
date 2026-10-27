package org.dromara.portal.domain.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import org.dromara.portal.domain.PortalMessage;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 站内消息视图对象 portal_message（用户「我的 → 消息」和运营后台共用；给用户看时去掉收件人和去重键）
 */
@Data
@AutoMapper(target = PortalMessage.class)
public class PortalMessageVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private Long messageId;

    private Long userId;

    /**
     * 收件人账号（后台展示）
     */
    private String userName;

    /**
     * 收件人手机号（后台展示）
     */
    private String phone;

    private String category;

    private String event;

    private String title;

    private String content;

    private String link;

    private String refKey;

    private String readFlag;

    private LocalDateTime readTime;

    private LocalDateTime createTime;

    /**
     * 这条消息的短信状态（后台展示，没有短信为空）
     */
    private String smsStatus;

}
