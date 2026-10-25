package org.dromara.portal.service;

import org.dromara.portal.domain.vo.PortalPublicStatsVo;
import org.dromara.portal.domain.vo.PortalStatsVo;

/**
 * 运营总览 服务层
 */
public interface IPortalStatsService {

    /**
     * 待办事项与内容概览（后台）
     */
    PortalStatsVo overview();

    /**
     * 门户公开的社区运行数据（短时缓存）
     */
    PortalPublicStatsVo publicStats();

}
