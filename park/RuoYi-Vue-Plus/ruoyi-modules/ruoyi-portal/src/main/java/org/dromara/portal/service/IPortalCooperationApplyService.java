package org.dromara.portal.service;

import org.dromara.common.core.domain.PageResult;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.portal.domain.bo.PortalCooperationApplyBo;
import org.dromara.portal.domain.vo.PortalCooperationApplyVo;

import java.util.Collection;

/**
 * 合作申请 服务层
 */
public interface IPortalCooperationApplyService {

    /**
     * 后台分页查询申请
     */
    PageResult<PortalCooperationApplyVo> queryPageList(PortalCooperationApplyBo bo, PageQuery pageQuery);

    /**
     * 查询申请详情
     */
    PortalCooperationApplyVo queryById(Long applyId);

    /**
     * 批量删除申请
     */
    Boolean deleteByIds(Collection<Long> ids);

    /**
     * 处理申请
     *
     * @param status 1已对接 2已关闭
     */
    Boolean audit(Long applyId, String status, String auditRemark);

    /**
     * 门户用户提交申请
     */
    Boolean submit(PortalCooperationApplyBo bo);

    /**
     * 门户用户查询自己的申请
     */
    PageResult<PortalCooperationApplyVo> queryMyPage(Long userId, PageQuery pageQuery);

    /**
     * 门户用户取消自己待对接的申请
     */
    Boolean cancel(Long applyId, Long userId);

}
