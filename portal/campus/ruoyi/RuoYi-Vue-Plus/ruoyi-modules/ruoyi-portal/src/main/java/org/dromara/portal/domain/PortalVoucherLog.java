package org.dromara.portal.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 券流水 portal_voucher_log：发放、模型券使用、算力券抵扣、作废，券补报表按它统计（多数是记账任务写的，所以不继承 BaseEntity）
 */
@Data
@TableName("portal_voucher_log")
public class PortalVoucherLog implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    public static final String ISSUE = "issue";
    public static final String USE = "use";
    public static final String DEDUCT = "deduct";
    public static final String VOID = "void";

    /**
     * 流水ID
     */
    @TableId(value = "log_id")
    private Long logId;

    /**
     * 券ID
     */
    private Long voucherId;

    /**
     * 持券人
     */
    private Long userId;

    /**
     * 券种（1模型券 2算力券）
     */
    private String voucherType;

    /**
     * 记入版本
     */
    private String edition;

    /**
     * 类型（issue / use / deduct / void）
     */
    private String eventType;

    /**
     * 额度（模型券）
     */
    private Long quota;

    /**
     * 金额（元）
     */
    private BigDecimal amount;

    /**
     * 关联（批次号、算力申请ID等）
     */
    private String ref;

    /**
     * 时间
     */
    private LocalDateTime createTime;

    /**
     * 说明
     */
    private String remark;

}
