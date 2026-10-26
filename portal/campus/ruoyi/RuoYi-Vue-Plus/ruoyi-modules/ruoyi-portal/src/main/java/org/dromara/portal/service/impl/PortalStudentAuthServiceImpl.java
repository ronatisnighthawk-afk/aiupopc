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
import org.dromara.portal.domain.PortalApplySummary;
import org.dromara.portal.domain.PortalStudentAuth;
import org.dromara.portal.domain.bo.PortalStudentAuthBo;
import org.dromara.portal.domain.vo.PortalStudentAuthVo;
import org.dromara.portal.mapper.PortalStudentAuthMapper;
import org.dromara.portal.platform.PortalApplySync;
import org.dromara.portal.service.IPortalStudentAuthService;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.Year;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.regex.Pattern;

/**
 * 学生认证 服务层实现
 * <p>
 * 学生提交学信网在线验证码，运营人员到学信网核验后审核。
 * 同一个账号同时只能有一份待审核或已通过的认证；同一个验证码不能被多个账号使用。
 * 提交、审核、撤回时把摘要推给公共 AI 平台的申请中心；认证通过时平台按规则自动发券（默认不发），
 * 发放结果记在 quota_status / quota_remark 上，学生在认证页能看到。
 */
@RequiredArgsConstructor
@Service
public class PortalStudentAuthServiceImpl implements IPortalStudentAuthService {

    private static final String PENDING = "0";
    private static final String APPROVED = "1";
    private static final String REJECTED = "2";
    private static final String CANCELED = "3";

    private static final String QUOTA_NOT_GRANTED = "0";

    /**
     * 学信网在线验证码：字母和数字
     */
    private static final Pattern CHSI_CODE = Pattern.compile("^[A-Z0-9]{8,32}$");

    private final PortalStudentAuthMapper baseMapper;
    private final PortalApplySync applySync;

    @Override
    public PageResult<PortalStudentAuthVo> queryPageList(PortalStudentAuthBo bo, PageQuery pageQuery) {
        LambdaQueryWrapper<PortalStudentAuth> lqw = new LambdaQueryWrapper<PortalStudentAuth>()
            .like(StringUtils.isNotBlank(bo.getRealName()), PortalStudentAuth::getRealName, bo.getRealName())
            .like(StringUtils.isNotBlank(bo.getSchool()), PortalStudentAuth::getSchool, bo.getSchool())
            .eq(StringUtils.isNotBlank(bo.getChsiCode()), PortalStudentAuth::getChsiCode, normalizeCode(bo.getChsiCode()))
            .eq(StringUtils.isNotBlank(bo.getDegree()), PortalStudentAuth::getDegree, bo.getDegree())
            .eq(StringUtils.isNotBlank(bo.getStatus()), PortalStudentAuth::getStatus, bo.getStatus())
            .orderByDesc(PortalStudentAuth::getCreateTime);
        Page<PortalStudentAuthVo> page = baseMapper.selectVoPage(pageQuery.build(), lqw);
        return PageResult.build(page.getRecords(), page.getTotal());
    }

    @Override
    public PortalStudentAuthVo queryById(Long authId) {
        return baseMapper.selectVoById(authId);
    }

    @Override
    public Boolean deleteByIds(Collection<Long> ids) {
        return baseMapper.deleteByIds(ids) > 0;
    }

    @Override
    public String audit(Long authId, String status, String auditRemark) {
        if (!APPROVED.equals(status) && !REJECTED.equals(status)) {
            throw new ServiceException("审核结果只能是通过或驳回");
        }
        if (REJECTED.equals(status) && StringUtils.isBlank(auditRemark)) {
            throw new ServiceException("驳回时请写明原因，方便学生修改后重新提交");
        }
        PortalStudentAuth auth = baseMapper.selectById(authId);
        if (auth == null) {
            throw new ServiceException("认证记录不存在");
        }
        if (!PENDING.equals(auth.getStatus())) {
            throw new ServiceException("该认证已处理，不能重复审核");
        }
        PortalStudentAuth update = new PortalStudentAuth();
        update.setAuthId(authId);
        update.setStatus(status);
        update.setAuditRemark(auditRemark);
        update.setAuditBy(LoginHelper.getUserId());
        update.setAuditTime(LocalDateTime.now());
        if (baseMapper.updateById(update) == 0) {
            throw new ServiceException("审核失败，请刷新后重试");
        }
        // 摘要推给公共 AI 平台申请中心；认证通过时平台按规则自动发券（默认不发），结果记在额度发放状态上
        String note = applySync.push(PortalApplySummary.STUDENT, authId);
        return StringUtils.isBlank(note) ? "审核完成" : "审核完成。" + note;
    }

    @Override
    public Boolean submit(PortalStudentAuthBo bo) {
        Long userId = LoginHelper.getUserId();
        String code = normalizeCode(bo.getChsiCode());
        if (!CHSI_CODE.matcher(code).matches()) {
            throw new ServiceException("学信网在线验证码只包含字母和数字，请对照验证报告重新填写");
        }
        if (bo.getEntryYear() > Year.now().getValue() + 1) {
            throw new ServiceException("入学年份不正确");
        }

        List<PortalStudentAuth> active = baseMapper.selectList(new LambdaQueryWrapper<PortalStudentAuth>()
            .in(PortalStudentAuth::getStatus, PENDING, APPROVED)
            .and(w -> w.eq(PortalStudentAuth::getCreateBy, userId).or().eq(PortalStudentAuth::getChsiCode, code)));
        for (PortalStudentAuth record : active) {
            if (!Objects.equals(record.getCreateBy(), userId)) {
                throw new ServiceException("这个验证码已被其他账号使用，如有疑问请联系社区运营");
            }
            throw new ServiceException(APPROVED.equals(record.getStatus())
                ? "你已完成学生认证，无需重复提交" : "你的认证正在审核中，请耐心等待");
        }

        PortalStudentAuth auth = MapstructUtils.convert(bo, PortalStudentAuth.class);
        auth.setAuthId(null);
        auth.setChsiCode(code);
        auth.setStatus(PENDING);
        auth.setAuditRemark(null);
        auth.setAuditBy(null);
        auth.setAuditTime(null);
        auth.setQuotaStatus(QUOTA_NOT_GRANTED);
        auth.setQuotaRemark(null);
        boolean ok = baseMapper.insert(auth) > 0;
        applySync.push(PortalApplySummary.STUDENT, auth.getAuthId());
        return ok;
    }

    @Override
    public PortalStudentAuthVo queryMine(Long userId) {
        return baseMapper.selectVoOne(new LambdaQueryWrapper<PortalStudentAuth>()
            .eq(PortalStudentAuth::getCreateBy, userId)
            .orderByDesc(PortalStudentAuth::getCreateTime)
            .last("limit 1"));
    }

    @Override
    public Boolean cancel(Long authId, Long userId) {
        PortalStudentAuth auth = baseMapper.selectById(authId);
        if (auth == null || !Objects.equals(auth.getCreateBy(), userId)) {
            throw new ServiceException("认证记录不存在");
        }
        if (!PENDING.equals(auth.getStatus())) {
            throw new ServiceException("只有待审核的认证可以撤回");
        }
        PortalStudentAuth update = new PortalStudentAuth();
        update.setAuthId(authId);
        update.setStatus(CANCELED);
        boolean ok = baseMapper.updateById(update) > 0;
        applySync.push(PortalApplySummary.STUDENT, authId);
        return ok;
    }

    @Override
    public boolean isVerified(Long userId) {
        return userId != null && baseMapper.exists(new LambdaQueryWrapper<PortalStudentAuth>()
            .eq(PortalStudentAuth::getCreateBy, userId)
            .eq(PortalStudentAuth::getStatus, APPROVED));
    }

    @Override
    public PortalStudentAuthVo queryApproved(Long userId) {
        if (userId == null) {
            return null;
        }
        return baseMapper.selectVoOne(new LambdaQueryWrapper<PortalStudentAuth>()
            .eq(PortalStudentAuth::getCreateBy, userId)
            .eq(PortalStudentAuth::getStatus, APPROVED)
            .orderByDesc(PortalStudentAuth::getAuditTime)
            .last("limit 1"));
    }

    @Override
    public Set<Long> filterVerified(Collection<Long> userIds) {
        if (userIds == null || userIds.isEmpty()) {
            return Set.of();
        }
        return baseMapper.selectList(new LambdaQueryWrapper<PortalStudentAuth>()
                .select(PortalStudentAuth::getCreateBy)
                .in(PortalStudentAuth::getCreateBy, userIds)
                .eq(PortalStudentAuth::getStatus, APPROVED))
            .stream()
            .map(PortalStudentAuth::getCreateBy)
            .collect(Collectors.toSet());
    }

    /**
     * 验证码统一去掉空白并转大写，避免同一个码因为大小写或空格被当成不同的码
     */
    private static String normalizeCode(String code) {
        return code == null ? "" : code.replaceAll("\\s+", "").toUpperCase(Locale.ROOT);
    }

}
