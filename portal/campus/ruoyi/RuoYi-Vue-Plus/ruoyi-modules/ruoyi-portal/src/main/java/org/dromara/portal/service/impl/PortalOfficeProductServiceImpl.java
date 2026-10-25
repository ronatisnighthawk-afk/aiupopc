package org.dromara.portal.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.PageResult;
import org.dromara.common.core.utils.MapstructUtils;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.portal.domain.PortalOfficeLead;
import org.dromara.portal.domain.PortalOfficeProduct;
import org.dromara.portal.domain.bo.PortalOfficeProductBo;
import org.dromara.portal.domain.vo.PortalOfficeProductVo;
import org.dromara.portal.mapper.PortalOfficeLeadMapper;
import org.dromara.portal.mapper.PortalOfficeProductMapper;
import org.dromara.portal.service.IPortalOfficeProductService;
import org.dromara.portal.service.IPortalPromoService;
import org.springframework.stereotype.Service;

import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * AI 办公产品 服务层实现
 */
@RequiredArgsConstructor
@Service
public class PortalOfficeProductServiceImpl implements IPortalOfficeProductService {

    private static final String ON_SHELF = "0";

    private final PortalOfficeProductMapper baseMapper;
    private final PortalOfficeLeadMapper leadMapper;
    private final IPortalPromoService promoService;

    @Override
    public PageResult<PortalOfficeProductVo> queryPageList(PortalOfficeProductBo bo, PageQuery pageQuery) {
        LambdaQueryWrapper<PortalOfficeProduct> lqw = new LambdaQueryWrapper<PortalOfficeProduct>()
            .like(StringUtils.isNotBlank(bo.getName()), PortalOfficeProduct::getName, bo.getName())
            .like(StringUtils.isNotBlank(bo.getVendor()), PortalOfficeProduct::getVendor, bo.getVendor())
            .eq(StringUtils.isNotBlank(bo.getCategory()), PortalOfficeProduct::getCategory, bo.getCategory())
            .eq(StringUtils.isNotBlank(bo.getStatus()), PortalOfficeProduct::getStatus, bo.getStatus())
            .orderByAsc(PortalOfficeProduct::getSort)
            .orderByDesc(PortalOfficeProduct::getCreateTime);
        Page<PortalOfficeProductVo> page = baseMapper.selectVoPage(pageQuery.build(), lqw);
        List<Long> ids = page.getRecords().stream().map(PortalOfficeProductVo::getProductId).toList();
        Map<Long, Long> clicks = promoService.clickCountByProduct(ids);
        Map<Long, Long> leads = leadCountByProduct(ids);
        for (PortalOfficeProductVo vo : page.getRecords()) {
            vo.setClickCount(clicks.getOrDefault(vo.getProductId(), 0L));
            vo.setLeadCount(leads.getOrDefault(vo.getProductId(), 0L));
        }
        return PageResult.build(page.getRecords(), page.getTotal());
    }

    @Override
    public PortalOfficeProductVo queryById(Long productId) {
        return baseMapper.selectVoById(productId);
    }

    @Override
    public Boolean insertByBo(PortalOfficeProductBo bo) {
        PortalOfficeProduct add = MapstructUtils.convert(bo, PortalOfficeProduct.class);
        add.setProductId(null);
        boolean flag = baseMapper.insert(add) > 0;
        if (flag) {
            bo.setProductId(add.getProductId());
        }
        return flag;
    }

    @Override
    public Boolean updateByBo(PortalOfficeProductBo bo) {
        return baseMapper.updateById(MapstructUtils.convert(bo, PortalOfficeProduct.class)) > 0;
    }

    @Override
    public Boolean deleteByIds(Collection<Long> ids) {
        return baseMapper.deleteByIds(ids) > 0;
    }

    @Override
    public List<PortalOfficeProductVo> queryOnShelfList(String category, String keyword) {
        LambdaQueryWrapper<PortalOfficeProduct> lqw = new LambdaQueryWrapper<PortalOfficeProduct>()
            .eq(PortalOfficeProduct::getStatus, ON_SHELF)
            .eq(StringUtils.isNotBlank(category), PortalOfficeProduct::getCategory, category)
            .and(StringUtils.isNotBlank(keyword), w -> w
                .like(PortalOfficeProduct::getName, keyword)
                .or().like(PortalOfficeProduct::getVendor, keyword)
                .or().like(PortalOfficeProduct::getTags, keyword)
                .or().like(PortalOfficeProduct::getSlogan, keyword))
            .orderByDesc(PortalOfficeProduct::getIsRecommend)
            .orderByAsc(PortalOfficeProduct::getSort)
            .orderByDesc(PortalOfficeProduct::getCreateTime);
        List<PortalOfficeProductVo> list = baseMapper.selectVoList(lqw);
        list.forEach(PortalOfficeProductServiceImpl::toPublic);
        return list;
    }

    @Override
    public PortalOfficeProductVo queryOnShelfById(Long productId) {
        PortalOfficeProductVo vo = baseMapper.selectVoOne(new LambdaQueryWrapper<PortalOfficeProduct>()
            .eq(PortalOfficeProduct::getProductId, productId)
            .eq(PortalOfficeProduct::getStatus, ON_SHELF));
        if (vo != null) {
            toPublic(vo);
        }
        return vo;
    }

    /**
     * 门户不直接拿到跳转地址：「了解产品」统一走 /portal/open/office/go/{id}，平台记录点击后再跳转
     */
    private static void toPublic(PortalOfficeProductVo vo) {
        vo.setLinkable(StringUtils.isNotBlank(vo.getPromoUrl()) || StringUtils.isNotBlank(vo.getOfficialUrl()));
        vo.setPromoUrl(null);
        vo.setOfficialUrl(null);
        vo.setRemark(null);
    }

    private Map<Long, Long> leadCountByProduct(Collection<Long> ids) {
        Map<Long, Long> result = new HashMap<>();
        if (ids.isEmpty()) {
            return result;
        }
        for (Map<String, Object> row : leadMapper.selectMaps(new QueryWrapper<PortalOfficeLead>()
            .select("product_id", "count(*) as cnt")
            .in("product_id", ids)
            .groupBy("product_id"))) {
            if (row.get("product_id") instanceof Number id && row.get("cnt") instanceof Number cnt) {
                result.put(id.longValue(), cnt.longValue());
            }
        }
        return result;
    }

}
