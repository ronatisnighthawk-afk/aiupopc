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
import org.dromara.portal.domain.PortalOpcApply;
import org.dromara.portal.domain.bo.PortalOpcApplyBo;
import org.dromara.portal.domain.vo.PortalOpcApplyVo;
import org.dromara.portal.mapper.PortalOpcApplyMapper;
import org.dromara.portal.service.IPortalOpcApplyService;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.Objects;

/**
 * OPC 入驻申请 服务层实现
 */
@RequiredArgsConstructor
@Service
public class PortalOpcApplyServiceImpl implements IPortalOpcApplyService {

    private static final String PENDING = "0";
    private static final String APPROVED = "1";
    private static final String REJECTED = "2";
    private static final String CANCELED = "3";

    private final PortalOpcApplyMapper baseMapper;

    @Override
    public PageResult<PortalOpcApplyVo> queryPageList(PortalOpcApplyBo bo, PageQuery pageQuery) {
        LambdaQueryWrapper<PortalOpcApply> lqw = new LambdaQueryWrapper<PortalOpcApply>()
            .like(StringUtils.isNotBlank(bo.getApplicantName()), PortalOpcApply::getApplicantName, bo.getApplicantName())
            .like(StringUtils.isNotBlank(bo.getContactPhone()), PortalOpcApply::getContactPhone, bo.getContactPhone())
            .like(StringUtils.isNotBlank(bo.getProjectName()), PortalOpcApply::getProjectName, bo.getProjectName())
            .eq(StringUtils.isNotBlank(bo.getIndustry()), PortalOpcApply::getIndustry, bo.getIndustry())
            .eq(StringUtils.isNotBlank(bo.getSettleType()), PortalOpcApply::getSettleType, bo.getSettleType())
            .eq(StringUtils.isNotBlank(bo.getStatus()), PortalOpcApply::getStatus, bo.getStatus())
            .orderByDesc(PortalOpcApply::getCreateTime);
        Page<PortalOpcApplyVo> page = baseMapper.selectVoPage(pageQuery.build(), lqw);
        return PageResult.build(page.getRecords(), page.getTotal());
    }

    @Override
    public PortalOpcApplyVo queryById(Long applyId) {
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
        PortalOpcApply apply = baseMapper.selectById(applyId);
        if (apply == null) {
            throw new ServiceException("申请不存在");
        }
        if (!PENDING.equals(apply.getStatus())) {
            throw new ServiceException("该申请已处理，不能重复审核");
        }
        PortalOpcApply update = new PortalOpcApply();
        update.setApplyId(applyId);
        update.setStatus(status);
        update.setAuditRemark(auditRemark);
        update.setAuditBy(LoginHelper.getUserId());
        update.setAuditTime(LocalDateTime.now());
        return baseMapper.updateById(update) > 0;
    }

    @Override
    public Boolean submit(PortalOpcApplyBo bo) {
        boolean hasPending = baseMapper.exists(new LambdaQueryWrapper<PortalOpcApply>()
            .eq(PortalOpcApply::getCreateBy, LoginHelper.getUserId())
            .eq(PortalOpcApply::getStatus, PENDING));
        if (hasPending) {
            throw new ServiceException("你已有一份入驻申请正在审核中，请耐心等待");
        }
        PortalOpcApply apply = MapstructUtils.convert(bo, PortalOpcApply.class);
        apply.setApplyId(null);
        apply.setStatus(PENDING);
        apply.setAuditRemark(null);
        apply.setAuditBy(null);
        apply.setAuditTime(null);
        return baseMapper.insert(apply) > 0;
    }

    @Override
    public PageResult<PortalOpcApplyVo> queryMyPage(Long userId, PageQuery pageQuery) {
        LambdaQueryWrapper<PortalOpcApply> lqw = new LambdaQueryWrapper<PortalOpcApply>()
            .eq(PortalOpcApply::getCreateBy, userId)
            .orderByDesc(PortalOpcApply::getCreateTime);
        Page<PortalOpcApplyVo> page = baseMapper.selectVoPage(pageQuery.build(), lqw);
        return PageResult.build(page.getRecords(), page.getTotal());
    }

    @Override
    public Boolean cancel(Long applyId, Long userId) {
        PortalOpcApply apply = baseMapper.selectById(applyId);
        if (apply == null || !Objects.equals(apply.getCreateBy(), userId)) {
            throw new ServiceException("申请不存在");
        }
        if (!PENDING.equals(apply.getStatus())) {
            throw new ServiceException("只有待审核的申请可以取消");
        }
        PortalOpcApply update = new PortalOpcApply();
        update.setApplyId(applyId);
        update.setStatus(CANCELED);
        return baseMapper.updateById(update) > 0;
    }

}
