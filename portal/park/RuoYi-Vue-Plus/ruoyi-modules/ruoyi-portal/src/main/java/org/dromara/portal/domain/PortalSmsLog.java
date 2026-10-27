package org.dromara.portal.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 通知短信发送记录 portal_sms_log：一条站内消息最多一条，模板号没配时记「空跑」（只在公共 AI 平台）
 */
@Data
@TableName("portal_sms_log")
public class PortalSmsLog implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    public static final String PENDING = "0";
    public static final String SUBMITTED = "1";
    public static final String DRY_RUN = "2";
    public static final String FAILED = "3";
    public static final String NO_PHONE = "4";
    public static final String TEST_PHONE = "5";

    /**
     * 记录ID
     */
    @TableId(value = "log_id")
    private Long logId;

    /**
     * 对应的站内消息
     */
    private Long messageId;

    /**
     * 收件人（公共 AI 平台用户ID）
     */
    private Long userId;

    /**
     * 手机号（通知时账号绑定的手机号）
     */
    private String phone;

    /**
     * 事件
     */
    private String event;

    /**
     * 模板用途（approved 审核通过 rejected 审核未通过）
     */
    private String templateKey;

    /**
     * 阿里云模板号（空跑时为空）
     */
    private String templateId;

    /**
     * 模板变量（JSON）
     */
    private String params;

    /**
     * 状态（0待发送 1已提交 2空跑 3失败 4不发：没有手机号 5不发：测试号码）
     */
    private String status;

    /**
     * 阿里云回执号（BizId）
     */
    private String bizId;

    /**
     * 失败原因
     */
    private String errorMsg;

    /**
     * 已尝试发送次数
     */
    private Integer tryCount;

    /**
     * 最近一次发送时间
     */
    private LocalDateTime sendTime;

    /**
     * 创建时间
     */
    private LocalDateTime createTime;

}
