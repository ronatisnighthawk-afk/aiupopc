package org.dromara.portal.domain.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import org.dromara.portal.domain.PortalSmsLog;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 通知短信发送记录视图对象 portal_sms_log（运营后台「消息通知 → 短信记录」）
 */
@Data
@AutoMapper(target = PortalSmsLog.class)
public class PortalSmsLogVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private Long logId;

    private Long messageId;

    private Long userId;

    /**
     * 收件人账号
     */
    private String userName;

    private String phone;

    private String event;

    /**
     * 对应站内消息的标题
     */
    private String title;

    private String templateKey;

    private String templateId;

    private String params;

    private String status;

    private String bizId;

    private String errorMsg;

    private Integer tryCount;

    private LocalDateTime sendTime;

    private LocalDateTime createTime;

}
