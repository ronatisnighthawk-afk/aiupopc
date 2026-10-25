package org.dromara.portal.domain;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 门户账号与公共 AI 平台账号的关联 portal_account_link
 * <p>
 * 统一认证下，账号（手机号、密码）由 AI 平台管理；门户为每个平台用户保留一个本地账号，挂本门户的业务数据。
 */
@Data
@TableName("portal_account_link")
public class PortalAccountLink implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 本门户的用户 ID
     */
    @TableId(value = "user_id", type = IdType.INPUT)
    private Long userId;

    /**
     * 公共 AI 平台的用户 ID
     */
    private Long platformUserId;

    /**
     * 关联时平台账号的手机号
     */
    private String phone;

    private LocalDateTime createTime;

    /**
     * 最近一次统一登录时间
     */
    private LocalDateTime updateTime;

}
