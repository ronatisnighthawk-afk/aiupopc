package org.dromara.portal.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.MapstructUtils;
import org.dromara.common.satoken.utils.LoginHelper;
import org.dromara.portal.domain.PortalMember;
import org.dromara.portal.domain.PortalWork;
import org.dromara.portal.domain.bo.PortalMemberBo;
import org.dromara.portal.domain.vo.PortalMemberVo;
import org.dromara.portal.domain.vo.PortalOpcApplyVo;
import org.dromara.portal.mapper.PortalMemberMapper;
import org.dromara.portal.mapper.PortalWorkMapper;
import org.dromara.portal.service.IPortalMemberService;
import org.dromara.portal.service.IPortalOpcApplyService;
import org.dromara.portal.utils.PortalTextUtils;
import org.springframework.stereotype.Service;

import java.util.Collection;
import java.util.HashMap;
import java.util.Map;

/**
 * 成员主页 服务层实现
 * <p>
 * 公开主页只展示成员自己填的内容；登录账号不出现在任何公开接口里，入驻主体名称要本人同意公开。
 */
@RequiredArgsConstructor
@Service
public class PortalMemberServiceImpl implements IPortalMemberService {

    public static final String DEFAULT_NAME = "社区成员";

    private static final String NORMAL = "0";
    private static final String HIDDEN = "1";
    private static final String WORK_PASSED = "1";

    private final PortalMemberMapper baseMapper;
    private final PortalWorkMapper workMapper;
    private final IPortalOpcApplyService opcApplyService;

    @Override
    public PortalMemberVo queryPublic(Long userId) {
        PortalMember member = baseMapper.selectById(userId);
        if (member != null && HIDDEN.equals(member.getStatus())) {
            return null;
        }
        PortalOpcApplyVo settle = opcApplyService.querySettled(userId);
        long workCount = countPublishedWorks(userId);
        // 没建主页、没入驻、也没有公开作品：当作不存在，避免被人拿编号挨个试
        if (member == null && settle == null && workCount == 0) {
            return null;
        }
        PortalMemberVo vo = toVo(member, userId);
        vo.setVerified(settle != null);
        vo.setSchool(settle != null && "Y".equals(vo.getShowSchool()) ? settleName(settle) : null);
        vo.setWorkCount(workCount);
        vo.setStatus(null);
        return vo;
    }

    @Override
    public PortalMemberVo queryMine(Long userId) {
        PortalMemberVo vo = toVo(baseMapper.selectById(userId), userId);
        PortalOpcApplyVo settle = opcApplyService.querySettled(userId);
        vo.setVerified(settle != null);
        // 自己看得到入驻主体名称，公开页上是否显示由 showSchool 决定
        vo.setSchool(settle == null ? null : settleName(settle));
        vo.setWorkCount(countPublishedWorks(userId));
        return vo;
    }

    /**
     * 入驻主体名称：已登记的用企业名称，拟注册的用项目名称
     */
    private static String settleName(PortalOpcApplyVo settle) {
        String company = PortalTextUtils.trimToNull(settle.getCompanyName());
        return company != null ? company : settle.getProjectName();
    }

    @Override
    public Boolean saveMine(PortalMemberBo bo) {
        Long userId = LoginHelper.getUserId();
        String homepage = PortalTextUtils.trimToNull(bo.getHomepageUrl());
        if (homepage != null && !PortalTextUtils.isHttpUrl(homepage)) {
            throw new ServiceException("个人链接要以 http:// 或 https:// 开头");
        }
        PortalMember member = new PortalMember();
        member.setUserId(userId);
        member.setDisplayName(bo.getDisplayName().strip());
        member.setBio(PortalTextUtils.trimToNull(bo.getBio()));
        member.setSkills(PortalTextUtils.trimToNull(bo.getSkills()));
        member.setTrack(PortalTextUtils.trimToNull(bo.getTrack()));
        member.setHomepageUrl(homepage);
        member.setShowSchool("Y".equals(bo.getShowSchool()) ? "Y" : "N");

        PortalMember existing = baseMapper.selectById(userId);
        if (existing == null) {
            member.setStatus(NORMAL);
            return baseMapper.insert(member) > 0;
        }
        if (HIDDEN.equals(existing.getStatus())) {
            throw new ServiceException("你的主页已被社区隐藏，如有疑问请联系社区运营");
        }
        // 逐个字段显式赋值：用户清空的内容要真的清掉（updateById 会跳过 null）
        // 传一个空实体进去，只为触发更新人、更新时间的自动填充
        return baseMapper.update(new PortalMember(), new LambdaUpdateWrapper<PortalMember>()
            .set(PortalMember::getDisplayName, member.getDisplayName())
            .set(PortalMember::getBio, member.getBio())
            .set(PortalMember::getSkills, member.getSkills())
            .set(PortalMember::getTrack, member.getTrack())
            .set(PortalMember::getHomepageUrl, member.getHomepageUrl())
            .set(PortalMember::getShowSchool, member.getShowSchool())
            .eq(PortalMember::getUserId, userId)) > 0;
    }

    @Override
    public Map<Long, String> queryDisplayNames(Collection<Long> userIds) {
        Map<Long, String> names = new HashMap<>();
        if (userIds == null || userIds.isEmpty()) {
            return names;
        }
        baseMapper.selectList(new LambdaQueryWrapper<PortalMember>()
                .select(PortalMember::getUserId, PortalMember::getDisplayName, PortalMember::getStatus)
                .in(PortalMember::getUserId, userIds))
            .forEach(m -> names.put(m.getUserId(), NORMAL.equals(m.getStatus()) ? m.getDisplayName() : DEFAULT_NAME));
        userIds.forEach(id -> names.putIfAbsent(id, DEFAULT_NAME));
        return names;
    }

    private long countPublishedWorks(Long userId) {
        return workMapper.selectCount(new LambdaQueryWrapper<PortalWork>()
            .eq(PortalWork::getCreateBy, userId)
            .eq(PortalWork::getAuditStatus, WORK_PASSED));
    }

    private static PortalMemberVo toVo(PortalMember member, Long userId) {
        if (member != null) {
            return MapstructUtils.convert(member, PortalMemberVo.class);
        }
        PortalMemberVo vo = new PortalMemberVo();
        vo.setUserId(userId);
        vo.setDisplayName(DEFAULT_NAME);
        vo.setShowSchool("N");
        vo.setStatus(NORMAL);
        return vo;
    }

}
