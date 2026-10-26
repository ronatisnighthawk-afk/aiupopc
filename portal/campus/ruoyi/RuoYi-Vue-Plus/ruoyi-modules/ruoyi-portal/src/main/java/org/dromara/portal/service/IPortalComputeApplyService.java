package org.dromara.portal.service;

import org.dromara.common.core.domain.PageResult;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.portal.domain.bo.PortalComputeApplyBo;
import org.dromara.portal.domain.vo.PortalComputeApplyVo;
import org.dromara.portal.domain.vo.PortalVoucherVo;

import java.math.BigDecimal;
import java.util.Collection;
import java.util.List;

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
     * 审核申请；通过时可以选择用申请人的算力券抵扣（交付仍走人工）
     *
     * @param status        1通过 2驳回
     * @param voucherAmount 用算力券抵扣的金额（元），不抵扣为空或 0
     */
    Boolean audit(Long applyId, String status, String auditRemark, BigDecimal voucherAmount);

    /**
     * 申请人现在可用的算力券（审核时选择抵扣）；申请人没有关联 AI 平台账号时为空
     */
    List<PortalVoucherVo> applicantVouchers(Long applyId);

    /**
     * 门户用户提交申请（园区版、校园版转给公共 AI 平台）
     */
    Boolean submit(PortalComputeApplyBo bo);

    /**
     * 平台收下其他版本门户转来的申请
     *
     * @param source         来源版本（park / edu）
     * @param extUserId      来源版本里的用户ID
     * @param sourceHost     提交时访问的域名
     * @param platformUserId 平台用户ID（统一认证关联了才有，算力券和「我的申请」按它查）
     */
    Boolean submitExternal(String source, Long extUserId, String sourceHost, Long platformUserId, PortalComputeApplyBo bo);

    /**
     * 门户用户查询自己的申请
     */
    PageResult<PortalComputeApplyVo> queryMyPage(Long userId, PageQuery pageQuery);

    /**
     * 其他版本门户用户的申请
     */
    PageResult<PortalComputeApplyVo> queryExternalPage(String source, Long extUserId, PageQuery pageQuery);

    /**
     * 门户用户取消自己待审核的申请
     */
    Boolean cancel(Long applyId, Long userId);

    /**
     * 其他版本门户用户取消自己待审核的申请
     */
    Boolean cancelExternal(String source, Long extUserId, Long applyId);

}
