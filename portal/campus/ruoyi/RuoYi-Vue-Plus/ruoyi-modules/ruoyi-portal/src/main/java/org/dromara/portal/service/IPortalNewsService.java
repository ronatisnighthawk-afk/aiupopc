package org.dromara.portal.service;

import org.dromara.common.core.domain.PageResult;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.portal.domain.bo.PortalNewsBo;
import org.dromara.portal.domain.vo.PortalNewsVo;

import java.util.Collection;
import java.util.List;

/**
 * 门户资讯 服务层
 */
public interface IPortalNewsService {

    /**
     * 后台分页查询资讯（列表不返回正文）
     */
    PageResult<PortalNewsVo> queryPageList(PortalNewsBo bo, PageQuery pageQuery);

    /**
     * 查询资讯详情
     */
    PortalNewsVo queryById(Long newsId);

    /**
     * 新增资讯，未填写发布时间时取当前时间
     */
    Boolean insertByBo(PortalNewsBo bo);

    /**
     * 修改资讯
     */
    Boolean updateByBo(PortalNewsBo bo);

    /**
     * 批量删除资讯
     */
    Boolean deleteByIds(Collection<Long> ids);

    /**
     * 门户：分页查询已上架资讯（不返回正文）
     */
    PageResult<PortalNewsVo> queryPublishedPage(String category, PageQuery pageQuery);

    /**
     * 门户：查询已上架资讯详情，并累计浏览量
     */
    PortalNewsVo queryPublishedDetail(Long newsId);

    /**
     * 门户：最新资讯（置顶优先）
     */
    List<PortalNewsVo> queryLatest(int limit);

}
