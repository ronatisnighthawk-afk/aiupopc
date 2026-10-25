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
     * 门户用户提交试用或采购咨询
     */
    Boolean submit(PortalOfficeLeadBo bo);

    /**
     * 门户用户查询自己的咨询
     */
    PageResult<PortalOfficeLeadVo> queryMyPage(Long userId, PageQuery pageQuery);

}
