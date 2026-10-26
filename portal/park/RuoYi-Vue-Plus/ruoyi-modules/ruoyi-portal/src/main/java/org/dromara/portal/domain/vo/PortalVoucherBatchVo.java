package org.dromara.portal.domain.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import org.dromara.common.translation.annotation.Translation;
import org.dromara.common.translation.constant.TransConstant;
import org.dromara.portal.domain.PortalVoucherBatch;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 批量发券记录视图对象 portal_voucher_batch
 */
@Data
@AutoMapper(target = PortalVoucherBatch.class)
public class PortalVoucherBatchVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private String batchNo;

    private Long ruleId;

    private String voucherType;

    private String voucherName;

    private BigDecimal amount;

    private Integer validDays;

    private String targetType;

    private String targetValue;

    private String edition;

    private Integer userCount;

    private Integer issuedCount;

    private Integer failedCount;

    private String status;

    private String failNote;

    private String remark;

    private Long createBy;

    /**
     * 操作人
     */
    @Translation(type = TransConstant.USER_ID_TO_NAME, mapper = "createBy")
    private String createByName;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;

}
