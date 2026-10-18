package org.dromara.portal.service;

import org.dromara.common.core.domain.PageResult;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.portal.domain.bo.PortalWorkBo;
import org.dromara.portal.domain.vo.PortalWorkVo;

import java.util.Collection;

/**
 * 成员作品 服务层
 */
public interface IPortalWorkService {

    /**
     * 后台分页查询作品
     */
    PageResult<PortalWorkVo> queryPageList(PortalWorkBo bo, PageQuery pageQuery);

    /**
     * 后台查询作品详情
     */
    PortalWorkVo queryById(Long workId);

    /**
     * 后台批量删除作品
     */
    Boolean deleteByIds(Collection<Long> ids);

    /**
     * 后台审核作品
     *
     * @param status 1通过 2驳回（待审核的作品）；3下架（已通过的作品）
     */
    Boolean audit(Long workId, String status, String auditRemark);

    /**
     * 公开作品列表（不含说明）
     */
    PageResult<PortalWorkVo> queryPublishedPage(PortalWorkBo bo, PageQuery pageQuery);

    /**
     * 公开作品详情，并累加浏览量
     */
    PortalWorkVo queryPublishedDetail(Long workId);

    /**
     * 我的作品
     */
    PageResult<PortalWorkVo> queryMyPage(Long userId, PageQuery pageQuery);

    /**
     * 提交作品，进入待审核
     */
    Boolean submit(PortalWorkBo bo);

    /**
     * 修改自己的作品，改完重新审核
     */
    Boolean updateMine(PortalWorkBo bo, Long userId);

    /**
     * 删除自己的作品
     */
    Boolean deleteMine(Long workId, Long userId);

}
