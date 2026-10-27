package org.dromara.portal.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 站内消息 portal_message（只在公共 AI 平台记，收件人是平台用户；多数由审核、记账等后台动作写入，所以不继承 BaseEntity）
 */
@Data
@TableName("portal_message")
public class PortalMessage implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    public static final String APPLY = "apply";
    public static final String WALLET = "wallet";

    public static final String UNREAD = "0";
    public static final String READ = "1";

    /**
     * 消息ID
     */
    @TableId(value = "message_id")
    private Long messageId;

    /**
     * 收件人（公共 AI 平台用户ID）
     */
    private Long userId;

    /**
     * 类别（apply 申请进度 wallet 钱包与券）
     */
    private String category;

    /**
     * 事件（apply_result、apply_progress、voucher_issued、voucher_expiring、voucher_voided）
     */
    private String event;

    /**
     * 标题
     */
    private String title;

    /**
     * 正文
     */
    private String content;

    /**
     * 点开去哪（AI 平台的站内地址）
     */
    private String link;

    /**
     * 去重键：同一事件只通知一次
     */
    private String refKey;

    /**
     * 已读（0未读 1已读）
     */
    private String readFlag;

    /**
     * 读取时间
     */
    private LocalDateTime readTime;

    /**
     * 通知时间
     */
    private LocalDateTime createTime;

}
