package org.dromara.portal.service;

import org.dromara.common.core.domain.PageResult;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.portal.domain.bo.PortalAgentBo;
import org.dromara.portal.domain.vo.PortalAgentVo;

import java.util.Collection;
import java.util.List;

/**
 * 门户智能体 服务层
 */
public interface IPortalAgentService {

    /**
     * 后台分页查询智能体
     */
    PageResult<PortalAgentVo> queryPageList(PortalAgentBo bo, PageQuery pageQuery);

    /**
     * 查询智能体详情
     */
    PortalAgentVo queryById(Long agentId);

    /**
     * 新增智能体
     */
    Boolean insertByBo(PortalAgentBo bo);

    /**
     * 修改智能体
     */
    Boolean updateByBo(PortalAgentBo bo);

    /**
     * 批量删除智能体
     */
    Boolean deleteByIds(Collection<Long> ids);

    /**
     * 门户：查询已上架智能体，支持分类和关键字筛选
     */
    List<PortalAgentVo> queryOnShelfList(String category, String keyword);

    /**
     * 门户：查询已上架智能体详情，并累计浏览量
     */
    PortalAgentVo queryOnShelfDetail(Long agentId);

    /**
     * 门户：推荐智能体（推荐优先，按排序）
     */
    List<PortalAgentVo> queryRecommend(int limit);

}
