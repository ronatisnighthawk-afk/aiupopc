package org.dromara.portal.domain.bo;

import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDate;

/**
 * 门户用户发布任务的表单
 * <p>
 * 描述是纯文本，入库前会转义成安全的 HTML；联系方式只给后台看。
 */
@Data
public class PortalTaskSubmitBo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 任务名称
     */
    @NotBlank(message = "需求名称不能为空")
    @Size(max = 100, message = "需求名称不能超过{max}个字符")
    private String title;

    /**
     * 发布方（企业、学院、社团或个人的称呼）
     */
    @NotBlank(message = "发布方不能为空")
    @Size(max = 100, message = "发布方不能超过{max}个字符")
    private String company;

    /**
     * 需求类型（1企业 AI 需求 2内容创作任务 3电商服务任务 4商品货盘 5产业场景 6人才招聘）
     */
    @NotBlank(message = "请选择需求类型")
    @Pattern(regexp = "^[1-6]$", message = "需求类型不正确")
    private String jobType;

    /**
     * 赛道
     */
    @Pattern(regexp = "^$|^[1-4]$", message = "产业方向不正确")
    private String track;

    /**
     * 报酬 / 预算
     */
    @Size(max = 50, message = "报酬说明不能超过{max}个字符")
    private String salary;

    /**
     * 交付方式或地点
     */
    @Size(max = 50, message = "交付方式不能超过{max}个字符")
    private String city;

    /**
     * 需要人数
     */
    @Min(value = 1, message = "人数至少为1")
    @Max(value = 99, message = "人数不能超过99")
    private Integer headcount;

    /**
     * 报名截止日期
     */
    @FutureOrPresent(message = "截止日期不能早于今天")
    private LocalDate deadline;

    /**
     * 标签，逗号分隔
     */
    @Size(max = 255, message = "标签不能超过{max}个字符")
    private String tags;

    /**
     * 需求描述（纯文本）
     */
    @NotBlank(message = "需求描述不能为空")
    @Size(min = 20, max = 3000, message = "需求描述需要 {min}—{max} 个字，把要做什么、交付什么、怎么验收写清楚")
    private String description;

    /**
     * 联系方式（手机号、微信或邮箱），只给社区运营看
     */
    @NotBlank(message = "联系方式不能为空")
    @Size(max = 100, message = "联系方式不能超过{max}个字符")
    private String contactInfo;

}
