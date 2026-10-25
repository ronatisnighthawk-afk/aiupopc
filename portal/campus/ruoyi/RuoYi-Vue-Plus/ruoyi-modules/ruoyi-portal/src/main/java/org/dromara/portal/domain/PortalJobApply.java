package org.dromara.portal.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.common.mybatis.core.domain.BaseEntity;

import java.time.LocalDateTime;

/**
 * 岗位投递表 portal_job_apply
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("portal_job_apply")
public class PortalJobApply extends BaseEntity {

    /**
     * 投递ID
     */
    @TableId(value = "apply_id")
    private Long applyId;

    /**
     * 岗位ID
     */
    private Long jobId;

    /**
     * 岗位名称（投递时的快照）
     */
    private String jobTitle;

    /**
     * 企业名称（投递时的快照）
     */
    private String company;

    /**
     * 姓名
     */
    private String name;

    /**
     * 手机号
     */
    private String phone;

    /**
     * 电子邮箱
     */
    private String email;

    /**
     * 学历
     */
    private String education;

    /**
     * 毕业院校
     */
    private String school;

    /**
     * 专业
     */
    private String major;

    /**
     * 毕业年份
     */
    private String graduationYear;

    /**
     * 个人简介
     */
    private String selfIntro;

    /**
     * 简历链接
     */
    private String resumeUrl;

    /**
     * 状态（0已投递 1通过初筛 2暂不合适 3已撤回）
     */
    private String status;

    /**
     * 反馈意见
     */
    private String auditRemark;

    /**
     * 处理人
     */
    private Long auditBy;

    /**
     * 处理时间
     */
    private LocalDateTime auditTime;

    /**
     * 备注
     */
    private String remark;

}
