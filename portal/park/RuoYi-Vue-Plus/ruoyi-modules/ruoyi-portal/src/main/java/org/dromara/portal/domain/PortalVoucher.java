package org.dromara.portal.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.common.mybatis.core.domain.BaseEntity;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 用户的券 portal_voucher（只在公共 AI 平台记账，持券人是平台用户）
 * <p>
 * 模型券：发放时额度充进 Token 余额，之后按用量「先到期先扣」摊到券上得到剩余；到期回收 min(券剩余, 当前余额)。
 * 算力券：不进 Token 余额，运营审批算力申请时选择用券抵扣。
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("portal_voucher")
public class PortalVoucher extends BaseEntity {

    public static final String MODEL = "1";
    public static final String COMPUTE = "2";

    public static final String AVAILABLE = "0";
    public static final String USED_UP = "1";
    public static final String EXPIRED = "2";
    public static final String VOIDED = "3";

    /**
     * 券ID
     */
    @TableId(value = "voucher_id")
    private Long voucherId;

    /**
     * 持券人（公共 AI 平台用户ID）
     */
    private Long userId;

    /**
     * 券种（1模型券 2算力券）
     */
    private String voucherType;

    /**
     * 券名称（发放时的快照）
     */
    private String voucherName;

    /**
     * 面值（元）
     */
    private BigDecimal amount;

    /**
     * 模型券：充进 Token 账号的额度
     */
    private Long quota;

    /**
     * 模型券：剩余额度
     */
    private Long remainQuota;

    /**
     * 剩余金额（元）：算力券直接记账，模型券由剩余额度折算
     */
    private BigDecimal remainAmount;

    /**
     * 用途说明（发放时的快照）
     */
    private String scopeNote;

    /**
     * 状态（0可用 1已用完 2已过期 3已作废）
     */
    private String status;

    /**
     * 到期时间
     */
    private LocalDateTime expireTime;

    /**
     * 发放方式（auto 审核通过自动发放 batch 批量发放）
     */
    private String source;

    /**
     * 记入版本（park / edu / ai）
     */
    private String edition;

    /**
     * 发放规则
     */
    private Long ruleId;

    /**
     * 批量发放批次号
     */
    private String batchNo;

    /**
     * 自动发放的来源（如 park:settle:申请ID）
     */
    private String refKey;

    /**
     * 模型券作废时实际回收的额度
     */
    private Long voidQuota;

    /**
     * 作废金额（元）
     */
    private BigDecimal voidAmount;

    /**
     * 作废时间
     */
    private LocalDateTime voidTime;

    /**
     * 备注
     */
    private String remark;

}
