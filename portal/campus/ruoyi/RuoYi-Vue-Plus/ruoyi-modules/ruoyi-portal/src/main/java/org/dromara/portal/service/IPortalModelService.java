package org.dromara.portal.service;

import org.dromara.common.core.domain.PageResult;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.portal.domain.bo.PortalModelBo;
import org.dromara.portal.domain.vo.PortalModelVo;

import java.util.Collection;
import java.util.List;

/**
 * 门户模型 服务层
 */
public interface IPortalModelService {

    /**
     * 后台分页查询模型
     */
    PageResult<PortalModelVo> queryPageList(PortalModelBo bo, PageQuery pageQuery);

    /**
     * 查询模型详情
     */
    PortalModelVo queryById(Long modelId);

    /**
     * 新增模型（模型标识唯一）
     */
    Boolean insertByBo(PortalModelBo bo);

    /**
     * 修改模型（模型标识唯一）
     */
    Boolean updateByBo(PortalModelBo bo);

    /**
     * 批量删除模型
     */
    Boolean deleteByIds(Collection<Long> ids);

    /**
     * 门户：查询已上架模型，支持类型、厂商和关键字筛选
     */
    List<PortalModelVo> queryOnShelfList(PortalModelBo bo, String keyword);

    /**
     * 门户：查询已上架模型详情
     */
    PortalModelVo queryOnShelfById(Long modelId);

    /**
     * 门户：推荐模型（推荐优先，按排序）
     */
    List<PortalModelVo> queryRecommend(int limit);

    /**
     * 从 new-api 的模型定价接口同步模型，返回同步结果说明
     */
    String syncFromNewApi();

}
