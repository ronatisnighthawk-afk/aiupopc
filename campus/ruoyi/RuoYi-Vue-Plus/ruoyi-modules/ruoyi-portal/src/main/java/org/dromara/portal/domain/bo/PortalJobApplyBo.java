package org.dromara.portal.domain.bo;

import io.github.linpeilie.annotations.AutoMapper;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;
import org.dromara.common.core.validate.AddGroup;
import org.dromara.portal.domain.PortalJobApply;

import java.io.Serial;
import java.io.Serializable;

/**
 * 岗位投递业务对象 portal_job_apply
 * <p>
 * 门户用户投递时使用 AddGroup 校验；后台列表查询复用其中的筛选字段。
 */
@Data
@AutoMapper(target = PortalJobApply.class, reverseConvertGenerate = false)
public class PortalJobApplyBo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 投递ID
     */
    private Long applyId;

    /**
     * 岗位ID
     */
    @NotNull(message = "请选择岗位", groups = {AddGroup.class})
    private Long jobId;

    /**
     * 岗位名称
     */
    private String jobTitle;

    /**
     * 企业名称
     */
    private String company;

    /**
     * 姓名
     */
    @NotBlank(message = "姓名不能为空", groups = {AddGroup.class})
    @Size(max = 50, message = "姓名不能超过{max}个字符", groups = {AddGroup.class})
    private String name;

    /**
     * 手机号
     */
    @NotBlank(message = "手机号不能为空", groups = {AddGroup.class})
    @Pattern(regexp = "^[0-9+\\-\\s]{6,20}$", message = "手机号格式不正确", groups = {AddGroup.class})
    private String phone;

    /**
     * 电子邮箱
     */
    @Email(message = "邮箱格式不正确", groups = {AddGroup.class})
    @Size(max = 100, message = "邮箱不能超过{max}个字符", groups = {AddGroup.class})
    private String email;

    /**
     * 学历
     */
    @NotBlank(message = "请选择学历", groups = {AddGroup.class})
    @Size(max = 20, message = "学历不能超过{max}个字符", groups = {AddGroup.class})
    private String education;

    /**
     * 毕业院校
     */
    @Size(max = 100, message = "毕业院校不能超过{max}个字符", groups = {AddGroup.class})
    private String school;

    /**
     * 专业
     */
    @Size(max = 100, message = "专业不能超过{max}个字符", groups = {AddGroup.class})
    private String major;

    /**
     * 毕业年份
     */
    @Size(max = 10, message = "毕业年份不能超过{max}个字符", groups = {AddGroup.class})
    private String graduationYear;

    /**
     * 个人简介
     */
    @NotBlank(message = "个人简介不能为空", groups = {AddGroup.class})
    @Size(max = 1000, message = "个人简介不能超过{max}个字符", groups = {AddGroup.class})
    private String selfIntro;

    /**
     * 简历链接
     */
    @Size(max = 500, message = "简历链接不能超过{max}个字符", groups = {AddGroup.class})
    @Pattern(regexp = "^$|^https?://.*", message = "简历链接需以 http 开头", groups = {AddGroup.class})
    private String resumeUrl;

    /**
     * 状态（0已投递 1通过初筛 2暂不合适 3已撤回）
     */
    private String status;

}
