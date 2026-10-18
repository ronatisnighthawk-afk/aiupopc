package org.dromara.portal.service;

import org.dromara.portal.domain.vo.PortalStatsVo;

/**
 * 运营总览 服务层
 */
public interface IPortalStatsService {

    /**
     * 待办事项与内容概览
     */
    PortalStatsVo overview();

}
