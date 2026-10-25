package org.dromara.portal.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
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
import org.springframework.stereotype.Service;

/**
 * 运营总览 服务层实现
 */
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
        vo.setPendingComputeApply(computeApplyMapper.selectCount(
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
        vo.setModelCount(modelMapper.selectCount(
            new LambdaQueryWrapper<PortalModel>().eq(PortalModel::getStatus, ON_SHELF)));
        vo.setAgentCount(agentMapper.selectCount(
            new LambdaQueryWrapper<PortalAgent>().eq(PortalAgent::getStatus, ON_SHELF)));
        vo.setComputeCount(computeMapper.selectCount(
            new LambdaQueryWrapper<PortalCompute>().eq(PortalCompute::getStatus, ON_SHELF)));
        vo.setNewsCount(newsMapper.selectCount(
            new LambdaQueryWrapper<PortalNews>().eq(PortalNews::getStatus, ON_SHELF)));
        return vo;
    }

}
