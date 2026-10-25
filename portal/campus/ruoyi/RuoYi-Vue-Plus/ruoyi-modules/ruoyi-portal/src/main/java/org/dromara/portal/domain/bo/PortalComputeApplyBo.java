package org.dromara.portal.domain.bo;

import io.github.linpeilie.annotations.AutoMapper;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;
import org.dromara.common.core.validate.AddGroup;
import org.dromara.portal.domain.PortalComputeApply;

import java.io.Serial;
import java.io.Serializable;

/**
 * 算力申请业务对象 portal_compute_apply
 * <p>
 * 门户用户提交申请时使用 AddGroup 校验；后台列表查询复用其中的筛选字段。
 */
@Data
@AutoMapper(target = PortalComputeApply.class, reverseConvertGenerate = false)
public class PortalComputeApplyBo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 申请ID
     */
    private Long applyId;

    /**
     * 算力资源ID
     */
    @NotNull(message = "请选择算力资源", groups = {AddGroup.class})
    private Long computeId;

    /**
     * 产品名称
     */
    private String computeName;

    /**
     * 企业名称
     */
    @NotBlank(message = "企业名称不能为空", groups = {AddGroup.class})
    @Size(max = 100, message = "企业名称不能超过{max}个字符", groups = {AddGroup.class})
    private String companyName;

    /**
     * 联系人
     */
    @NotBlank(message = "联系人不能为空", groups = {AddGroup.class})
    @Size(max = 50, message = "联系人不能超过{max}个字符", groups = {AddGroup.class})
    private String contactName;

    /**
     * 联系电话
     */
    @NotBlank(message = "联系电话不能为空", groups = {AddGroup.class})
    @Pattern(regexp = "^[0-9+\\-\\s]{6,20}$", message = "联系电话格式不正确", groups = {AddGroup.class})
    private String contactPhone;

    /**
     * 数量（台）
     */
    @NotNull(message = "数量不能为空", groups = {AddGroup.class})
    @Min(value = 1, message = "数量至少为1", groups = {AddGroup.class})
    @Max(value = 999, message = "数量不能超过999", groups = {AddGroup.class})
    private Integer quantity;

    /**
     * 租用时长（月）
     */
    @NotNull(message = "租用时长不能为空", groups = {AddGroup.class})
    @Min(value = 1, message = "租用时长至少为1个月", groups = {AddGroup.class})
    @Max(value = 60, message = "租用时长不能超过60个月", groups = {AddGroup.class})
    private Integer durationMonths;

    /**
     * 用途说明
     */
    @Size(max = 500, message = "用途说明不能超过{max}个字符", groups = {AddGroup.class})
    private String purpose;

    /**
     * 状态（0待审核 1已通过 2已驳回 3已取消）
     */
    private String status;

}
