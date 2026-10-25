package org.dromara.portal.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.PageResult;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.MapstructUtils;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.satoken.utils.LoginHelper;
import org.dromara.portal.domain.PortalJob;
import org.dromara.portal.domain.PortalJobApply;
import org.dromara.portal.domain.bo.PortalJobApplyBo;
import org.dromara.portal.domain.vo.PortalJobApplyVo;
import org.dromara.portal.mapper.PortalJobApplyMapper;
import org.dromara.portal.mapper.PortalJobMapper;
import org.dromara.portal.service.IPortalJobApplyService;
import org.dromara.portal.service.IPortalStudentAuthService;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.Objects;

/**
 * 岗位投递 服务层实现
 */
@RequiredArgsConstructor
@Service
public class PortalJobApplyServiceImpl implements IPortalJobApplyService {

    private static final String PENDING = "0";
    private static final String PASSED = "1";
    private static final String REJECTED = "2";
    private static final String CANCELED = "3";

    private final PortalJobApplyMapper baseMapper;
    private final PortalJobMapper jobMapper;
    private final IPortalStudentAuthService studentAuthService;

    @Override
    public PageResult<PortalJobApplyVo> queryPageList(PortalJobApplyBo bo, PageQuery pageQuery) {
        LambdaQueryWrapper<PortalJobApply> lqw = new LambdaQueryWrapper<PortalJobApply>()
            .eq(bo.getJobId() != null, PortalJobApply::getJobId, bo.getJobId())
            .like(StringUtils.isNotBlank(bo.getJobTitle()), PortalJobApply::getJobTitle, bo.getJobTitle())
            .like(StringUtils.isNotBlank(bo.getName()), PortalJobApply::getName, bo.getName())
            .like(StringUtils.isNotBlank(bo.getPhone()), PortalJobApply::getPhone, bo.getPhone())
            .eq(StringUtils.isNotBlank(bo.getStatus()), PortalJobApply::getStatus, bo.getStatus())
            .orderByDesc(PortalJobApply::getCreateTime);
        Page<PortalJobApplyVo> page = baseMapper.selectVoPage(pageQuery.build(), lqw);
        return PageResult.build(page.getRecords(), page.getTotal());
    }

    @Override
    public PortalJobApplyVo queryById(Long applyId) {
        return baseMapper.selectVoById(applyId);
    }

    @Override
    public Boolean deleteByIds(Collection<Long> ids) {
        return baseMapper.deleteByIds(ids) > 0;
    }

    @Override
    public Boolean audit(Long applyId, String status, String auditRemark) {
        if (!PASSED.equals(status) && !REJECTED.equals(status)) {
            throw new ServiceException("处理结果只能是通过初筛或暂不合适");
        }
        PortalJobApply apply = baseMapper.selectById(applyId);
        if (apply == null) {
            throw new ServiceException("投递记录不存在");
        }
        if (!PENDING.equals(apply.getStatus())) {
            throw new ServiceException("该投递已处理，不能重复处理");
        }
        PortalJobApply update = new PortalJobApply();
        update.setApplyId(applyId);
        update.setStatus(status);
        update.setAuditRemark(auditRemark);
        update.setAuditBy(LoginHelper.getUserId());
        update.setAuditTime(LocalDateTime.now());
        return baseMapper.updateById(update) > 0;
    }

    @Override
    public Boolean submit(PortalJobApplyBo bo) {
        PortalJob job = jobMapper.selectById(bo.getJobId());
        if (job == null || !"0".equals(job.getStatus()) || !"1".equals(job.getAuditStatus())) {
            throw new ServiceException("该任务不存在或已下线");
        }
        Long userId = LoginHelper.getUserId();
        if (Objects.equals(job.getPublisherId(), userId)) {
            throw new ServiceException("不能报名自己发布的任务");
        }
        if (!studentAuthService.isVerified(userId)) {
            throw new ServiceException("报名任务需要先完成学生认证");
        }
        boolean applied = baseMapper.exists(new LambdaQueryWrapper<PortalJobApply>()
            .eq(PortalJobApply::getJobId, bo.getJobId())
            .eq(PortalJobApply::getCreateBy, userId)
            .in(PortalJobApply::getStatus, PENDING, PASSED));
        if (applied) {
            throw new ServiceException("你已报名过这个任务，请留意处理结果");
        }
        PortalJobApply apply = MapstructUtils.convert(bo, PortalJobApply.class);
        apply.setApplyId(null);
        apply.setJobTitle(job.getTitle());
        apply.setCompany(job.getCompany());
        apply.setStatus(PENDING);
        apply.setAuditRemark(null);
        apply.setAuditBy(null);
        apply.setAuditTime(null);
        return baseMapper.insert(apply) > 0;
    }

    @Override
    public PageResult<PortalJobApplyVo> queryMyPage(Long userId, PageQuery pageQuery) {
        LambdaQueryWrapper<PortalJobApply> lqw = new LambdaQueryWrapper<PortalJobApply>()
            .eq(PortalJobApply::getCreateBy, userId)
            .orderByDesc(PortalJobApply::getCreateTime);
        Page<PortalJobApplyVo> page = baseMapper.selectVoPage(pageQuery.build(), lqw);
        return PageResult.build(page.getRecords(), page.getTotal());
    }

    @Override
    public Boolean cancel(Long applyId, Long userId) {
        PortalJobApply apply = baseMapper.selectById(applyId);
        if (apply == null || !Objects.equals(apply.getCreateBy(), userId)) {
            throw new ServiceException("投递记录不存在");
        }
        if (!PENDING.equals(apply.getStatus())) {
            throw new ServiceException("只有未处理的投递可以撤回");
        }
        PortalJobApply update = new PortalJobApply();
        update.setApplyId(applyId);
        update.setStatus(CANCELED);
        return baseMapper.updateById(update) > 0;
    }

}
