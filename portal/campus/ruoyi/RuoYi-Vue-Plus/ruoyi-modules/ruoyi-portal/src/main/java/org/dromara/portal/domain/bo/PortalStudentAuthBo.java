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
import org.dromara.portal.domain.PortalStudentAuth;

import java.io.Serial;
import java.io.Serializable;

/**
 * 学生认证业务对象 portal_student_auth
 * <p>
 * 门户用户提交认证时使用 AddGroup 校验；后台列表查询复用其中的筛选字段。
 */
@Data
@AutoMapper(target = PortalStudentAuth.class, reverseConvertGenerate = false)
public class PortalStudentAuthBo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 认证ID
     */
    private Long authId;

    /**
     * 真实姓名
     */
    @NotBlank(message = "姓名不能为空", groups = {AddGroup.class})
    @Size(max = 50, message = "姓名不能超过{max}个字符", groups = {AddGroup.class})
    private String realName;

    /**
     * 学校名称
     */
    @NotBlank(message = "学校名称不能为空", groups = {AddGroup.class})
    @Size(max = 100, message = "学校名称不能超过{max}个字符", groups = {AddGroup.class})
    private String school;

    /**
     * 院系/专业
     */
    @Size(max = 100, message = "院系专业不能超过{max}个字符", groups = {AddGroup.class})
    private String college;

    /**
     * 学历层次
     */
    @NotBlank(message = "请选择学历层次", groups = {AddGroup.class})
    private String degree;

    /**
     * 入学年份
     */
    @NotNull(message = "入学年份不能为空", groups = {AddGroup.class})
    @Min(value = 2000, message = "入学年份不正确", groups = {AddGroup.class})
    @Max(value = 2100, message = "入学年份不正确", groups = {AddGroup.class})
    private Integer entryYear;

    /**
     * 学信网在线验证码（字母和数字，服务端会去掉空格并转成大写）
     */
    @NotBlank(message = "学信网在线验证码不能为空", groups = {AddGroup.class})
    @Size(max = 40, message = "验证码格式不正确", groups = {AddGroup.class})
    private String chsiCode;

    /**
     * 联系电话
     */
    @Pattern(regexp = "^$|^[0-9+\\-\\s]{6,20}$", message = "联系电话格式不正确", groups = {AddGroup.class})
    private String contactPhone;

    /**
     * 感兴趣的赛道
     */
    private String track;

    /**
     * 状态（0待审核 1已通过 2已驳回 3已撤回）
     */
    private String status;

}
