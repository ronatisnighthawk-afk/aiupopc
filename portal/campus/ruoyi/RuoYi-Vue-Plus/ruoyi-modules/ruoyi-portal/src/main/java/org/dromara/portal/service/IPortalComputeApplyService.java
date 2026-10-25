package org.dromara.portal.service;

import org.dromara.common.core.domain.PageResult;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.portal.domain.bo.PortalComputeApplyBo;
import org.dromara.portal.domain.vo.PortalComputeApplyVo;

import java.util.Collection;

/**
 * 算力申请 服务层
 */
public interface IPortalComputeApplyService {

    /**
     * 后台分页查询申请
     */
    PageResult<PortalComputeApplyVo> queryPageList(PortalComputeApplyBo bo, PageQuery pageQuery);

    /**
     * 查询申请详情
     */
    PortalComputeApplyVo queryById(Long applyId);

    /**
     * 批量删除申请
     */
    Boolean deleteByIds(Collection<Long> ids);

    /**
     * 审核申请
     *
     * @param status 1通过 2驳回
     */
    Boolean audit(Long applyId, String status, String auditRemark);

    /**
     * 门户用户提交申请
     */
    Boolean submit(PortalComputeApplyBo bo);

    /**
     * 门户用户查询自己的申请
     */
    PageResult<PortalComputeApplyVo> queryMyPage(Long userId, PageQuery pageQuery);

    /**
     * 门户用户取消自己待审核的申请
     */
    Boolean cancel(Long applyId, Long userId);

}
