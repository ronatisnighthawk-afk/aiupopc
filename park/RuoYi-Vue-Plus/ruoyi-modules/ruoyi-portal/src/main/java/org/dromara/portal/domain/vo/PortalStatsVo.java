package org.dromara.portal.domain.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 运营总览统计（后台首页）
 */
@Data
public class PortalStatsVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 待审核的入驻申请
     */
    private Long pendingOpcApply;

    /**
     * 待处理的承接报名与投递
     */
    private Long pendingJobApply;

    /**
     * 待对接的服务申请与合作意向
     */
    private Long pendingCooperationApply;

    /**
     * 待审核的算力申请
     */
    private Long pendingComputeApply;

    /**
     * 门户用户发布、待审核的需求
     */
    private Long pendingTask;

    /**
     * 待审核的作品
     */
    private Long pendingWork;

    /**
     * 已上架需求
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
     * 公开作品
     */
    private Long workCount;

    /**
     * 已入驻 OPC
     */
    private Long settledCount;

    /**
     * 注册会员
     */
    private Long memberCount;

    /**
     * 累计承接报名（不含撤回）
     */
    private Long matchCount;

    /**
     * 累计服务申请（服务大厅、政策辅导、活动报名）
     */
    private Long serviceCount;

}
