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
import org.dromara.portal.domain.PortalOfficeLead;
import org.dromara.portal.domain.PortalOfficeProduct;
import org.dromara.portal.domain.bo.PortalOfficeLeadBo;
import org.dromara.portal.domain.vo.PortalOfficeLeadVo;
import org.dromara.portal.mapper.PortalOfficeLeadMapper;
import org.dromara.portal.mapper.PortalOfficeProductMapper;
import org.dromara.portal.platform.PlatformClient;
import org.dromara.portal.service.IPortalOfficeLeadService;
import org.dromara.portal.service.IPortalPromoService;
import org.dromara.system.api.model.LoginUser;
import org.springframework.stereotype.Service;
import tools.jackson.core.type.TypeReference;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

/**
 * AI 办公咨询线索 服务层实现：公共 AI 平台在本地处理，园区版、校园版门户提交的咨询转给平台
 */
@RequiredArgsConstructor
@Service
public class PortalOfficeLeadServiceImpl implements IPortalOfficeLeadService {

    private static final String NEW = "0";
    private static final Set<String> STATUSES = Set.of("0", "1", "2", "3", "4");
    private static final String ON_SHELF = "0";
    /**
     * 同一用户对同一产品、同一类型的重复提交间隔
     */
    private static final int REPEAT_MINUTES = 10;
    private static final int FOLLOW_NOTE_MAX = 2000;
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final PortalOfficeLeadMapper baseMapper;
    private final PortalOfficeProductMapper productMapper;
    private final IPortalPromoService promoService;
    private final PlatformClient platform;
    private final PortalCentralAuthService centralAuth;
    private final PortalNotifyService notifyService;

    @Override
    public PageResult<PortalOfficeLeadVo> queryPageList(PortalOfficeLeadBo bo, PageQuery pageQuery) {
        LambdaQueryWrapper<PortalOfficeLead> lqw = new LambdaQueryWrapper<PortalOfficeLead>()
            .eq(bo.getProductId() != null, PortalOfficeLead::getProductId, bo.getProductId())
            .like(StringUtils.isNotBlank(bo.getProductName()), PortalOfficeLead::getProductName, bo.getProductName())
            .eq(StringUtils.isNotBlank(bo.getLeadType()), PortalOfficeLead::getLeadType, bo.getLeadType())
            .like(StringUtils.isNotBlank(bo.getCompanyName()), PortalOfficeLead::getCompanyName, bo.getCompanyName())
            .like(StringUtils.isNotBlank(bo.getContactPhone()), PortalOfficeLead::getContactPhone, bo.getContactPhone())
            .eq(StringUtils.isNotBlank(bo.getRefCode()), PortalOfficeLead::getRefCode, bo.getRefCode())
            .eq(StringUtils.isNotBlank(bo.getStatus()), PortalOfficeLead::getStatus, bo.getStatus())
            .orderByDesc(PortalOfficeLead::getCreateTime);
        Page<PortalOfficeLeadVo> page = baseMapper.selectVoPage(pageQuery.build(), lqw);
        Map<String, String> names = promoService.channelNames(page.getRecords().stream().map(PortalOfficeLeadVo::getRefCode).toList());
        page.getRecords().forEach(vo -> vo.setRefName(names.get(vo.getRefCode())));
        return PageResult.build(page.getRecords(), page.getTotal());
    }

    @Override
    public PortalOfficeLeadVo queryById(Long leadId) {
        PortalOfficeLeadVo vo = baseMapper.selectVoById(leadId);
        if (vo != null && vo.getRefCode() != null) {
            vo.setRefName(promoService.channelNames(Set.of(vo.getRefCode())).get(vo.getRefCode()));
        }
        return vo;
    }

    @Override
    public Boolean follow(Long leadId, String status, String note) {
        if (!STATUSES.contains(status)) {
            throw new ServiceException("线索状态不正确");
        }
        PortalOfficeLead lead = baseMapper.selectById(leadId);
        if (lead == null) {
            throw new ServiceException("线索不存在");
        }
        PortalOfficeLead update = new PortalOfficeLead();
        update.setLeadId(leadId);
        update.setStatus(status);
        update.setFollowBy(LoginHelper.getUserId());
        update.setFollowTime(LocalDateTime.now());
        if (StringUtils.isNotBlank(note)) {
            LoginUser user = LoginHelper.getLoginUser();
            String who = user == null ? "" : StringUtils.blankToDefault(user.getNickname(), user.getUsername());
            String line = LocalDateTime.now().format(TIME) + " " + who + "：" + note.trim();
            String all = StringUtils.isBlank(lead.getFollowNote()) ? line : lead.getFollowNote() + "\n" + line;
            // 超长时保留最近的记录
            update.setFollowNote(all.length() > FOLLOW_NOTE_MAX ? all.substring(all.length() - FOLLOW_NOTE_MAX) : all);
        }
        boolean done = baseMapper.updateById(update) > 0;
        if (done && !status.equals(lead.getStatus())) {
            // 状态变了才告诉申请人（只发站内消息；跟进记录是运营内部信息，不写进消息）
            Long owner = lead.getPlatformUserId() != null ? lead.getPlatformUserId()
                : (lead.getExtSource() == null ? lead.getCreateBy() : null);
            notifyService.officeProgress(lead, owner, status);
        }
        return done;
    }

    @Override
    public Boolean deleteByIds(Collection<Long> ids) {
        return baseMapper.deleteByIds(ids) > 0;
    }

    @Override
    public Boolean submit(PortalOfficeLeadBo bo) {
        if (platform.isRemote()) {
            // 园区版、校园版：线索统一进公共 AI 平台的线索池，由平台运营跟进
            Map<String, Object> query = new HashMap<>();
            query.put("extUserId", LoginHelper.getUserId());
            query.put("sourceHost", currentHost());
            query.put("platformUserId", centralAuth.platformUserIdOf(LoginHelper.getUserId()));
            platform.post("/portal/internal/office/lead", query, leadBody(bo), null);
            return true;
        }
        return save(bo, null, LoginHelper.getUserId(), currentHost(), LoginHelper.getUserId());
    }

    @Override
    public Boolean submitExternal(String source, Long extUserId, String sourceHost, Long platformUserId, PortalOfficeLeadBo bo) {
        return save(bo, source, extUserId, StringUtils.substring(sourceHost, 0, 100), platformUserId);
    }

    /**
     * 写入线索。source 为空时 userId 是本平台的用户，否则是来源版本（park / edu）里的用户；
     * platformUserId 是提交人的平台用户（门户的用户统一认证关联了才有，「我的申请」按它查）
     */
    private boolean save(PortalOfficeLeadBo bo, String source, Long userId, String sourceHost, Long platformUserId) {
        PortalOfficeProduct product = productMapper.selectById(bo.getProductId());
        if (product == null || !ON_SHELF.equals(product.getStatus())) {
            throw new ServiceException("该产品不存在或已下架");
        }
        if ("1".equals(bo.getLeadType()) && !"Y".equals(product.getTrialEnabled())) {
            throw new ServiceException("该产品暂不支持申请试用，可以提交采购咨询");
        }
        boolean repeated = baseMapper.exists(ownerQuery(source, userId)
            .eq(PortalOfficeLead::getProductId, bo.getProductId())
            .eq(PortalOfficeLead::getLeadType, bo.getLeadType())
            .ge(PortalOfficeLead::getCreateTime, LocalDateTime.now().minusMinutes(REPEAT_MINUTES)));
        if (repeated) {
            throw new ServiceException("你刚刚已经提交过，我们会尽快联系你，请勿重复提交");
        }
        PortalOfficeLead lead = MapstructUtils.convert(bo, PortalOfficeLead.class);
        lead.setLeadId(null);
        lead.setProductName(product.getName());
        lead.setRefCode(promoService.validRefCode(bo.getRefCode()));
        lead.setSourceHost(sourceHost);
        lead.setExtSource(source);
        lead.setExtUserId(source == null ? null : userId);
        lead.setPlatformUserId(platformUserId);
        lead.setStatus(NEW);
        lead.setFollowNote(null);
        lead.setFollowBy(null);
        lead.setFollowTime(null);
        return baseMapper.insert(lead) > 0;
    }

    /**
     * 转给平台的字段：只带用户填写的内容，审计字段由平台自己填
     */
    private static Map<String, Object> leadBody(PortalOfficeLeadBo bo) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("productId", bo.getProductId());
        body.put("leadType", bo.getLeadType());
        body.put("companyName", bo.getCompanyName());
        body.put("contactName", bo.getContactName());
        body.put("contactPhone", bo.getContactPhone());
        body.put("seats", bo.getSeats());
        body.put("message", bo.getMessage());
        body.put("refCode", bo.getRefCode());
        return body;
    }

    /**
     * 某个用户的线索：本平台的用户按提交人查，其他版本的用户按来源版本和该版本里的用户ID查
     */
    private static LambdaQueryWrapper<PortalOfficeLead> ownerQuery(String source, Long userId) {
        LambdaQueryWrapper<PortalOfficeLead> lqw = new LambdaQueryWrapper<>();
        return source == null
            ? lqw.eq(PortalOfficeLead::getCreateBy, userId).isNull(PortalOfficeLead::getExtSource)
            : lqw.eq(PortalOfficeLead::getExtSource, source).eq(PortalOfficeLead::getExtUserId, userId);
    }

    /**
     * 提交时访问的域名（门户 / 平台的 nginx 会原样转发 Host），用来区分线索来自哪个站点
     */
    private static String currentHost() {
        HttpServletRequest request = ServletUtils.getRequest();
        if (request == null || StringUtils.isBlank(request.getServerName())) {
            return null;
        }
        return StringUtils.substring(request.getServerName(), 0, 100);
    }

    @Override
    public PageResult<PortalOfficeLeadVo> queryMyPage(Long userId, PageQuery pageQuery) {
        if (platform.isRemote()) {
            Map<String, Object> query = new HashMap<>();
            query.put("extUserId", userId);
            query.put("pageNum", pageQuery.getPageNum());
            query.put("pageSize", pageQuery.getPageSize());
            return platform.get("/portal/internal/office/lead/list", query, new TypeReference<PageResult<PortalOfficeLeadVo>>() {
            });
        }
        return userPage(ownerQuery(null, userId), pageQuery);
    }

    @Override
    public PageResult<PortalOfficeLeadVo> queryExternalPage(String source, Long extUserId, PageQuery pageQuery) {
        return userPage(ownerQuery(source, extUserId), pageQuery);
    }

    private PageResult<PortalOfficeLeadVo> userPage(LambdaQueryWrapper<PortalOfficeLead> lqw, PageQuery pageQuery) {
        Page<PortalOfficeLeadVo> page = baseMapper.selectVoPage(pageQuery.build(), lqw.orderByDesc(PortalOfficeLead::getCreateTime));
        // 跟进记录是内部信息，不返回给用户
        page.getRecords().forEach(vo -> {
            vo.setFollowNote(null);
            vo.setRefCode(null);
        });
        return PageResult.build(page.getRecords(), page.getTotal());
    }

}
