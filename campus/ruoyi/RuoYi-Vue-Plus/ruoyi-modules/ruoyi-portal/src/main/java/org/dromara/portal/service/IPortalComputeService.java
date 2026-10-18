package org.dromara.portal.service;

import org.dromara.common.core.domain.PageResult;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.portal.domain.bo.PortalComputeBo;
import org.dromara.portal.domain.vo.PortalComputeVo;

import java.util.Collection;
import java.util.List;

/**
 * 门户算力资源 服务层
 */
public interface IPortalComputeService {

    /**
     * 后台分页查询算力资源
     */
    PageResult<PortalComputeVo> queryPageList(PortalComputeBo bo, PageQuery pageQuery);

    /**
     * 查询算力资源详情
     */
    PortalComputeVo queryById(Long computeId);

    /**
     * 新增算力资源
     */
    Boolean insertByBo(PortalComputeBo bo);

    /**
     * 修改算力资源
     */
    Boolean updateByBo(PortalComputeBo bo);

    /**
     * 批量删除算力资源
     */
    Boolean deleteByIds(Collection<Long> ids);

    /**
     * 门户：查询已上架算力资源，支持部署方式、国产化和关键字筛选
     */
    List<PortalComputeVo> queryOnShelfList(PortalComputeBo bo, String keyword);

    /**
     * 门户：查询已上架算力资源详情
     */
    PortalComputeVo queryOnShelfById(Long computeId);

    /**
     * 门户：推荐算力资源（推荐优先，按排序）
     */
    List<PortalComputeVo> queryRecommend(int limit);

}
