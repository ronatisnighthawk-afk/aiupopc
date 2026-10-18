package org.dromara.portal.domain.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 运营总览统计
 */
@Data
public class PortalStatsVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 待审核的 OPC 入驻申请
     */
    private Long pendingOpcApply;

    /**
     * 待处理的岗位投递
     */
    private Long pendingJobApply;

    /**
     * 待对接的合作申请
     */
    private Long pendingCooperationApply;

    /**
     * 待审核的算力申请
     */
    private Long pendingComputeApply;

    /**
     * 已上架岗位与项目订单
     */
    private Long jobCount;

    /**
     * 已上架模型
     */
    private Long modelCount;

    /**
     * 已上架智能体
     */
    private Long agentCount;

    /**
     * 已上架算力资源
     */
    private Long computeCount;

    /**
     * 已发布资讯
     */
    private Long newsCount;

    /**
     * 待审核的学生认证
     */
    private Long pendingStudentAuth;

    /**
     * 门户用户发布、待审核的任务
     */
    private Long pendingTask;

    /**
     * 待审核的作品
     */
    private Long pendingWork;

    /**
     * 已通过认证的学生
     */
    private Long verifiedStudentCount;

    /**
     * 公开作品
     */
    private Long workCount;

}
