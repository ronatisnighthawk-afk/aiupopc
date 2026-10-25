package org.dromara.portal.service;

import org.dromara.common.core.domain.PageResult;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.portal.domain.bo.PortalOfficeProductBo;
import org.dromara.portal.domain.vo.PortalOfficeProductVo;

import java.util.Collection;
import java.util.List;

/**
 * AI 办公产品 服务层
 */
public interface IPortalOfficeProductService {

    /**
     * 后台分页查询，带点击次数和线索数
     */
    PageResult<PortalOfficeProductVo> queryPageList(PortalOfficeProductBo bo, PageQuery pageQuery);

    PortalOfficeProductVo queryById(Long productId);

    Boolean insertByBo(PortalOfficeProductBo bo);

    Boolean updateByBo(PortalOfficeProductBo bo);

    Boolean deleteByIds(Collection<Long> ids);

    /**
     * 门户：已上架产品（不含跳转链接本身，只给出是否可跳转）
     */
    List<PortalOfficeProductVo> queryOnShelfList(String category, String keyword);

    /**
     * 门户：已上架产品详情，下架或不存在返回 null
     */
    PortalOfficeProductVo queryOnShelfById(Long productId);

}
