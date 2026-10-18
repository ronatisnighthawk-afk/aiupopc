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
import org.dromara.portal.domain.PortalCompute;
import org.dromara.portal.domain.PortalComputeApply;
import org.dromara.portal.domain.bo.PortalComputeApplyBo;
import org.dromara.portal.domain.vo.PortalComputeApplyVo;
import org.dromara.portal.mapper.PortalComputeApplyMapper;
import org.dromara.portal.mapper.PortalComputeMapper;
import org.dromara.portal.service.IPortalComputeApplyService;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.Objects;

/**
 * 算力申请 服务层实现
 */
@RequiredArgsConstructor
@Service
public class PortalComputeApplyServiceImpl implements IPortalComputeApplyService {

    private static final String PENDING = "0";
    private static final String APPROVED = "1";
    private static final String REJECTED = "2";
    private static final String CANCELED = "3";

    private final PortalComputeApplyMapper baseMapper;
    private final PortalComputeMapper computeMapper;

    @Override
    public PageResult<PortalComputeApplyVo> queryPageList(PortalComputeApplyBo bo, PageQuery pageQuery) {
        LambdaQueryWrapper<PortalComputeApply> lqw = new LambdaQueryWrapper<PortalComputeApply>()
            .like(StringUtils.isNotBlank(bo.getCompanyName()), PortalComputeApply::getCompanyName, bo.getCompanyName())
            .like(StringUtils.isNotBlank(bo.getContactPhone()), PortalComputeApply::getContactPhone, bo.getContactPhone())
            .like(StringUtils.isNotBlank(bo.getComputeName()), PortalComputeApply::getComputeName, bo.getComputeName())
            .eq(StringUtils.isNotBlank(bo.getStatus()), PortalComputeApply::getStatus, bo.getStatus())
            .orderByDesc(PortalComputeApply::getCreateTime);
        Page<PortalComputeApplyVo> page = baseMapper.selectVoPage(pageQuery.build(), lqw);
        return PageResult.build(page.getRecords(), page.getTotal());
    }

    @Override
    public PortalComputeApplyVo queryById(Long applyId) {
        return baseMapper.selectVoById(applyId);
    }

    @Override
    public Boolean deleteByIds(Collection<Long> ids) {
        return baseMapper.deleteByIds(ids) > 0;
    }

    @Override
    public Boolean audit(Long applyId, String status, String auditRemark) {
        if (!APPROVED.equals(status) && !REJECTED.equals(status)) {
            throw new ServiceException("审核结果只能是通过或驳回");
        }
        PortalComputeApply apply = baseMapper.selectById(applyId);
        if (apply == null) {
            throw new ServiceException("申请不存在");
        }
        if (!PENDING.equals(apply.getStatus())) {
            throw new ServiceException("该申请已处理，不能重复审核");
        }
        PortalComputeApply update = new PortalComputeApply();
        update.setApplyId(applyId);
        update.setStatus(status);
        update.setAuditRemark(auditRemark);
        update.setAuditBy(LoginHelper.getUserId());
        update.setAuditTime(LocalDateTime.now());
        return baseMapper.updateById(update) > 0;
    }

    @Override
    public Boolean submit(PortalComputeApplyBo bo) {
        PortalCompute compute = computeMapper.selectById(bo.getComputeId());
        if (compute == null || !"0".equals(compute.getStatus())) {
            throw new ServiceException("该算力资源不存在或已下架");
        }
        PortalComputeApply apply = MapstructUtils.convert(bo, PortalComputeApply.class);
        apply.setApplyId(null);
        apply.setComputeName(compute.getName());
        apply.setStatus(PENDING);
        apply.setAuditRemark(null);
        apply.setAuditBy(null);
        apply.setAuditTime(null);
        return baseMapper.insert(apply) > 0;
    }

    @Override
    public PageResult<PortalComputeApplyVo> queryMyPage(Long userId, PageQuery pageQuery) {
        LambdaQueryWrapper<PortalComputeApply> lqw = new LambdaQueryWrapper<PortalComputeApply>()
            .eq(PortalComputeApply::getCreateBy, userId)
            .orderByDesc(PortalComputeApply::getCreateTime);
        Page<PortalComputeApplyVo> page = baseMapper.selectVoPage(pageQuery.build(), lqw);
        return PageResult.build(page.getRecords(), page.getTotal());
    }

    @Override
    public Boolean cancel(Long applyId, Long userId) {
        PortalComputeApply apply = baseMapper.selectById(applyId);
        if (apply == null || !Objects.equals(apply.getCreateBy(), userId)) {
            throw new ServiceException("申请不存在");
        }
        if (!PENDING.equals(apply.getStatus())) {
            throw new ServiceException("只有待审核的申请可以取消");
        }
        PortalComputeApply update = new PortalComputeApply();
        update.setApplyId(applyId);
        update.setStatus(CANCELED);
        return baseMapper.updateById(update) > 0;
    }

}
