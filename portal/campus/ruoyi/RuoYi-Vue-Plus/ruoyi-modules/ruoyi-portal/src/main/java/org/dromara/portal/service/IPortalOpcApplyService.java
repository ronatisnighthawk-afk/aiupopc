package org.dromara.portal.service;

import org.dromara.common.core.domain.PageResult;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.portal.domain.bo.PortalOpcApplyBo;
import org.dromara.portal.domain.vo.PortalOpcApplyVo;

import java.util.Collection;

/**
 * OPC 入驻申请 服务层
 */
public interface IPortalOpcApplyService {

    /**
     * 后台分页查询申请
     */
    PageResult<PortalOpcApplyVo> queryPageList(PortalOpcApplyBo bo, PageQuery pageQuery);

    /**
     * 查询申请详情
     */
    PortalOpcApplyVo queryById(Long applyId);

    /**
     * 批量删除申请
     */
    Boolean deleteByIds(Collection<Long> ids);

    /**
     * 审核申请
     *
     * @param status 1通过 2驳回
     * @return 给运营看的说明（含同步到 AI 平台申请中心、自动发券的结果）
     */
    String audit(Long applyId, String status, String auditRemark);

    /**
     * 门户用户提交申请
     */
    Boolean submit(PortalOpcApplyBo bo);

    /**
     * 门户用户查询自己的申请
     */
    PageResult<PortalOpcApplyVo> queryMyPage(Long userId, PageQuery pageQuery);

    /**
     * 门户用户取消自己待审核的申请
     */
    Boolean cancel(Long applyId, Long userId);

}
