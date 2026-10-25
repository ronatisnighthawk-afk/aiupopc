package org.dromara.portal.service;

import org.dromara.common.core.domain.PageResult;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.portal.domain.bo.PortalJobBo;
import org.dromara.portal.domain.bo.PortalTaskSubmitBo;
import org.dromara.portal.domain.vo.PortalJobVo;

import java.util.Collection;
import java.util.List;

/**
 * 门户任务（岗位、实习与项目订单）服务层
 */
public interface IPortalJobService {

    /**
     * 后台分页查询任务
     */
    PageResult<PortalJobVo> queryPageList(PortalJobBo bo, PageQuery pageQuery);

    /**
     * 查询任务详情
     */
    PortalJobVo queryById(Long jobId);

    /**
     * 新增任务
     */
    Boolean insertByBo(PortalJobBo bo);

    /**
     * 修改任务
     */
    Boolean updateByBo(PortalJobBo bo);

    /**
     * 批量删除任务
     */
    Boolean deleteByIds(Collection<Long> ids);

    /**
     * 后台审核门户用户发布的任务
     *
     * @param status 1通过（同时上架） 2驳回
     */
    Boolean auditTask(Long jobId, String status, String auditRemark);

    /**
     * 门户分页查询已上架任务（不含描述）
     */
    PageResult<PortalJobVo> queryPublishedPage(PortalJobBo bo, String keyword, PageQuery pageQuery);

    /**
     * 门户查询已上架任务详情，并累加浏览量
     */
    PortalJobVo queryPublishedDetail(Long jobId);

    /**
     * 首页推荐任务（不含描述）
     */
    List<PortalJobVo> queryRecommend(int limit);

    /**
     * 门户用户发布任务，进入待审核
     */
    Boolean submitTask(PortalTaskSubmitBo bo);

    /**
     * 门户用户查询自己发布的任务
     */
    PageResult<PortalJobVo> queryMyTasks(Long userId, PageQuery pageQuery);

    /**
     * 门户用户撤回自己待审核的任务
     */
    Boolean cancelTask(Long jobId, Long userId);

}
