package org.dromara.portal.service;

import org.dromara.common.core.domain.PageResult;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.portal.domain.bo.PortalOfficeLeadBo;
import org.dromara.portal.domain.vo.PortalOfficeLeadVo;

import java.util.Collection;

/**
 * AI 办公咨询线索 服务层
 */
public interface IPortalOfficeLeadService {

    /**
     * 后台分页查询线索（补上推广渠道名称）
     */
    PageResult<PortalOfficeLeadVo> queryPageList(PortalOfficeLeadBo bo, PageQuery pageQuery);

    PortalOfficeLeadVo queryById(Long leadId);

    /**
     * 跟进线索：更新状态，并把这次跟进说明追加到跟进记录
     */
    Boolean follow(Long leadId, String status, String note);

    Boolean deleteByIds(Collection<Long> ids);

    /**
     * 门户用户提交试用或采购咨询（园区版、校园版转给公共 AI 平台）
     */
    Boolean submit(PortalOfficeLeadBo bo);

    /**
     * 门户用户查询自己的咨询（园区版、校园版从公共 AI 平台查）
     */
    PageResult<PortalOfficeLeadVo> queryMyPage(Long userId, PageQuery pageQuery);

    /**
     * 公共 AI 平台：收下其他版本门户转来的咨询
     *
     * @param source     来源版本（park / edu）
     * @param extUserId  来源版本里的用户ID
     * @param sourceHost 用户提交时访问的门户域名
     * @param platformUserId 平台用户ID（统一认证关联了才有，「我的申请」按它查）
     */
    Boolean submitExternal(String source, Long extUserId, String sourceHost, Long platformUserId, PortalOfficeLeadBo bo);

    /**
     * 公共 AI 平台：其他版本门户用户的咨询记录
     */
    PageResult<PortalOfficeLeadVo> queryExternalPage(String source, Long extUserId, PageQuery pageQuery);

}
