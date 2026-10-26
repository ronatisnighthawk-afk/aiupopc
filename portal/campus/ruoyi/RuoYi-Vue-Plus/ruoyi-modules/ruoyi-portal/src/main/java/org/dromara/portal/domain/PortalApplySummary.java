package org.dromara.portal.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serial;
import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 门户入驻申请与学生认证的摘要 portal_apply_summary：审核仍在各门户后台做，门户在提交和审核状态变化时把摘要推给平台，
 * 申请中心统一看；审核通过时平台按规则自动发券（门户内部接口调用，没有登录用户，所以不继承 BaseEntity）
 */
@Data
@TableName("portal_apply_summary")
public class PortalApplySummary implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    public static final String SETTLE = "settle";
    public static final String STUDENT = "student";

    /**
     * 摘要ID
     */
    @TableId(value = "summary_id")
    private Long summaryId;

    /**
     * 来源版本（park / edu）
     */
    private String source;

    /**
     * 申请类型（settle 入驻 / 加入申请，student 学生认证）
     */
    private String applyKind;

    /**
     * 门户里的申请ID
     */
    private Long extApplyId;

    /**
     * 门户里的用户ID
     */
    private Long extUserId;

    /**
     * 公共 AI 平台用户ID（统一认证关联了才有）
     */
    private Long platformUserId;

    /**
     * 标题（项目名称 / 学校与院系）
     */
    private String title;

    /**
     * 申请人
     */
    private String applicant;

    /**
     * 联系电话
     */
    private String contactPhone;

    /**
     * 门户里的状态（0待审核 1已通过 2已驳回 3已取消）
     */
    private String status;

    /**
     * 审核意见
     */
    private String auditRemark;

    private LocalDateTime submitTime;

    private LocalDateTime auditTime;

    /**
     * 自动发券结果
     */
    private String voucherNote;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;

}
