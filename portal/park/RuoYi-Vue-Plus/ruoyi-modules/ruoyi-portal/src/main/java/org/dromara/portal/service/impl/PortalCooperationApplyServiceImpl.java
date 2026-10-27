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
import org.dromara.portal.domain.PortalCooperationApply;
import org.dromara.portal.domain.bo.PortalCooperationApplyBo;
import org.dromara.portal.domain.vo.PortalCooperationApplyVo;
import org.dromara.portal.mapper.PortalCooperationApplyMapper;
import org.dromara.portal.service.IPortalCooperationApplyService;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.Objects;

/**
 * 合作申请 服务层实现
 */
@RequiredArgsConstructor
@Service
public class PortalCooperationApplyServiceImpl implements IPortalCooperationApplyService {

    private static final String PENDING = "0";
    private static final String CONNECTED = "1";
    private static final String CLOSED = "2";
    private static final String CANCELED = "3";

    private final PortalCooperationApplyMapper baseMapper;
    private final PortalNotifyService notifyService;

    @Override
    public PageResult<PortalCooperationApplyVo> queryPageList(PortalCooperationApplyBo bo, PageQuery pageQuery) {
        LambdaQueryWrapper<PortalCooperationApply> lqw = new LambdaQueryWrapper<PortalCooperationApply>()
            .eq(StringUtils.isNotBlank(bo.getCoopType()), PortalCooperationApply::getCoopType, bo.getCoopType())
            .like(StringUtils.isNotBlank(bo.getOrgName()), PortalCooperationApply::getOrgName, bo.getOrgName())
            .like(StringUtils.isNotBlank(bo.getContactPhone()), PortalCooperationApply::getContactPhone, bo.getContactPhone())
            .eq(StringUtils.isNotBlank(bo.getStatus()), PortalCooperationApply::getStatus, bo.getStatus())
            .orderByDesc(PortalCooperationApply::getCreateTime);
        Page<PortalCooperationApplyVo> page = baseMapper.selectVoPage(pageQuery.build(), lqw);
        return PageResult.build(page.getRecords(), page.getTotal());
    }

    @Override
    public PortalCooperationApplyVo queryById(Long applyId) {
        return baseMapper.selectVoById(applyId);
    }

    @Override
    public Boolean deleteByIds(Collection<Long> ids) {
        return baseMapper.deleteByIds(ids) > 0;
    }

    @Override
    public Boolean audit(Long applyId, String status, String auditRemark) {
        if (!CONNECTED.equals(status) && !CLOSED.equals(status)) {
            throw new ServiceException("处理结果只能是已对接或已关闭");
        }
        PortalCooperationApply apply = baseMapper.selectById(applyId);
        if (apply == null) {
            throw new ServiceException("申请不存在");
        }
        if (!PENDING.equals(apply.getStatus())) {
            throw new ServiceException("该申请已处理，不能重复处理");
        }
        PortalCooperationApply update = new PortalCooperationApply();
        update.setApplyId(applyId);
        update.setStatus(status);
        update.setAuditRemark(auditRemark);
        update.setAuditBy(LoginHelper.getUserId());
        update.setAuditTime(LocalDateTime.now());
        boolean done = baseMapper.updateById(update) > 0;
        if (done) {
            // 只发站内消息
            notifyService.coopHandled(apply, status, auditRemark);
        }
        return done;
    }

    @Override
    public Boolean submit(PortalCooperationApplyBo bo) {
        PortalCooperationApply apply = MapstructUtils.convert(bo, PortalCooperationApply.class);
        apply.setApplyId(null);
        apply.setStatus(PENDING);
        apply.setAuditRemark(null);
        apply.setAuditBy(null);
        apply.setAuditTime(null);
        return baseMapper.insert(apply) > 0;
    }

    @Override
    public PageResult<PortalCooperationApplyVo> queryMyPage(Long userId, PageQuery pageQuery) {
        LambdaQueryWrapper<PortalCooperationApply> lqw = new LambdaQueryWrapper<PortalCooperationApply>()
            .eq(PortalCooperationApply::getCreateBy, userId)
            .orderByDesc(PortalCooperationApply::getCreateTime);
        Page<PortalCooperationApplyVo> page = baseMapper.selectVoPage(pageQuery.build(), lqw);
        return PageResult.build(page.getRecords(), page.getTotal());
    }

    @Override
    public Boolean cancel(Long applyId, Long userId) {
        PortalCooperationApply apply = baseMapper.selectById(applyId);
        if (apply == null || !Objects.equals(apply.getCreateBy(), userId)) {
            throw new ServiceException("申请不存在");
        }
        if (!PENDING.equals(apply.getStatus())) {
            throw new ServiceException("只有待对接的申请可以取消");
        }
        PortalCooperationApply update = new PortalCooperationApply();
        update.setApplyId(applyId);
        update.setStatus(CANCELED);
        return baseMapper.updateById(update) > 0;
    }

}
