package org.dromara.portal.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.common.mybatis.core.domain.BaseEntity;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 兑换码表 portal_redeem_code：运营后台生成，用户兑换后金额充进自己的 Token 账号
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("portal_redeem_code")
public class PortalRedeemCode extends BaseEntity {

    /**
     * 兑换码ID
     */
    @TableId(value = "code_id")
    private Long codeId;

    /**
     * 兑换码（XXXX-XXXX-XXXX-XXXX）
     */
    private String code;

    /**
     * 批次号（同一次生成的一批）
     */
    private String batchNo;

    /**
     * 批次名称
     */
    private String batchName;

    /**
     * 面值（元）
     */
    private BigDecimal amount;

    /**
     * 状态（0未使用 1已使用 2已作废）
     */
    private String status;

    /**
     * 兑换截止时间，空为不限
     */
    private LocalDateTime expireTime;

    /**
     * 兑换用户
     */
    private Long usedBy;

    /**
     * 兑换用户来自的版本（park 园区版 / edu 校园版，此时 usedBy 是该版本的用户ID）；空为本平台的用户
     */
    private String usedSource;

    /**
     * 其他版本用户的账号名称快照（本平台的用户按 usedBy 翻译）
     */
    private String usedName;

    /**
     * 兑换时间
     */
    private LocalDateTime usedTime;

    /**
     * 充进 Token 账号的额度（500000 = 1 美元）
     */
    private Long usedQuota;

    /**
     * 客户备注（交付企业客户时可见，如合同号、客户名；同一次生成写入同一备注）
     */
    private String remark;

}
