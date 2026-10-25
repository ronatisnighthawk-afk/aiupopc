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
import org.dromara.portal.mapper.PortalComputeApplyMapper;
import org.dromara.portal.mapper.PortalComputeMapper;
import org.dromara.portal.platform.PlatformClient;
import org.dromara.portal.service.IPortalComputeApplyService;
import org.springframework.stereotype.Service;
import tools.jackson.core.type.TypeReference;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 算力申请 服务层实现：算力目录和申请由公共 AI 平台统一管理，平台在本地处理，园区版、校园版门户提交的申请转给平台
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
        if (platform.isRemote()) {
            // 园区版、校园版：申请统一进公共 AI 平台，由平台运营在 ai-ops 审核
            Map<String, Object> query = new HashMap<>();
            query.put("extUserId", LoginHelper.getUserId());
            query.put("sourceHost", currentHost());
            platform.post("/portal/internal/compute/apply", query, applyBody(bo), null);
            return true;
        }
        return save(bo, null, LoginHelper.getUserId(), currentHost());
    }

    @Override
    public Boolean submitExternal(String source, Long extUserId, String sourceHost, PortalComputeApplyBo bo) {
        return save(bo, source, extUserId, StringUtils.substring(sourceHost, 0, 100));
    }

    /**
     * 写入申请。source 为空时 userId 是本平台的用户（审计字段自动记为提交人），否则是来源版本（park / edu）里的用户
     */
    private boolean save(PortalComputeApplyBo bo, String source, Long userId, String sourceHost) {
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
