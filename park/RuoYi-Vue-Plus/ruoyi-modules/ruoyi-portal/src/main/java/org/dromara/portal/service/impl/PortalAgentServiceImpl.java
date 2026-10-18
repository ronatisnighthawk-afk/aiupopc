package org.dromara.portal.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.PageResult;
import org.dromara.common.core.utils.MapstructUtils;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.portal.domain.PortalAgent;
import org.dromara.portal.domain.bo.PortalAgentBo;
import org.dromara.portal.domain.vo.PortalAgentVo;
import org.dromara.portal.mapper.PortalAgentMapper;
import org.dromara.portal.service.IPortalAgentService;
import org.springframework.stereotype.Service;

import java.util.Collection;
import java.util.List;

/**
 * 门户智能体 服务层实现
 */
@RequiredArgsConstructor
@Service
public class PortalAgentServiceImpl implements IPortalAgentService {

    private static final String ON_SHELF = "0";

    private final PortalAgentMapper baseMapper;

    @Override
    public PageResult<PortalAgentVo> queryPageList(PortalAgentBo bo, PageQuery pageQuery) {
        LambdaQueryWrapper<PortalAgent> lqw = new LambdaQueryWrapper<PortalAgent>()
            .like(StringUtils.isNotBlank(bo.getName()), PortalAgent::getName, bo.getName())
            .eq(StringUtils.isNotBlank(bo.getCategory()), PortalAgent::getCategory, bo.getCategory())
            .eq(StringUtils.isNotBlank(bo.getStatus()), PortalAgent::getStatus, bo.getStatus())
            .orderByAsc(PortalAgent::getSort)
            .orderByDesc(PortalAgent::getCreateTime);
        Page<PortalAgentVo> page = baseMapper.selectVoPage(pageQuery.build(), lqw);
        return PageResult.build(page.getRecords(), page.getTotal());
    }

    @Override
    public PortalAgentVo queryById(Long agentId) {
        return baseMapper.selectVoById(agentId);
    }

    @Override
    public Boolean insertByBo(PortalAgentBo bo) {
        PortalAgent add = MapstructUtils.convert(bo, PortalAgent.class);
        boolean flag = baseMapper.insert(add) > 0;
        if (flag) {
            bo.setAgentId(add.getAgentId());
        }
        return flag;
    }

    @Override
    public Boolean updateByBo(PortalAgentBo bo) {
        PortalAgent update = MapstructUtils.convert(bo, PortalAgent.class);
        return baseMapper.updateById(update) > 0;
    }

    @Override
    public Boolean deleteByIds(Collection<Long> ids) {
        return baseMapper.deleteByIds(ids) > 0;
    }

    @Override
    public List<PortalAgentVo> queryOnShelfList(String category, String keyword) {
        LambdaQueryWrapper<PortalAgent> lqw = new LambdaQueryWrapper<PortalAgent>()
            .eq(PortalAgent::getStatus, ON_SHELF)
            .eq(StringUtils.isNotBlank(category), PortalAgent::getCategory, category)
            .and(StringUtils.isNotBlank(keyword), w -> w
                .like(PortalAgent::getName, keyword)
                .or().like(PortalAgent::getDescription, keyword)
                .or().like(PortalAgent::getTags, keyword))
            .orderByAsc(PortalAgent::getSort)
            .orderByDesc(PortalAgent::getCreateTime);
        return baseMapper.selectVoList(lqw);
    }

    @Override
    public PortalAgentVo queryOnShelfDetail(Long agentId) {
        PortalAgent agent = baseMapper.selectOne(new LambdaQueryWrapper<PortalAgent>()
            .eq(PortalAgent::getAgentId, agentId)
            .eq(PortalAgent::getStatus, ON_SHELF));
        if (agent == null) {
            return null;
        }
        baseMapper.update(null, new LambdaUpdateWrapper<PortalAgent>()
            .setSql("view_count = ifnull(view_count, 0) + 1")
            .eq(PortalAgent::getAgentId, agentId));
        return MapstructUtils.convert(agent, PortalAgentVo.class);
    }

    @Override
    public List<PortalAgentVo> queryRecommend(int limit) {
        return baseMapper.selectVoList(new LambdaQueryWrapper<PortalAgent>()
            .eq(PortalAgent::getStatus, ON_SHELF)
            .orderByDesc(PortalAgent::getIsRecommend)
            .orderByAsc(PortalAgent::getSort)
            .last("limit " + limit));
    }

}
