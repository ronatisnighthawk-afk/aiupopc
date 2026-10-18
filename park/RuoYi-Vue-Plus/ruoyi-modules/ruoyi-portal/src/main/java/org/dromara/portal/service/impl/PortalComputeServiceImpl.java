package org.dromara.portal.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.PageResult;
import org.dromara.common.core.utils.MapstructUtils;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.portal.domain.PortalCompute;
import org.dromara.portal.domain.bo.PortalComputeBo;
import org.dromara.portal.domain.vo.PortalComputeVo;
import org.dromara.portal.mapper.PortalComputeMapper;
import org.dromara.portal.service.IPortalComputeService;
import org.springframework.stereotype.Service;

import java.util.Collection;
import java.util.List;

/**
 * 门户算力资源 服务层实现
 */
@RequiredArgsConstructor
@Service
public class PortalComputeServiceImpl implements IPortalComputeService {

    private static final String ON_SHELF = "0";

    private final PortalComputeMapper baseMapper;

    @Override
    public PageResult<PortalComputeVo> queryPageList(PortalComputeBo bo, PageQuery pageQuery) {
        LambdaQueryWrapper<PortalCompute> lqw = new LambdaQueryWrapper<PortalCompute>()
            .like(StringUtils.isNotBlank(bo.getName()), PortalCompute::getName, bo.getName())
            .like(StringUtils.isNotBlank(bo.getGpuModel()), PortalCompute::getGpuModel, bo.getGpuModel())
            .eq(StringUtils.isNotBlank(bo.getDeployType()), PortalCompute::getDeployType, bo.getDeployType())
            .eq(StringUtils.isNotBlank(bo.getStatus()), PortalCompute::getStatus, bo.getStatus())
            .orderByAsc(PortalCompute::getSort)
            .orderByDesc(PortalCompute::getCreateTime);
        Page<PortalComputeVo> page = baseMapper.selectVoPage(pageQuery.build(), lqw);
        return PageResult.build(page.getRecords(), page.getTotal());
    }

    @Override
    public PortalComputeVo queryById(Long computeId) {
        return baseMapper.selectVoById(computeId);
    }

    @Override
    public Boolean insertByBo(PortalComputeBo bo) {
        PortalCompute add = MapstructUtils.convert(bo, PortalCompute.class);
        boolean flag = baseMapper.insert(add) > 0;
        if (flag) {
            bo.setComputeId(add.getComputeId());
        }
        return flag;
    }

    @Override
    public Boolean updateByBo(PortalComputeBo bo) {
        PortalCompute update = MapstructUtils.convert(bo, PortalCompute.class);
        return baseMapper.updateById(update) > 0;
    }

    @Override
    public Boolean deleteByIds(Collection<Long> ids) {
        return baseMapper.deleteByIds(ids) > 0;
    }

    @Override
    public List<PortalComputeVo> queryOnShelfList(PortalComputeBo bo, String keyword) {
        LambdaQueryWrapper<PortalCompute> lqw = new LambdaQueryWrapper<PortalCompute>()
            .eq(PortalCompute::getStatus, ON_SHELF)
            .eq(StringUtils.isNotBlank(bo.getDeployType()), PortalCompute::getDeployType, bo.getDeployType())
            .eq(StringUtils.isNotBlank(bo.getIsDomestic()), PortalCompute::getIsDomestic, bo.getIsDomestic())
            .and(StringUtils.isNotBlank(keyword), w -> w
                .like(PortalCompute::getName, keyword)
                .or().like(PortalCompute::getGpuModel, keyword)
                .or().like(PortalCompute::getTags, keyword))
            .orderByAsc(PortalCompute::getSort)
            .orderByDesc(PortalCompute::getCreateTime);
        return baseMapper.selectVoList(lqw);
    }

    @Override
    public PortalComputeVo queryOnShelfById(Long computeId) {
        PortalCompute compute = baseMapper.selectOne(new LambdaQueryWrapper<PortalCompute>()
            .eq(PortalCompute::getComputeId, computeId)
            .eq(PortalCompute::getStatus, ON_SHELF));
        return compute == null ? null : MapstructUtils.convert(compute, PortalComputeVo.class);
    }

    @Override
    public List<PortalComputeVo> queryRecommend(int limit) {
        return baseMapper.selectVoList(new LambdaQueryWrapper<PortalCompute>()
            .eq(PortalCompute::getStatus, ON_SHELF)
            .orderByDesc(PortalCompute::getIsRecommend)
            .orderByAsc(PortalCompute::getSort)
            .last("limit " + limit));
    }

}
