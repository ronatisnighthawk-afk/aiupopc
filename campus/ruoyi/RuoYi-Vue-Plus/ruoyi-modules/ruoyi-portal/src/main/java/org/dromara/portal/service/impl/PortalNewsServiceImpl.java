package org.dromara.portal.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.PageResult;
import org.dromara.common.core.utils.MapstructUtils;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.portal.domain.PortalNews;
import org.dromara.portal.domain.bo.PortalNewsBo;
import org.dromara.portal.domain.vo.PortalNewsVo;
import org.dromara.portal.mapper.PortalNewsMapper;
import org.dromara.portal.service.IPortalNewsService;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;

/**
 * 门户资讯 服务层实现
 */
@RequiredArgsConstructor
@Service
public class PortalNewsServiceImpl implements IPortalNewsService {

    private static final String ON_SHELF = "0";

    private final PortalNewsMapper baseMapper;

    @Override
    public PageResult<PortalNewsVo> queryPageList(PortalNewsBo bo, PageQuery pageQuery) {
        LambdaQueryWrapper<PortalNews> lqw = new LambdaQueryWrapper<PortalNews>()
            .like(StringUtils.isNotBlank(bo.getTitle()), PortalNews::getTitle, bo.getTitle())
            .eq(StringUtils.isNotBlank(bo.getCategory()), PortalNews::getCategory, bo.getCategory())
            .eq(StringUtils.isNotBlank(bo.getStatus()), PortalNews::getStatus, bo.getStatus())
            .orderByDesc(PortalNews::getIsTop)
            .orderByDesc(PortalNews::getPublishTime);
        Page<PortalNewsVo> page = baseMapper.selectVoPage(pageQuery.build(), lqw);
        return toPageWithoutContent(page);
    }

    @Override
    public PortalNewsVo queryById(Long newsId) {
        return baseMapper.selectVoById(newsId);
    }

    @Override
    public Boolean insertByBo(PortalNewsBo bo) {
        PortalNews add = MapstructUtils.convert(bo, PortalNews.class);
        if (add.getPublishTime() == null) {
            add.setPublishTime(LocalDateTime.now());
        }
        boolean flag = baseMapper.insert(add) > 0;
        if (flag) {
            bo.setNewsId(add.getNewsId());
        }
        return flag;
    }

    @Override
    public Boolean updateByBo(PortalNewsBo bo) {
        PortalNews update = MapstructUtils.convert(bo, PortalNews.class);
        return baseMapper.updateById(update) > 0;
    }

    @Override
    public Boolean deleteByIds(Collection<Long> ids) {
        return baseMapper.deleteByIds(ids) > 0;
    }

    @Override
    public PageResult<PortalNewsVo> queryPublishedPage(String category, PageQuery pageQuery) {
        LambdaQueryWrapper<PortalNews> lqw = new LambdaQueryWrapper<PortalNews>()
            .eq(PortalNews::getStatus, ON_SHELF)
            .eq(StringUtils.isNotBlank(category), PortalNews::getCategory, category)
            .orderByDesc(PortalNews::getIsTop)
            .orderByDesc(PortalNews::getPublishTime);
        Page<PortalNewsVo> page = baseMapper.selectVoPage(pageQuery.build(), lqw);
        return toPageWithoutContent(page);
    }

    @Override
    public PortalNewsVo queryPublishedDetail(Long newsId) {
        PortalNews news = baseMapper.selectOne(new LambdaQueryWrapper<PortalNews>()
            .eq(PortalNews::getNewsId, newsId)
            .eq(PortalNews::getStatus, ON_SHELF));
        if (news == null) {
            return null;
        }
        baseMapper.update(null, new LambdaUpdateWrapper<PortalNews>()
            .setSql("view_count = ifnull(view_count, 0) + 1")
            .eq(PortalNews::getNewsId, newsId));
        return MapstructUtils.convert(news, PortalNewsVo.class);
    }

    @Override
    public List<PortalNewsVo> queryLatest(int limit) {
        List<PortalNewsVo> list = baseMapper.selectVoList(new LambdaQueryWrapper<PortalNews>()
            .eq(PortalNews::getStatus, ON_SHELF)
            .orderByDesc(PortalNews::getIsTop)
            .orderByDesc(PortalNews::getPublishTime)
            .last("limit " + limit));
        list.forEach(vo -> vo.setContent(null));
        return list;
    }

    private PageResult<PortalNewsVo> toPageWithoutContent(Page<PortalNewsVo> page) {
        page.getRecords().forEach(vo -> vo.setContent(null));
        return PageResult.build(page.getRecords(), page.getTotal());
    }

}
