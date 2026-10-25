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
import org.dromara.portal.domain.PortalStudentAuth;
import org.dromara.portal.domain.PortalWork;
import org.dromara.portal.domain.vo.PortalStatsVo;
import org.dromara.portal.mapper.PortalAgentMapper;
import org.dromara.portal.mapper.PortalComputeApplyMapper;
import org.dromara.portal.mapper.PortalComputeMapper;
import org.dromara.portal.mapper.PortalCooperationApplyMapper;
import org.dromara.portal.mapper.PortalJobApplyMapper;
import org.dromara.portal.mapper.PortalJobMapper;
import org.dromara.portal.mapper.PortalModelMapper;
import org.dromara.portal.mapper.PortalNewsMapper;
import org.dromara.portal.mapper.PortalOpcApplyMapper;
import org.dromara.portal.mapper.PortalStudentAuthMapper;
import org.dromara.portal.mapper.PortalWorkMapper;
import org.dromara.portal.service.IPortalStatsService;
import org.dromara.portal.platform.PlatformClient;
import org.springframework.stereotype.Service;
import tools.jackson.core.type.TypeReference;

import java.util.Map;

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
    private final PortalStudentAuthMapper studentAuthMapper;
    private final PortalWorkMapper workMapper;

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
        vo.setJobCount(jobMapper.selectCount(new LambdaQueryWrapper<PortalJob>()
            .eq(PortalJob::getStatus, ON_SHELF)
            .eq(PortalJob::getAuditStatus, PASSED)));
        vo.setPendingStudentAuth(studentAuthMapper.selectCount(
            new LambdaQueryWrapper<PortalStudentAuth>().eq(PortalStudentAuth::getStatus, PENDING)));
        vo.setPendingTask(jobMapper.selectCount(
            new LambdaQueryWrapper<PortalJob>().eq(PortalJob::getAuditStatus, PENDING)));
        vo.setPendingWork(workMapper.selectCount(
            new LambdaQueryWrapper<PortalWork>().eq(PortalWork::getAuditStatus, PENDING)));
        vo.setVerifiedStudentCount(studentAuthMapper.selectCount(
            new LambdaQueryWrapper<PortalStudentAuth>().eq(PortalStudentAuth::getStatus, PASSED)));
        vo.setWorkCount(workMapper.selectCount(
            new LambdaQueryWrapper<PortalWork>().eq(PortalWork::getAuditStatus, PASSED)));
        long[] catalog = catalogCounts();
        vo.setModelCount(catalog[0]);
        vo.setAgentCount(catalog[1]);
        vo.setComputeCount(catalog[2]);
        vo.setNewsCount(newsMapper.selectCount(
            new LambdaQueryWrapper<PortalNews>().eq(PortalNews::getStatus, ON_SHELF)));
        return vo;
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
