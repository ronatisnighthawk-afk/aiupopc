package org.dromara.portal.domain.bo;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 成员自己编辑主页的表单
 */
@Data
public class PortalMemberBo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 展示昵称
     */
    @NotBlank(message = "昵称不能为空")
    @Size(max = 30, message = "昵称不能超过{max}个字符")
    private String displayName;

    /**
     * 一句话介绍
     */
    @Size(max = 120, message = "介绍不能超过{max}个字符")
    private String bio;

    /**
     * 技能标签，逗号分隔
     */
    @Size(max = 120, message = "技能标签不能超过{max}个字符")
    private String skills;

    /**
     * 主攻赛道
     */
    @Pattern(regexp = "^$|^[1-4]$", message = "赛道不正确")
    private String track;

    /**
     * 个人链接（http 或 https）
     */
    @Size(max = 255, message = "链接不能超过{max}个字符")
    private String homepageUrl;

    /**
     * 是否公开学校名称（Y是 N否）
     */
    @Pattern(regexp = "^[YN]$", message = "公开学校的取值不正确")
    private String showSchool;

}
