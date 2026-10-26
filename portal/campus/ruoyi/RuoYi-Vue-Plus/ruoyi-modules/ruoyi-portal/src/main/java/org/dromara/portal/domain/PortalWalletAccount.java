package org.dromara.portal.domain;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 钱包记账水位 portal_wallet_account：Token 超市的累计用量（used_quota）已经摊到券上的部分，每人一行，记账时行锁
 */
@Data
@TableName("portal_wallet_account")
public class PortalWalletAccount implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 公共 AI 平台用户ID
     */
    @TableId(value = "user_id", type = IdType.INPUT)
    private Long userId;

    /**
     * Token 超市账号ID
     */
    private Long newapiUserId;

    /**
     * 已经摊到券上的累计用量
     */
    private Long usedQuotaSeen;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;

}
