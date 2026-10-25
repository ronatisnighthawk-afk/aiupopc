package org.dromara.portal.domain.bo;

import io.github.linpeilie.annotations.AutoMapper;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;
import org.dromara.common.core.validate.AddGroup;
import org.dromara.portal.domain.PortalCooperationApply;

import java.io.Serial;
import java.io.Serializable;

/**
 * 合作申请业务对象 portal_cooperation_apply
 * <p>
 * 门户用户提交申请时使用 AddGroup 校验；后台列表查询复用其中的筛选字段。
 */
@Data
@AutoMapper(target = PortalCooperationApply.class, reverseConvertGenerate = false)
public class PortalCooperationApplyBo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 申请ID
     */
    private Long applyId;

    /**
     * 合作类型
     */
    @NotBlank(message = "请选择合作类型", groups = {AddGroup.class})
    private String coopType;

    /**
     * 单位名称
     */
    @NotBlank(message = "单位名称不能为空", groups = {AddGroup.class})
    @Size(max = 100, message = "单位名称不能超过{max}个字符", groups = {AddGroup.class})
    private String orgName;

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
     * 电子邮箱
     */
    @Email(message = "邮箱格式不正确", groups = {AddGroup.class})
    @Size(max = 100, message = "邮箱不能超过{max}个字符", groups = {AddGroup.class})
    private String email;

    /**
     * 合作内容 / 需求描述
     */
    @NotBlank(message = "合作内容不能为空", groups = {AddGroup.class})
    @Size(max = 2000, message = "合作内容不能超过{max}个字符", groups = {AddGroup.class})
    private String content;

    /**
     * 状态（0待对接 1已对接 2已关闭 3已取消）
     */
    private String status;

}
