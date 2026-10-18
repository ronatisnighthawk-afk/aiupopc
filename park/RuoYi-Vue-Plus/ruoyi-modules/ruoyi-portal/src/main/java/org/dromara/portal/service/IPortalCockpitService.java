package org.dromara.portal.service;

import org.dromara.portal.domain.vo.PortalCockpitVo;

/**
 * 运营监测驾驶舱 服务层
 */
public interface IPortalCockpitService {

    /**
     * 驾驶舱全部指标
     */
    PortalCockpitVo cockpit();

}
