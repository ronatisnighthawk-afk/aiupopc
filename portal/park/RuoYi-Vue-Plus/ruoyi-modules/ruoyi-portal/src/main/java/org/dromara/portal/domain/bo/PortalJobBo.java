package org.dromara.portal.domain.bo;

import io.github.linpeilie.annotations.AutoMapper;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;
import org.dromara.common.core.validate.AddGroup;
import org.dromara.common.core.validate.EditGroup;
import org.dromara.portal.domain.PortalJob;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 门户岗位业务对象 portal_job
 */
@Data
@AutoMapper(target = PortalJob.class, reverseConvertGenerate = false)
public class PortalJobBo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 岗位ID
     */
    @NotNull(message = "岗位ID不能为空", groups = {EditGroup.class})
    private Long jobId;

    /**
     * 岗位名称
     */
    @NotBlank(message = "岗位名称不能为空", groups = {AddGroup.class, EditGroup.class})
    @Size(max = 100, message = "岗位名称不能超过{max}个字符", groups = {AddGroup.class, EditGroup.class})
    private String title;

    /**
     * 企业名称
     */
    @NotBlank(message = "企业名称不能为空", groups = {AddGroup.class, EditGroup.class})
    @Size(max = 100, message = "企业名称不能超过{max}个字符", groups = {AddGroup.class, EditGroup.class})
    private String company;

    /**
     * 工作地点
     */
    @Size(max = 50, message = "工作地点不能超过{max}个字符", groups = {AddGroup.class, EditGroup.class})
    private String city;

    /**
     * 岗位类型（1全职 2实习 3项目订单）
     */
    @NotBlank(message = "请选择岗位类型", groups = {AddGroup.class, EditGroup.class})
    private String jobType;

    /**
     * 岗位方向
     */
    private String category;

    /**
     * 赛道
     */
    private String track;

    /**
     * 报名截止日期
     */
    private LocalDate deadline;

    /**
     * 发布方联系方式
     */
    @Size(max = 100, message = "联系方式不能超过{max}个字符", groups = {AddGroup.class, EditGroup.class})
    private String contactInfo;

    /**
     * 审核状态（筛选用）
     */
    private String auditStatus;

    /**
     * 薪资待遇
     */
    @Size(max = 50, message = "薪资待遇不能超过{max}个字符", groups = {AddGroup.class, EditGroup.class})
    private String salary;

    /**
     * 学历要求
     */
    @Size(max = 20, message = "学历要求不能超过{max}个字符", groups = {AddGroup.class, EditGroup.class})
    private String education;

    /**
     * 经验要求
     */
    @Size(max = 20, message = "经验要求不能超过{max}个字符", groups = {AddGroup.class, EditGroup.class})
    private String experience;

    /**
     * 需求人数
     */
    private Integer headcount;

    /**
     * 标签，逗号分隔
     */
    @Size(max = 255, message = "标签不能超过{max}个字符", groups = {AddGroup.class, EditGroup.class})
    private String tags;

    /**
     * 岗位描述
     */
    private String description;

    /**
     * 是否推荐（Y是 N否）
     */
    private String isRecommend;

    /**
     * 排序
     */
    private Integer sort;

    /**
     * 发布时间
     */
    private LocalDateTime publishTime;

    /**
     * 状态（0上架 1下架）
     */
    private String status;

    /**
     * 备注
     */
    private String remark;

}
