package org.dromara.portal.domain.vo;

import io.github.linpeilie.annotations.AutoMapper;
import lombok.Data;
import org.dromara.common.translation.annotation.Translation;
import org.dromara.common.translation.constant.TransConstant;
import org.dromara.portal.domain.PortalVoucherRule;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 券种与发放规则视图对象 portal_voucher_rule
 */
@Data
@AutoMapper(target = PortalVoucherRule.class)
public class PortalVoucherRuleVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private Long ruleId;

    private String ruleName;

    private String voucherType;

    private BigDecimal amount;

    private Integer validDays;

    private String scopeNote;

    private String triggerEvent;

    private String status;

    private LocalDateTime enableTime;

    private Integer sort;

    private String remark;

    /**
     * 已发出张数（列表展示用）
     */
    private Long issuedCount;

    private Long updateBy;

    /**
     * 最近修改人
     */
    @Translation(type = TransConstant.USER_ID_TO_NAME, mapper = "updateBy")
    private String updateByName;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;

}
