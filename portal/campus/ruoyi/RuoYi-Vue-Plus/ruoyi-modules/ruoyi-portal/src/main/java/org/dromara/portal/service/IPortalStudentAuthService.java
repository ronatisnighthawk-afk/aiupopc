package org.dromara.portal.service;

import org.dromara.common.core.domain.PageResult;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.portal.domain.bo.PortalStudentAuthBo;
import org.dromara.portal.domain.vo.PortalStudentAuthVo;

import java.util.Collection;
import java.util.Set;

/**
 * 学生认证 服务层
 */
public interface IPortalStudentAuthService {

    /**
     * 后台分页查询认证记录
     */
    PageResult<PortalStudentAuthVo> queryPageList(PortalStudentAuthBo bo, PageQuery pageQuery);

    /**
     * 查询认证详情
     */
    PortalStudentAuthVo queryById(Long authId);

    /**
     * 批量删除认证记录
     */
    Boolean deleteByIds(Collection<Long> ids);

    /**
     * 审核认证
     *
     * @param status 1通过 2驳回
     * @return 给运营看的说明（含同步到 AI 平台申请中心、自动发券的结果）
     */
    String audit(Long authId, String status, String auditRemark);

    /**
     * 门户用户提交认证
     */
    Boolean submit(PortalStudentAuthBo bo);

    /**
     * 门户用户查询自己最近一次认证，没有提交过时返回 null
     */
    PortalStudentAuthVo queryMine(Long userId);

    /**
     * 门户用户撤回自己待审核的认证
     */
    Boolean cancel(Long authId, Long userId);

    /**
     * 该用户是否已通过学生认证
     */
    boolean isVerified(Long userId);

    /**
     * 该用户已通过的认证，没有时返回 null
     */
    PortalStudentAuthVo queryApproved(Long userId);

    /**
     * 从一批用户里挑出已通过认证的
     */
    Set<Long> filterVerified(Collection<Long> userIds);

}
