package org.dromara.portal.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.common.mybatis.core.domain.BaseEntity;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 券种与发放规则 portal_voucher_rule：券名称、券种、面值、有效期、用途，以及门户审核通过时要不要自动发
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("portal_voucher_rule")
public class PortalVoucherRule extends BaseEntity {

    /**
     * 只用于批量发放
     */
    public static final String TRIGGER_NONE = "none";

    /**
     * 规则ID
     */
    @TableId(value = "rule_id")
    private Long ruleId;

    /**
     * 券名称（用户在钱包里看到的名字）
     */
    private String ruleName;

    /**
     * 券种（1模型券 2算力券）
     */
    private String voucherType;

    /**
     * 每张面值（元）
     */
    private BigDecimal amount;

    /**
     * 有效期（天，从发放时算）
     */
    private Integer validDays;

    /**
     * 用途说明
     */
    private String scopeNote;

    /**
     * 自动发放时机（none / park_settle / edu_student / edu_settle）
     */
    private String triggerEvent;

    /**
     * 自动发放（0开启 1关闭）
     */
    private String status;

    /**
     * 最近一次开启自动发放的时间：只给这之后审核通过的发
     */
    private LocalDateTime enableTime;

    /**
     * 排序
     */
    private Integer sort;

    /**
     * 备注
     */
    private String remark;

}
