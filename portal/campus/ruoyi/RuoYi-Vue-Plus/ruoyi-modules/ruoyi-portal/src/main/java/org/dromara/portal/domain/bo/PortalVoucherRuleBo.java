package org.dromara.portal.domain.bo;

import io.github.linpeilie.annotations.AutoMapper;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;
import org.dromara.common.core.validate.AddGroup;
import org.dromara.common.core.validate.EditGroup;
import org.dromara.portal.domain.PortalVoucherRule;

import java.io.Serial;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * 券种与发放规则业务对象 portal_voucher_rule（自动发放的开关单独用「开启 / 关闭」接口改）
 */
@Data
@AutoMapper(target = PortalVoucherRule.class, reverseConvertGenerate = false)
public class PortalVoucherRuleBo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    @NotNull(message = "规则ID不能为空", groups = {EditGroup.class})
    private Long ruleId;

    @NotBlank(message = "券名称不能为空", groups = {AddGroup.class, EditGroup.class})
    @Size(max = 60, message = "券名称不能超过{max}个字符", groups = {AddGroup.class, EditGroup.class})
    private String ruleName;

    /**
     * 券种（1模型券 2算力券）
     */
    @NotBlank(message = "请选择券种", groups = {AddGroup.class, EditGroup.class})
    @Pattern(regexp = "^[12]$", message = "券种不正确", groups = {AddGroup.class, EditGroup.class})
    private String voucherType;

    /**
     * 每张面值（元）；关闭自动发放时可以先填 0
     */
    @NotNull(message = "请填写面值", groups = {AddGroup.class, EditGroup.class})
    @DecimalMin(value = "0", message = "面值不能小于 0", groups = {AddGroup.class, EditGroup.class})
    @DecimalMax(value = "100000", message = "面值不能超过 100000 元", groups = {AddGroup.class, EditGroup.class})
    private BigDecimal amount;

    @NotNull(message = "请填写有效期", groups = {AddGroup.class, EditGroup.class})
    @Min(value = 1, message = "有效期至少 1 天", groups = {AddGroup.class, EditGroup.class})
    @Max(value = 3650, message = "有效期不能超过 3650 天", groups = {AddGroup.class, EditGroup.class})
    private Integer validDays;

    @Size(max = 200, message = "用途说明不能超过{max}个字符", groups = {AddGroup.class, EditGroup.class})
    private String scopeNote;

    /**
     * 自动发放时机（none / park_settle / edu_student / edu_settle）
     */
    @NotBlank(message = "请选择发放时机", groups = {AddGroup.class, EditGroup.class})
    private String triggerEvent;

    private Integer sort;

    @Size(max = 500, message = "备注不能超过{max}个字符", groups = {AddGroup.class, EditGroup.class})
    private String remark;

}
