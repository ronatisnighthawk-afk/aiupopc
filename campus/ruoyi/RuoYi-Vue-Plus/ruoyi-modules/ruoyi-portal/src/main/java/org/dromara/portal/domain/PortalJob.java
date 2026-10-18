package org.dromara.portal.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.common.mybatis.core.domain.BaseEntity;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 门户岗位表 portal_job（全职、实习与项目订单）
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("portal_job")
public class PortalJob extends BaseEntity {

    /**
     * 岗位ID
     */
    @TableId(value = "job_id")
    private Long jobId;

    /**
     * 岗位名称
     */
    private String title;

    /**
     * 企业名称
     */
    private String company;

    /**
     * 工作地点
     */
    private String city;

    /**
     * 岗位类型（1全职 2实习 3项目订单）
     */
    private String jobType;

    /**
     * 岗位方向（1技术研发 2人工智能 3产品设计 4运营市场 5综合行政 9其他）
     */
    private String category;

    /**
     * 赛道（1校园生活 2数字城市 3文旅非遗 4商业变现）
     */
    private String track;

    /**
     * 报名截止日期
     */
    private LocalDate deadline;

    /**
     * 薪资待遇
     */
    private String salary;

    /**
     * 学历要求
     */
    private String education;

    /**
     * 经验要求
     */
    private String experience;

    /**
     * 需求人数
     */
    private Integer headcount;

    /**
     * 标签，逗号分隔
     */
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
     * 浏览量
     */
    private Integer viewCount;

    /**
     * 状态（0上架 1下架）
     */
    private String status;

    /**
     * 门户发布人（为空表示后台录入）
     */
    private Long publisherId;

    /**
     * 发布方联系方式（只在后台展示）
     */
    private String contactInfo;

    /**
     * 审核状态（0待审核 1已通过 2已驳回 3已撤回），后台录入的直接是 1
     */
    private String auditStatus;

    /**
     * 审核意见
     */
    private String auditRemark;

    /**
     * 备注
     */
    private String remark;

}
