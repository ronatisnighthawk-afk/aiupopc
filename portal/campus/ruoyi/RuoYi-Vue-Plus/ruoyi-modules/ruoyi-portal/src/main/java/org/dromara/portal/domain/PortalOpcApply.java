package org.dromara.portal.domain;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.dromara.common.mybatis.core.domain.BaseEntity;

import java.time.LocalDateTime;

/**
 * OPC 入驻申请表 portal_opc_apply
 */
@Data
@EqualsAndHashCode(callSuper = true)
@TableName("portal_opc_apply")
public class PortalOpcApply extends BaseEntity {

    /**
     * 申请ID
     */
    @TableId(value = "apply_id")
    private Long applyId;

    /**
     * 申请人
     */
    private String applicantName;

    /**
     * 联系电话
     */
    private String contactPhone;

    /**
     * 电子邮箱
     */
    private String email;

    /**
     * 主体类型（1自然人创业者 2一人有限责任公司 3个体工商户 4微型企业）
     */
    private String entityType;

    /**
     * 企业名称
     */
    private String companyName;

    /**
     * 统一社会信用代码
     */
    private String creditCode;

    /**
     * 产业方向（1人工智能应用开发 2大模型应用 3数字文创 4工业设计 5跨境电商及现代商贸 6硬科技服务 9其他）
     */
    private String industry;

    /**
     * 入驻形式（1线下工位入驻 2集群注册入驻）
     */
    private String settleType;

    /**
     * 团队人数
     */
    private Integer teamSize;

    /**
     * 项目名称
     */
    private String projectName;

    /**
     * 项目简介
     */
    private String projectIntro;

    /**
     * 需要的服务，逗号分隔
     */
    private String serviceNeeds;

    /**
     * 状态（0待审核 1已通过 2已驳回 3已取消）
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
     * 备注
     */
    private String remark;

}
