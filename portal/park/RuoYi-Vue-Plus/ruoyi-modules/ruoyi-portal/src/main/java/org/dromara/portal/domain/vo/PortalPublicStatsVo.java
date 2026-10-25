package org.dromara.portal.domain.vo;

import lombok.Data;

import java.io.Serial;
import java.io.Serializable;

/**
 * 门户公开的社区运行数据（只有计数，不含任何个人信息）
 */
@Data
public class PortalPublicStatsVo implements Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    /**
     * 已入驻 OPC
     */
    private Long settledCount;

    /**
     * 注册会员
     */
    private Long memberCount;

    /**
     * 在架需求
     */
    private Long demandCount;

    /**
     * 累计承接报名
     */
    private Long matchCount;

    /**
     * 累计服务申请
     */
    private Long serviceCount;

    /**
     * 上架模型
     */
    private Long modelCount;

    /**
     * 上架智能体
     */
    private Long agentCount;

    /**
     * 上架算力资源
     */
    private Long computeCount;

    /**
     * 公开作品
     */
    private Long workCount;

}
