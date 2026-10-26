package org.dromara.portal.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.common.mybatis.core.domain.BaseEntity;

import java.time.LocalDateTime;

/**
 * 学生认证表 portal_student_auth
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("portal_student_auth")
public class PortalStudentAuth extends BaseEntity {

    /**
     * 认证ID
     */
    @TableId(value = "auth_id")
    private Long authId;

    /**
     * 真实姓名
     */
    private String realName;

    /**
     * 学校名称
     */
    private String school;

    /**
     * 院系/专业
     */
    private String college;

    /**
     * 学历层次（1专科 2本科 3硕士 4博士）
     */
    private String degree;

    /**
     * 入学年份
     */
    private Integer entryYear;

    /**
     * 学信网在线验证码
     */
    private String chsiCode;

    /**
     * 联系电话
     */
    private String contactPhone;

    /**
     * 感兴趣的赛道（1校园生活 2数字城市 3文旅非遗 4商业变现）
     */
    private String track;

    /**
     * 状态（0待审核 1已通过 2已驳回 3已撤回）
     */
    private String status;

    /**
     * 审核意见
     */
    private String auditRemark;

    /**
     * 审核人
     */
    private Long auditBy;

    /**
     * 审核时间
     */
    private LocalDateTime auditTime;

    /**
     * 摘要是否已推给公共 AI 平台（0未推送 1已推送）
     */
    private String platformSync;

    /**
     * 额度发放状态（0未发放 1已发放 2发放失败）
     */
    private String quotaStatus;

    /**
     * 额度发放说明
     */
    private String quotaRemark;

    /**
     * 备注
     */
    private String remark;

}
