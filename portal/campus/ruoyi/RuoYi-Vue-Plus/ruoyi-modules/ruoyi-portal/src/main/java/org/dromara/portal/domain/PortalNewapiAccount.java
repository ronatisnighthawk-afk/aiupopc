package org.dromara.portal.domain;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 门户用户在 Token 平台（new-api）的账号 portal_newapi_account
 * <p>
 * 门户账号是唯一身份；Token 平台账号由系统自动开通，用户不需要知道它的密码。
 * 密码和令牌加密保存。
 */
@Data
@TableName("portal_newapi_account")
public class PortalNewapiAccount implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 门户用户 ID
     */
    @TableId(value = "user_id", type = IdType.INPUT)
    private Long userId;

    /**
     * Token 平台用户 ID
     */
    private Long newapiUserId;

    /**
     * Token 平台用户名
     */
    private String newapiUsername;

    /**
     * Token 平台密码（加密）
     */
    private String passwordEnc;

    /**
     * 令牌 key（加密）
     */
    private String tokenKeyEnc;

    /**
     * 开通时赠送的体验额度（额度单位）
     */
    private Long trialQuota;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;

}
