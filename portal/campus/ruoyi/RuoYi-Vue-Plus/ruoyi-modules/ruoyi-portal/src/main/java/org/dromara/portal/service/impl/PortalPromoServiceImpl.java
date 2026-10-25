package org.dromara.portal.service.impl;

import cn.dev33.satoken.stp.StpUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dromara.common.core.domain.PageResult;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.MapstructUtils;
import org.dromara.common.core.utils.ServletUtils;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.satoken.utils.LoginHelper;
import org.dromara.portal.domain.PortalOfficeLead;
import org.dromara.portal.domain.PortalOfficeProduct;
import org.dromara.portal.domain.PortalPromoChannel;
import org.dromara.portal.domain.PortalPromoEvent;
import org.dromara.portal.domain.bo.PortalPromoChannelBo;
import org.dromara.portal.domain.vo.PortalPromoChannelVo;
import org.dromara.portal.mapper.PortalOfficeLeadMapper;
import org.dromara.portal.mapper.PortalOfficeProductMapper;
import org.dromara.portal.mapper.PortalPromoChannelMapper;
import org.dromara.portal.mapper.PortalPromoEventMapper;
import org.dromara.portal.service.IPortalPromoService;
import org.springframework.stereotype.Service;
import org.springframework.util.DigestUtils;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * 推广渠道与访问、点击记录 服务层实现
 */
@Slf4j
@RequiredArgsConstructor
@Service
public class PortalPromoServiceImpl implements IPortalPromoService {

    private static final String NORMAL = "0";
    private static final String ON_SHELF = "0";
    private static final String DEAL = "3";

    private final PortalPromoChannelMapper baseMapper;
    private final PortalPromoEventMapper eventMapper;
    private final PortalOfficeLeadMapper leadMapper;
    private final PortalOfficeProductMapper productMapper;

    @Override
    public PageResult<PortalPromoChannelVo> queryChannelPage(PortalPromoChannelBo bo, PageQuery pageQuery) {
        LambdaQueryWrapper<PortalPromoChannel> lqw = new LambdaQueryWrapper<PortalPromoChannel>()
            .like(StringUtils.isNotBlank(bo.getCode()), PortalPromoChannel::getCode, bo.getCode())
            .like(StringUtils.isNotBlank(bo.getName()), PortalPromoChannel::getName, bo.getName())
            .like(StringUtils.isNotBlank(bo.getOwner()), PortalPromoChannel::getOwner, bo.getOwner())
            .eq(StringUtils.isNotBlank(bo.getStatus()), PortalPromoChannel::getStatus, bo.getStatus())
            .orderByDesc(PortalPromoChannel::getCreateTime);
        Page<PortalPromoChannelVo> page = baseMapper.selectVoPage(pageQuery.build(), lqw);
        fillStats(page.getRecords());
        return PageResult.build(page.getRecords(), page.getTotal());
    }

    @Override
    public PortalPromoChannelVo queryChannelById(Long channelId) {
        PortalPromoChannelVo vo = baseMapper.selectVoById(channelId);
        if (vo != null) {
            fillStats(List.of(vo));
        }
        return vo;
    }

    @Override
    public Boolean insertChannel(PortalPromoChannelBo bo) {
        checkCodeUnique(bo.getCode(), null);
        PortalPromoChannel add = MapstructUtils.convert(bo, PortalPromoChannel.class);
        add.setChannelId(null);
        boolean flag = baseMapper.insert(add) > 0;
        if (flag) {
            bo.setChannelId(add.getChannelId());
        }
        return flag;
    }

    @Override
    public Boolean updateChannel(PortalPromoChannelBo bo) {
        checkCodeUnique(bo.getCode(), bo.getChannelId());
        return baseMapper.updateById(MapstructUtils.convert(bo, PortalPromoChannel.class)) > 0;
    }

    @Override
    public Boolean deleteChannels(Collection<Long> ids) {
        return baseMapper.deleteByIds(ids) > 0;
    }

    @Override
    public String validRefCode(String refCode) {
        if (StringUtils.isBlank(refCode) || refCode.length() > 32) {
            return null;
        }
        String code = refCode.trim();
        boolean ok = baseMapper.exists(new LambdaQueryWrapper<PortalPromoChannel>()
            .eq(PortalPromoChannel::getCode, code)
            .eq(PortalPromoChannel::getStatus, NORMAL));
        return ok ? code : null;
    }

    @Override
    public void recordVisit(String refCode, String page) {
        String code = validRefCode(refCode);
        if (code == null) {
            return;
        }
        save(PortalPromoEvent.VISIT, code, null, page);
    }

    @Override
    public String recordClick(Long productId, String refCode) {
        PortalOfficeProduct product = productMapper.selectById(productId);
        if (product == null || !ON_SHELF.equals(product.getStatus())) {
            return null;
        }
        String target = StringUtils.isNotBlank(product.getPromoUrl()) ? product.getPromoUrl() : product.getOfficialUrl();
        if (StringUtils.isBlank(target) || !(target.startsWith("https://") || target.startsWith("http://"))) {
            return null;
        }
        save(PortalPromoEvent.CLICK, validRefCode(refCode), productId, null);
        return target;
    }

    @Override
    public Map<String, String> channelNames(Collection<String> codes) {
        List<String> list = codes.stream().filter(StringUtils::isNotBlank).distinct().toList();
        if (list.isEmpty()) {
            return Map.of();
        }
        return baseMapper.selectList(new LambdaQueryWrapper<PortalPromoChannel>().in(PortalPromoChannel::getCode, list))
            .stream()
            .collect(Collectors.toMap(PortalPromoChannel::getCode, PortalPromoChannel::getName, (a, b) -> a));
    }

    @Override
    public Map<Long, Long> clickCountByProduct(Collection<Long> productIds) {
        Map<Long, Long> result = new HashMap<>();
        if (productIds.isEmpty()) {
            return result;
        }
        for (Map<String, Object> row : eventMapper.selectMaps(new QueryWrapper<PortalPromoEvent>()
            .select("product_id", "count(*) as cnt")
            .eq("event_type", PortalPromoEvent.CLICK)
            .in("product_id", productIds)
            .groupBy("product_id"))) {
            result.put(toLong(row.get("product_id")), toLong(row.get("cnt")));
        }
        return result;
    }

    /**
     * 按渠道编码汇总访问、访客、点击、线索、成交
     */
    private void fillStats(List<PortalPromoChannelVo> channels) {
        List<String> codes = channels.stream().map(PortalPromoChannelVo::getCode).filter(Objects::nonNull).toList();
        if (codes.isEmpty()) {
            return;
        }
        Map<String, long[]> stats = new HashMap<>();
        for (Map<String, Object> row : eventMapper.selectMaps(new QueryWrapper<PortalPromoEvent>()
            .select("ref_code", "event_type", "count(*) as cnt", "count(distinct visitor) as uv")
            .in("ref_code", codes)
            .groupBy("ref_code", "event_type"))) {
            long[] s = stats.computeIfAbsent(Objects.toString(row.get("ref_code")), k -> new long[5]);
            if (PortalPromoEvent.VISIT.equals(row.get("event_type"))) {
                s[0] = toLong(row.get("cnt"));
                s[1] = toLong(row.get("uv"));
            } else if (PortalPromoEvent.CLICK.equals(row.get("event_type"))) {
                s[2] = toLong(row.get("cnt"));
            }
        }
        for (Map<String, Object> row : leadMapper.selectMaps(new QueryWrapper<PortalOfficeLead>()
            .select("ref_code", "status", "count(*) as cnt")
            .in("ref_code", codes)
            .groupBy("ref_code", "status"))) {
            long[] s = stats.computeIfAbsent(Objects.toString(row.get("ref_code")), k -> new long[5]);
            long cnt = toLong(row.get("cnt"));
            s[3] += cnt;
            if (DEAL.equals(Objects.toString(row.get("status")))) {
                s[4] += cnt;
            }
        }
        for (PortalPromoChannelVo vo : channels) {
            long[] s = stats.getOrDefault(vo.getCode(), new long[5]);
            vo.setVisitCount(s[0]);
            vo.setVisitorCount(s[1]);
            vo.setClickCount(s[2]);
            vo.setLeadCount(s[3]);
            vo.setDealCount(s[4]);
        }
    }

    private void save(String type, String refCode, Long productId, String page) {
        try {
            PortalPromoEvent event = new PortalPromoEvent();
            event.setEventType(type);
            event.setRefCode(refCode);
            event.setProductId(productId);
            event.setUserId(StpUtil.isLogin() ? LoginHelper.getUserId() : null);
            event.setVisitor(visitor());
            event.setPage(StringUtils.isBlank(page) ? null : StringUtils.substring(page, 0, 255));
            event.setCreateTime(LocalDateTime.now());
            eventMapper.insert(event);
        } catch (Exception e) {
            // 统计记录失败不影响用户访问和跳转
            log.warn("推广记录写入失败：{}", e.getMessage());
        }
    }

    /**
     * 访客标识：IP 与浏览器信息的 MD5 摘要，只用于去重计数，不保存原始 IP
     */
    private static String visitor() {
        String ip = ServletUtils.getClientIP();
        String ua = ServletUtils.getRequest() == null ? "" : Objects.toString(ServletUtils.getRequest().getHeader("User-Agent"), "");
        return DigestUtils.md5DigestAsHex((ip + "|" + ua).getBytes(StandardCharsets.UTF_8));
    }

    private void checkCodeUnique(String code, Long excludeId) {
        boolean exists = baseMapper.exists(new LambdaQueryWrapper<PortalPromoChannel>()
            .eq(PortalPromoChannel::getCode, code)
            .ne(excludeId != null, PortalPromoChannel::getChannelId, excludeId));
        if (exists) {
            throw new ServiceException("渠道编码 " + code + " 已存在");
        }
    }

    private static long toLong(Object value) {
        return value instanceof Number number ? number.longValue() : 0L;
    }

}
