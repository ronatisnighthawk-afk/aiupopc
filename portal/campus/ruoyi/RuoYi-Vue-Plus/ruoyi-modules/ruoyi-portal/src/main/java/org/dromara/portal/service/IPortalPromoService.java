package org.dromara.portal.service;

import org.dromara.common.core.domain.PageResult;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.portal.domain.bo.PortalPromoChannelBo;
import org.dromara.portal.domain.vo.PortalPromoChannelVo;

import java.util.Collection;
import java.util.Map;

/**
 * 推广渠道与访问、点击记录 服务层
 */
public interface IPortalPromoService {

    /**
     * 后台分页查询渠道，带访问、点击、线索、成交统计
     */
    PageResult<PortalPromoChannelVo> queryChannelPage(PortalPromoChannelBo bo, PageQuery pageQuery);

    PortalPromoChannelVo queryChannelById(Long channelId);

    Boolean insertChannel(PortalPromoChannelBo bo);

    Boolean updateChannel(PortalPromoChannelBo bo);

    Boolean deleteChannels(Collection<Long> ids);

    /**
     * 渠道编码有效（存在且未停用）时原样返回，否则返回 null
     */
    String validRefCode(String refCode);

    /**
     * 记录一次经推广链接的访问；编码无效时忽略
     */
    void recordVisit(String refCode, String page);

    /**
     * 记录一次「了解产品」点击，返回要跳转的地址（渠道推广链接优先，其次官网）；产品不存在、已下架或没配链接时返回 null
     */
    String recordClick(Long productId, String refCode);

    /**
     * 渠道编码 → 渠道名称
     */
    Map<String, String> channelNames(Collection<String> codes);

    /**
     * 产品ID → 点击次数
     */
    Map<Long, Long> clickCountByProduct(Collection<Long> productIds);

}
