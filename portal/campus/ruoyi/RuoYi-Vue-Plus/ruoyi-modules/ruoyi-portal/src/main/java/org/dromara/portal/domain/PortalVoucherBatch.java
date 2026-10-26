package org.dromara.portal.domain;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.common.mybatis.core.domain.BaseEntity;

import java.math.BigDecimal;

/**
 * 批量发券记录 portal_voucher_batch：运营按版本或手机号名单批量发券，先预览再确认，确认后在后台逐个发放
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("portal_voucher_batch")
public class PortalVoucherBatch extends BaseEntity {

    public static final String RUNNING = "0";
    public static final String DONE = "1";
    public static final String PARTIAL = "2";

    /**
     * 批次号
     */
    @TableId(value = "batch_no", type = IdType.INPUT)
    private String batchNo;

    /**
     * 按哪条券种发
     */
    private Long ruleId;

    /**
     * 券种（快照）
     */
    private String voucherType;

    /**
     * 券名称（快照）
     */
    private String voucherName;

    /**
     * 每张面值（元，快照）
     */
    private BigDecimal amount;

    /**
     * 有效期（天，快照）
     */
    private Integer validDays;

    /**
     * 发放对象（edition 按版本 phones 按手机号名单）
     */
    private String targetType;

    /**
     * 版本（park / edu / ai，后缀 :verified 表示只发已入驻、已认证的）或手机号名单
     */
    private String targetValue;

    /**
     * 预览确认的发放对象（平台用户ID，逗号分隔；服务重启后按它续发）
     */
    private String userIds;

    /**
     * 记入版本
     */
    private String edition;

    /**
     * 预览确认的人数
     */
    private Integer userCount;

    /**
     * 已发出
     */
    private Integer issuedCount;

    /**
     * 发放失败
     */
    private Integer failedCount;

    /**
     * 状态（0发放中 1已完成 2部分失败）
     */
    private String status;

    /**
     * 失败原因（前几条）
     */
    private String failNote;

    /**
     * 备注（发放说明）
     */
    private String remark;

}
