package org.dromara.portal.service.impl;

import org.dromara.common.core.utils.StringUtils;
import org.dromara.common.redis.utils.RedisUtils;
import org.springframework.stereotype.Service;

import java.security.SecureRandom;
import java.time.Duration;
import java.util.HexFormat;

/**
 * 单点登录的一次性票据：2 分钟内有效，取出即作废（并发换取也只有一次成功）。
 * <p>
 * 票据可以指定去向：给 AIGC 创作台的不带去向（沿用原来的格式，值只是用户 ID）；
 * 公共 AI 平台签给园区版、校园版门户的带去向（park / edu），只能由对应的门户换取，换错了就作废。
 */
@Service
public class PortalSsoTicketService {

    private static final String PREFIX = "portal:sso:ticket:";
    private static final Duration TTL = Duration.ofMinutes(2);
    private static final SecureRandom RANDOM = new SecureRandom();

    /**
     * 换票结果
     *
     * @param userId 签发票据的用户
     * @param target 票据去向，空为 AIGC 创作台
     */
    public record Ticket(Long userId, String target) {
    }

    public String issue(Long userId, String target) {
        byte[] bytes = new byte[24];
        RANDOM.nextBytes(bytes);
        String ticket = HexFormat.of().formatHex(bytes);
        String value = StringUtils.isBlank(target) ? String.valueOf(userId) : userId + "@" + target;
        RedisUtils.setCacheObject(PREFIX + ticket, value, TTL);
        return ticket;
    }

    /**
     * 取出票据（取出即删除）；格式不对或已过期返回 null
     */
    public Ticket consume(String ticket) {
        String raw = StringUtils.trimToEmpty(ticket);
        if (!raw.matches("^[0-9a-f]{48}$")) {
            return null;
        }
        Object cached = RedisUtils.getClient().getBucket(PREFIX + raw).getAndDelete();
        if (cached == null) {
            return null;
        }
        String[] parts = cached.toString().split("@", 2);
        if (!parts[0].matches("^[0-9]{1,20}$")) {
            return null;
        }
        return new Ticket(Long.valueOf(parts[0]), parts.length > 1 ? parts[1] : null);
    }

}
