package org.dromara.portal.service;

import org.dromara.common.core.domain.PageResult;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.portal.domain.bo.PortalJobApplyBo;
import org.dromara.portal.domain.vo.PortalJobApplyVo;

import java.util.Collection;

/**
 * 岗位投递 服务层
 */
public interface IPortalJobApplyService {

    /**
     * 后台分页查询投递
     */
    PageResult<PortalJobApplyVo> queryPageList(PortalJobApplyBo bo, PageQuery pageQuery);

    /**
     * 查询投递详情
     */
    PortalJobApplyVo queryById(Long applyId);

    /**
     * 批量删除投递
     */
    Boolean deleteByIds(Collection<Long> ids);

    /**
     * 处理投递
     *
     * @param status 1通过初筛 2暂不合适
     */
    Boolean audit(Long applyId, String status, String auditRemark);

    /**
     * 门户用户投递
     */
    Boolean submit(PortalJobApplyBo bo);

    /**
     * 门户用户查询自己的投递
     */
    PageResult<PortalJobApplyVo> queryMyPage(Long userId, PageQuery pageQuery);

    /**
     * 门户用户撤回自己未处理的投递
     */
    Boolean cancel(Long applyId, Long userId);

}
