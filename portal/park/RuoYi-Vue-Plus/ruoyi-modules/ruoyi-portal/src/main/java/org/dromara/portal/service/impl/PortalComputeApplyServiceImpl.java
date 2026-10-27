package org.dromara.portal.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.PageResult;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.MapstructUtils;
import org.dromara.common.core.utils.ServletUtils;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.satoken.utils.LoginHelper;
import org.dromara.portal.domain.PortalCompute;
import org.dromara.portal.domain.PortalComputeApply;
import org.dromara.portal.domain.bo.PortalComputeApplyBo;
import org.dromara.portal.domain.vo.PortalComputeApplyVo;
import org.dromara.portal.domain.vo.PortalVoucherVo;
import org.dromara.portal.mapper.PortalComputeApplyMapper;
import org.dromara.portal.mapper.PortalComputeMapper;
import org.dromara.portal.platform.PlatformClient;
import org.dromara.portal.service.IPortalComputeApplyService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.core.type.TypeReference;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 算力申请 服务层实现：算力目录和申请由公共 AI 平台统一管理，平台在本地处理，园区版、校园版门户提交的申请转给平台。
 * 平台运营审核通过时可以选择用申请人的算力券抵扣，交付仍走人工。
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
    private final PlatformClient platform;
    private final PortalCentralAuthService centralAuth;
    private final PortalWalletService walletService;
    private final PortalNotifyService notifyService;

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
    @Transactional(rollbackFor = Exception.class)
    public Boolean audit(Long applyId, String status, String auditRemark, BigDecimal voucherAmount) {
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
        boolean deduct = voucherAmount != null && voucherAmount.signum() > 0;
        if (deduct && !APPROVED.equals(status)) {
            throw new ServiceException("只有审核通过时才能用算力券抵扣");
        }
        PortalComputeApply update = new PortalComputeApply();
        update.setApplyId(applyId);
        update.setStatus(status);
        update.setAuditRemark(auditRemark);
        update.setAuditBy(LoginHelper.getUserId());
        update.setAuditTime(LocalDateTime.now());
        Long owner = ownerPlatformUser(apply);
        if (deduct) {
            // 算力券抵扣（规则 3）：和审核结果在同一个事务里，券不够时整笔不审
            if (owner == null) {
                throw new ServiceException("申请人没有关联 AI 平台账号，不能用算力券抵扣");
            }
            update.setVoucherAmount(walletService.deductCompute(owner, voucherAmount, "compute:" + applyId));
        }
        boolean done = baseMapper.updateById(update) > 0;
        if (done) {
            // 站内消息 + 短信（短信在事务提交后才发）
            notifyService.computeAudited(apply, owner, status, auditRemark, update.getVoucherAmount());
        }
        return done;
    }

    @Override
    public List<PortalVoucherVo> applicantVouchers(Long applyId) {
        PortalComputeApply apply = baseMapper.selectById(applyId);
        Long owner = apply == null ? null : ownerPlatformUser(apply);
        return owner == null ? List.of() : walletService.availableCompute(owner);
    }

    /**
     * 申请人的平台用户：平台自己的用户就是提交人；门户转来的看统一认证关联
     */
    private static Long ownerPlatformUser(PortalComputeApply apply) {
        if (apply.getPlatformUserId() != null) {
            return apply.getPlatformUserId();
        }
        return apply.getExtSource() == null && apply.getCreateBy() != null && apply.getCreateBy() > 0 ? apply.getCreateBy() : null;
    }

    @Override
    public Boolean submit(PortalComputeApplyBo bo) {
        if (platform.isRemote()) {
            // 园区版、校园版：申请统一进公共 AI 平台，由平台运营在 ai-ops 审核
            Map<String, Object> query = new HashMap<>();
            query.put("extUserId", LoginHelper.getUserId());
            query.put("sourceHost", currentHost());
            query.put("platformUserId", centralAuth.platformUserIdOf(LoginHelper.getUserId()));
            platform.post("/portal/internal/compute/apply", query, applyBody(bo), null);
            return true;
        }
        return save(bo, null, LoginHelper.getUserId(), currentHost(), LoginHelper.getUserId());
    }

    @Override
    public Boolean submitExternal(String source, Long extUserId, String sourceHost, Long platformUserId, PortalComputeApplyBo bo) {
        return save(bo, source, extUserId, StringUtils.substring(sourceHost, 0, 100), platformUserId);
    }

    /**
     * 写入申请。source 为空时 userId 是本平台的用户（审计字段自动记为提交人），否则是来源版本（park / edu）里的用户；
     * platformUserId 是申请人的平台用户（门户的用户统一认证关联了才有）
     */
    private boolean save(PortalComputeApplyBo bo, String source, Long userId, String sourceHost, Long platformUserId) {
        PortalCompute compute = computeMapper.selectById(bo.getComputeId());
        if (compute == null || !"0".equals(compute.getStatus())) {
            throw new ServiceException("该算力资源不存在或已下架");
        }
        PortalComputeApply apply = MapstructUtils.convert(bo, PortalComputeApply.class);
        apply.setApplyId(null);
        apply.setComputeName(compute.getName());
        apply.setSourceHost(sourceHost);
        apply.setExtSource(source);
        apply.setExtUserId(source == null ? null : userId);
        apply.setPlatformUserId(platformUserId);
        apply.setVoucherAmount(null);
        apply.setStatus(PENDING);
        apply.setAuditRemark(null);
        apply.setAuditBy(null);
        apply.setAuditTime(null);
        return baseMapper.insert(apply) > 0;
    }

    /**
     * 转给平台的字段：只带用户填写的内容，审计字段由平台自己填
     */
    private static Map<String, Object> applyBody(PortalComputeApplyBo bo) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("computeId", bo.getComputeId());
        body.put("companyName", bo.getCompanyName());
        body.put("contactName", bo.getContactName());
        body.put("contactPhone", bo.getContactPhone());
        body.put("quantity", bo.getQuantity());
        body.put("durationMonths", bo.getDurationMonths());
        body.put("purpose", bo.getPurpose());
        return body;
    }

    /**
     * 某个用户的申请：本平台的用户按提交人查，其他版本的用户按来源版本和该版本里的用户ID查
     */
    private static LambdaQueryWrapper<PortalComputeApply> ownerQuery(String source, Long userId) {
        LambdaQueryWrapper<PortalComputeApply> lqw = new LambdaQueryWrapper<>();
        return source == null
            ? lqw.eq(PortalComputeApply::getCreateBy, userId).isNull(PortalComputeApply::getExtSource)
            : lqw.eq(PortalComputeApply::getExtSource, source).eq(PortalComputeApply::getExtUserId, userId);
    }

    /**
     * 提交时访问的域名（门户 / 平台的 nginx 会原样转发 Host），用来区分申请来自哪个站点
     */
    private static String currentHost() {
        HttpServletRequest request = ServletUtils.getRequest();
        if (request == null || StringUtils.isBlank(request.getServerName())) {
            return null;
        }
        return StringUtils.substring(request.getServerName(), 0, 100);
    }

    @Override
    public PageResult<PortalComputeApplyVo> queryMyPage(Long userId, PageQuery pageQuery) {
        if (platform.isRemote()) {
            Map<String, Object> query = new HashMap<>();
            query.put("extUserId", userId);
            query.put("pageNum", pageQuery.getPageNum());
            query.put("pageSize", pageQuery.getPageSize());
            return platform.get("/portal/internal/compute/apply/list", query, new TypeReference<PageResult<PortalComputeApplyVo>>() {
            });
        }
        return userPage(ownerQuery(null, userId), pageQuery);
    }

    @Override
    public PageResult<PortalComputeApplyVo> queryExternalPage(String source, Long extUserId, PageQuery pageQuery) {
        return userPage(ownerQuery(source, extUserId), pageQuery);
    }

    private PageResult<PortalComputeApplyVo> userPage(LambdaQueryWrapper<PortalComputeApply> lqw, PageQuery pageQuery) {
        Page<PortalComputeApplyVo> page = baseMapper.selectVoPage(pageQuery.build(), lqw.orderByDesc(PortalComputeApply::getCreateTime));
        return PageResult.build(page.getRecords(), page.getTotal());
    }

    @Override
    public Boolean cancel(Long applyId, Long userId) {
        if (platform.isRemote()) {
            Map<String, Object> query = new HashMap<>();
            query.put("extUserId", userId);
            platform.post("/portal/internal/compute/apply/" + applyId + "/cancel", query, Map.of(), null);
            return true;
        }
        return cancelOwned(applyId, null, userId);
    }

    @Override
    public Boolean cancelExternal(String source, Long extUserId, Long applyId) {
        return cancelOwned(applyId, source, extUserId);
    }

    private boolean cancelOwned(Long applyId, String source, Long userId) {
        PortalComputeApply apply = applyId == null ? null : baseMapper.selectOne(ownerQuery(source, userId).eq(PortalComputeApply::getApplyId, applyId));
        if (apply == null) {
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
