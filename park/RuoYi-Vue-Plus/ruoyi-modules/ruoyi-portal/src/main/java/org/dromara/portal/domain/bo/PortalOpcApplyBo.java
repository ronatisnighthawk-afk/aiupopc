package org.dromara.portal.domain.bo;

import io.github.linpeilie.annotations.AutoMapper;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;
import org.dromara.common.core.validate.AddGroup;
import org.dromara.portal.domain.PortalOpcApply;

import java.io.Serial;
import java.io.Serializable;

/**
 * OPC 入驻申请业务对象 portal_opc_apply
 * <p>
 * 门户用户提交申请时使用 AddGroup 校验；后台列表查询复用其中的筛选字段。
 */
@Data
@AutoMapper(target = PortalOpcApply.class, reverseConvertGenerate = false)
public class PortalOpcApplyBo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 申请ID
     */
    private Long applyId;

    /**
     * 申请人
     */
    @NotBlank(message = "申请人不能为空", groups = {AddGroup.class})
    @Size(max = 50, message = "申请人不能超过{max}个字符", groups = {AddGroup.class})
    private String applicantName;

    /**
     * 联系电话
     */
    @NotBlank(message = "联系电话不能为空", groups = {AddGroup.class})
    @Pattern(regexp = "^[0-9+\\-\\s]{6,20}$", message = "联系电话格式不正确", groups = {AddGroup.class})
    private String contactPhone;

    /**
     * 电子邮箱
     */
    @Email(message = "邮箱格式不正确", groups = {AddGroup.class})
    @Size(max = 100, message = "邮箱不能超过{max}个字符", groups = {AddGroup.class})
    private String email;

    /**
     * 主体类型
     */
    @NotBlank(message = "请选择主体类型", groups = {AddGroup.class})
    private String entityType;

    /**
     * 企业名称
     */
    @Size(max = 100, message = "企业名称不能超过{max}个字符", groups = {AddGroup.class})
    private String companyName;

    /**
     * 统一社会信用代码
     */
    @Size(max = 30, message = "信用代码不能超过{max}个字符", groups = {AddGroup.class})
    private String creditCode;

    /**
     * 产业方向
     */
    @NotBlank(message = "请选择产业方向", groups = {AddGroup.class})
    private String industry;

    /**
     * 入驻形式
     */
    @NotBlank(message = "请选择入驻形式", groups = {AddGroup.class})
    private String settleType;

    /**
     * 团队人数
     */
    @NotNull(message = "团队人数不能为空", groups = {AddGroup.class})
    @Min(value = 1, message = "团队人数至少为1", groups = {AddGroup.class})
    @Max(value = 10, message = "OPC 团队规模一般不超过10人", groups = {AddGroup.class})
    private Integer teamSize;

    /**
     * 项目名称
     */
    @NotBlank(message = "项目名称不能为空", groups = {AddGroup.class})
    @Size(max = 100, message = "项目名称不能超过{max}个字符", groups = {AddGroup.class})
    private String projectName;

    /**
     * 项目简介
     */
    @NotBlank(message = "项目简介不能为空", groups = {AddGroup.class})
    @Size(max = 2000, message = "项目简介不能超过{max}个字符", groups = {AddGroup.class})
    private String projectIntro;

    /**
     * 需要的服务
     */
    @Size(max = 255, message = "需要的服务不能超过{max}个字符", groups = {AddGroup.class})
    private String serviceNeeds;

    /**
     * 状态（0待审核 1已通过 2已驳回 3已取消）
     */
    private String status;

}
