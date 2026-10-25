package org.dromara.portal.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dromara.portal.domain.PortalAgent;
import org.dromara.portal.domain.PortalCompute;
import org.dromara.portal.domain.PortalComputeApply;
import org.dromara.portal.domain.PortalCooperationApply;
import org.dromara.portal.domain.PortalJob;
import org.dromara.portal.domain.PortalJobApply;
import org.dromara.portal.domain.PortalModel;
import org.dromara.portal.domain.PortalNews;
import org.dromara.portal.domain.PortalOpcApply;
import org.dromara.portal.domain.PortalWork;
import org.dromara.portal.domain.vo.PortalPublicStatsVo;
import org.dromara.portal.domain.vo.PortalStatsVo;
import org.dromara.portal.mapper.PortalAgentMapper;
import org.dromara.portal.mapper.PortalComputeApplyMapper;
import org.dromara.portal.mapper.PortalComputeMapper;
import org.dromara.portal.mapper.PortalCooperationApplyMapper;
import org.dromara.portal.mapper.PortalJobApplyMapper;
import org.dromara.portal.mapper.PortalJobMapper;
import org.dromara.portal.mapper.PortalMemberMapper;
import org.dromara.portal.mapper.PortalModelMapper;
import org.dromara.portal.mapper.PortalNewsMapper;
import org.dromara.portal.mapper.PortalOpcApplyMapper;
import org.dromara.portal.mapper.PortalWorkMapper;
import org.dromara.portal.service.IPortalStatsService;
import org.dromara.portal.platform.PlatformClient;
import org.springframework.stereotype.Service;
import tools.jackson.core.type.TypeReference;

import java.util.Map;
import java.util.List;

/**
 * 运营总览 服务层实现
 */
@Slf4j
@RequiredArgsConstructor
@Service
public class PortalStatsServiceImpl implements IPortalStatsService {

    private static final String PENDING = "0";
    private static final String ON_SHELF = "0";
    private static final String PASSED = "1";
    private static final String CANCELED = "3";

    /**
     * 服务大厅（11-18）、政策申报辅导（19）、活动报名（20）
     */
    private static final List<String> SERVICE_TYPES =
        List.of("11", "12", "13", "14", "15", "16", "17", "18", "19", "20");

    /**
     * 门户公开数据的缓存时间
     */
    private static final long PUBLIC_TTL_MILLIS = 60_000;

    private final PortalOpcApplyMapper opcApplyMapper;
    private final PortalJobApplyMapper jobApplyMapper;
    private final PortalCooperationApplyMapper cooperationApplyMapper;
    private final PortalComputeApplyMapper computeApplyMapper;
    private final PortalJobMapper jobMapper;
    private final PortalModelMapper modelMapper;
    private final PortalAgentMapper agentMapper;
    private final PortalComputeMapper computeMapper;
    private final PlatformClient platform;
    private final PortalNewsMapper newsMapper;
    private final PortalWorkMapper workMapper;
    private final PortalMemberMapper memberMapper;

    private volatile PortalPublicStatsVo publicCache;
    private volatile long publicCachedAt;

    @Override
    public PortalStatsVo overview() {
        PortalStatsVo vo = new PortalStatsVo();
        vo.setPendingOpcApply(opcApplyMapper.selectCount(
            new LambdaQueryWrapper<PortalOpcApply>().eq(PortalOpcApply::getStatus, PENDING)));
        vo.setPendingJobApply(jobApplyMapper.selectCount(
            new LambdaQueryWrapper<PortalJobApply>().eq(PortalJobApply::getStatus, PENDING)));
        vo.setPendingCooperationApply(cooperationApplyMapper.selectCount(
            new LambdaQueryWrapper<PortalCooperationApply>().eq(PortalCooperationApply::getStatus, PENDING)));
        // 园区版、校园版的算力申请在公共 AI 平台审核，本站没有待办
        vo.setPendingComputeApply(platform.isRemote() ? 0L : computeApplyMapper.selectCount(
            new LambdaQueryWrapper<PortalComputeApply>().eq(PortalComputeApply::getStatus, PENDING)));
        vo.setPendingTask(jobMapper.selectCount(
            new LambdaQueryWrapper<PortalJob>().eq(PortalJob::getAuditStatus, PENDING)));
        vo.setPendingWork(workMapper.selectCount(
            new LambdaQueryWrapper<PortalWork>().eq(PortalWork::getAuditStatus, PENDING)));
        vo.setJobCount(countDemands());
        long[] catalog = catalogCounts();
        vo.setModelCount(catalog[0]);
        vo.setAgentCount(catalog[1]);
        vo.setComputeCount(catalog[2]);
        vo.setNewsCount(newsMapper.selectCount(
            new LambdaQueryWrapper<PortalNews>().eq(PortalNews::getStatus, ON_SHELF)));
        vo.setWorkCount(countWorks());
        vo.setSettledCount(countSettled());
        vo.setMemberCount(memberMapper.countActiveUsers());
        vo.setMatchCount(countMatches());
        vo.setServiceCount(countServices());
        return vo;
    }

    @Override
    public PortalPublicStatsVo publicStats() {
        PortalPublicStatsVo cached = publicCache;
        if (cached != null && System.currentTimeMillis() - publicCachedAt < PUBLIC_TTL_MILLIS) {
            return cached;
        }
        PortalPublicStatsVo vo = new PortalPublicStatsVo();
        vo.setSettledCount(countSettled());
        vo.setMemberCount(memberMapper.countActiveUsers());
        vo.setDemandCount(countDemands());
        vo.setMatchCount(countMatches());
        vo.setServiceCount(countServices());
        long[] catalog = catalogCounts();
        vo.setModelCount(catalog[0]);
        vo.setAgentCount(catalog[1]);
        vo.setComputeCount(catalog[2]);
        vo.setWorkCount(countWorks());
        publicCache = vo;
        publicCachedAt = System.currentTimeMillis();
        return vo;
    }

    private long countSettled() {
        return opcApplyMapper.selectCount(new LambdaQueryWrapper<PortalOpcApply>().eq(PortalOpcApply::getStatus, PASSED));
    }

    private long countDemands() {
        return jobMapper.selectCount(new LambdaQueryWrapper<PortalJob>()
            .eq(PortalJob::getStatus, ON_SHELF)
            .eq(PortalJob::getAuditStatus, PASSED));
    }

    private long countMatches() {
        return jobApplyMapper.selectCount(new LambdaQueryWrapper<PortalJobApply>().ne(PortalJobApply::getStatus, CANCELED));
    }

    private long countServices() {
        return cooperationApplyMapper.selectCount(new LambdaQueryWrapper<PortalCooperationApply>()
            .in(PortalCooperationApply::getCoopType, SERVICE_TYPES)
            .ne(PortalCooperationApply::getStatus, CANCELED));
    }

    private long countWorks() {
        return workMapper.selectCount(new LambdaQueryWrapper<PortalWork>().eq(PortalWork::getAuditStatus, PASSED));
    }

    /**
     * 上架的模型、智能体、算力数量。园区版、校园版的目录由公共 AI 平台统一维护，向平台取（平台暂时不可用时为 0）
     */
    private long[] catalogCounts() {
        if (platform.isRemote()) {
            try {
                Map<String, Object> remote = platform.get("/portal/open/stats", null, new TypeReference<Map<String, Object>>() {
                });
                return new long[]{number(remote, "modelCount"), number(remote, "agentCount"), number(remote, "computeCount")};
            } catch (Exception e) {
                log.warn("读取公共 AI 平台的目录数量失败：{}", e.getMessage());
                return new long[3];
            }
        }
        return new long[]{
            modelMapper.selectCount(new LambdaQueryWrapper<PortalModel>().eq(PortalModel::getStatus, ON_SHELF)),
            agentMapper.selectCount(new LambdaQueryWrapper<PortalAgent>().eq(PortalAgent::getStatus, ON_SHELF)),
            computeMapper.selectCount(new LambdaQueryWrapper<PortalCompute>().eq(PortalCompute::getStatus, ON_SHELF))};
    }

    private static long number(Map<String, Object> map, String key) {
        Object value = map == null ? null : map.get(key);
        return value instanceof Number n ? n.longValue() : 0L;
    }

}
