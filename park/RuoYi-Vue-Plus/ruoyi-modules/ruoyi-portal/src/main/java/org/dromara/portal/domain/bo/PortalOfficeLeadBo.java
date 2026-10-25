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
import org.dromara.portal.domain.PortalOfficeLead;

import java.io.Serial;
import java.io.Serializable;

/**
 * AI 办公咨询线索业务对象 portal_office_lead
 * <p>
 * 门户用户提交时使用 AddGroup 校验；后台列表查询复用其中的筛选字段。
 */
@Data
@AutoMapper(target = PortalOfficeLead.class, reverseConvertGenerate = false)
public class PortalOfficeLeadBo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private Long leadId;

    @NotNull(message = "请选择产品", groups = {AddGroup.class})
    private Long productId;

    private String productName;

    /**
     * 咨询类型（1申请试用 2采购咨询）
     */
    @NotBlank(message = "请选择咨询类型", groups = {AddGroup.class})
    @Pattern(regexp = "^[12]$", message = "咨询类型不正确", groups = {AddGroup.class})
    private String leadType;

    @NotBlank(message = "单位名称不能为空", groups = {AddGroup.class})
    @Size(max = 100, message = "单位名称不能超过{max}个字符", groups = {AddGroup.class})
    private String companyName;

    @NotBlank(message = "联系人不能为空", groups = {AddGroup.class})
    @Size(max = 50, message = "联系人不能超过{max}个字符", groups = {AddGroup.class})
    private String contactName;

    @NotBlank(message = "联系电话不能为空", groups = {AddGroup.class})
    @Pattern(regexp = "^[0-9+\\-\\s]{6,20}$", message = "联系电话格式不正确", groups = {AddGroup.class})
    private String contactPhone;

    @Min(value = 1, message = "使用人数至少为1", groups = {AddGroup.class})
    @Max(value = 100000, message = "使用人数不能超过100000", groups = {AddGroup.class})
    private Integer seats;

    @Size(max = 500, message = "需求说明不能超过{max}个字符", groups = {AddGroup.class})
    private String message;

    /**
     * 推广渠道编码：门户从推广链接里记下的 ref，提交时带上；不存在或已停用的编码会被忽略
     */
    @Size(max = 32, groups = {AddGroup.class})
    private String refCode;

    /**
     * 状态（0新线索 1跟进中 2已试用 3已成交 4无效），后台筛选用
     */
    private String status;

}
