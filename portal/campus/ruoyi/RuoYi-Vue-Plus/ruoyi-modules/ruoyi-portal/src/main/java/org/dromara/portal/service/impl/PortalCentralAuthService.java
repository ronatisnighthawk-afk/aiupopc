package org.dromara.portal.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.portal.domain.PortalAccountLink;
import org.dromara.portal.mapper.PortalAccountLinkMapper;
import org.dromara.portal.platform.PlatformClient;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import tools.jackson.core.type.TypeReference;

import java.time.LocalDateTime;
import java.util.Map;

/**
 * 统一认证：公共 AI 平台（portal.auth.central-url）是账号中心。
 * <p>
 * 门户版本配了平台地址（且能调平台内部接口）时开启：登录注册跳到平台，平台签发一次性票据回来，
 * 本门户用 portal_account_link 把本地账号对应到平台用户，模型 API 余额用平台账号的（每人一份，在哪个站点都一样）。
 * 平台自己、或某个门户关掉统一认证做私有化部署时（不配地址），一切照旧走本地账号。
 */
@RequiredArgsConstructor
@Service
public class PortalCentralAuthService {

    private static final TypeReference<Map<String, Object>> MAP_TYPE = new TypeReference<>() {
    };

    private final PlatformClient platform;
    private final PortalAccountLinkMapper linkMapper;

    @Value("${portal.auth.central-url:}")
    private String centralUrl;

    /**
     * 本门户是否走统一认证
     */
    public boolean enabled() {
        return platform.isRemote() && StringUtils.isNotBlank(centralUrl);
    }

    /**
     * 本站是不是账号中心（公共 AI 平台自己：不调别人的内部接口）
     */
    public boolean isCenter() {
        return !platform.isRemote();
    }

    /**
     * 本门户在平台上的名称（park / edu），也是平台签票据时的去向
     */
    public String client() {
        return platform.client();
    }

    /**
     * 统一用户 ID：平台自己就是本地用户 ID；门户返回关联的平台用户 ID，没有关联（或没开统一认证）返回 null
     */
    public Long unifiedUserIdOf(Long localUserId) {
        if (!platform.isRemote()) {
            return localUserId;
        }
        return platformUserIdOf(localUserId);
    }

    /**
     * 本地账号关联的平台用户 ID
     */
    public Long platformUserIdOf(Long localUserId) {
        if (!enabled() || localUserId == null) {
            return null;
        }
        PortalAccountLink link = linkMapper.selectById(localUserId);
        return link == null ? null : link.getPlatformUserId();
    }

    /**
     * 平台用户在本门户的本地账号 ID，没有返回 null
     */
    public Long localUserIdOf(Long platformUserId) {
        PortalAccountLink link = linkMapper.selectOne(new LambdaQueryWrapper<PortalAccountLink>()
            .eq(PortalAccountLink::getPlatformUserId, platformUserId));
        return link == null ? null : link.getUserId();
    }

    /**
     * 按手机号找本门户已有的账号（统一认证上线前注册的）
     */
    public Long localUserIdByPhone(String phone) {
        return StringUtils.isBlank(phone) ? null : linkMapper.selectUserIdByPhone(phone);
    }

    /**
     * 记下本地账号与平台用户的对应关系；已关联的只刷新最近登录时间
     */
    public void link(Long localUserId, Long platformUserId, String phone) {
        LocalDateTime now = LocalDateTime.now();
        PortalAccountLink link = linkMapper.selectById(localUserId);
        if (link == null) {
            link = new PortalAccountLink();
            link.setUserId(localUserId);
            link.setPlatformUserId(platformUserId);
            link.setPhone(phone);
            link.setCreateTime(now);
            link.setUpdateTime(now);
            linkMapper.insert(link);
        } else {
            link.setUpdateTime(now);
            linkMapper.updateById(link);
        }
    }

    /**
     * 用平台签给本门户的票据换平台用户：platformUserId、userName、nickName、phone
     */
    public Map<String, Object> exchange(String ticket) {
        return platform.post("/portal/internal/sso/exchange", null, Map.of("ticket", StringUtils.trimToEmpty(ticket)), MAP_TYPE);
    }

    /**
     * 平台用户的模型 API 账号（平台没开通的会当场开通）：newapiUserId、username、tokenKey
     */
    public Map<String, Object> account(Long platformUserId) {
        return platform.get("/portal/internal/account", Map.of("platformUserId", platformUserId), MAP_TYPE);
    }

}
