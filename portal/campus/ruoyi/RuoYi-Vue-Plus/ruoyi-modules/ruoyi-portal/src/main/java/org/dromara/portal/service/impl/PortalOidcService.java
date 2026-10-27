package org.dromara.portal.service.impl;

import org.dromara.common.core.utils.StringUtils;
import org.dromara.common.redis.utils.RedisUtils;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Duration;
import java.util.Arrays;
import java.util.HexFormat;
import java.util.List;

/**
 * 公共 AI 平台作为 OIDC 登录服务方：给 Token 超市（new-api）签发授权码和访问令牌。
 * <p>
 * 只有一个客户端（portal.oidc.client-id，默认 token-market），密钥 portal.oidc.client-secret，
 * 回调地址白名单 portal.oidc.redirect-uris（逗号分隔）。密钥为空时不开启。
 * 授权码 2 分钟内有效、取出即作废；访问令牌 10 分钟内有效，只用来查一次用户信息。都存 Redis（照 {@link PortalSsoTicketService}）。
 */
@Service
public class PortalOidcService {

    private static final String CODE_PREFIX = "portal:oidc:code:";
    private static final String TOKEN_PREFIX = "portal:oidc:token:";
    private static final Duration CODE_TTL = Duration.ofMinutes(2);
    private static final Duration TOKEN_TTL = Duration.ofMinutes(10);
    private static final SecureRandom RANDOM = new SecureRandom();
    private static final String SEP = "\t";

    private final String clientId;
    private final String clientSecret;
    private final List<String> redirectUris;

    public PortalOidcService(@Value("${portal.oidc.client-id:token-market}") String clientId,
                             @Value("${portal.oidc.client-secret:}") String clientSecret,
                             @Value("${portal.oidc.redirect-uris:https://api.aiupopc.cn/oauth/oidc}") String redirectUris) {
        this.clientId = StringUtils.trimToEmpty(clientId);
        this.clientSecret = StringUtils.trimToEmpty(clientSecret);
        this.redirectUris = Arrays.stream(StringUtils.trimToEmpty(redirectUris).split(","))
            .map(String::trim).filter(StringUtils::isNotBlank).toList();
    }

    /**
     * 授权码兑换的内容
     */
    public record Grant(Long userId, String clientId, String redirectUri, String scope) {
    }

    public boolean enabled() {
        return StringUtils.isNotBlank(clientSecret) && StringUtils.isNotBlank(clientId);
    }

    public boolean validClient(String id) {
        return enabled() && clientId.equals(id);
    }

    public boolean validRedirect(String uri) {
        return uri != null && redirectUris.contains(uri);
    }

    /**
     * 常量时间比对客户端密钥
     */
    public boolean validSecret(String id, String secret) {
        return validClient(id) && secret != null
            && MessageDigest.isEqual(clientSecret.getBytes(StandardCharsets.UTF_8), secret.getBytes(StandardCharsets.UTF_8));
    }

    public String issueCode(Long userId, String client, String redirectUri, String scope) {
        String code = random();
        RedisUtils.setCacheObject(CODE_PREFIX + code, String.join(SEP, String.valueOf(userId), client, redirectUri,
            StringUtils.trimToEmpty(scope)), CODE_TTL);
        return code;
    }

    /**
     * 取出授权码（取出即删除，并发兑换也只有一次成功）；格式不对或已过期返回 null
     */
    public Grant consumeCode(String code) {
        String raw = StringUtils.trimToEmpty(code);
        if (!raw.matches("^[0-9a-f]{64}$")) {
            return null;
        }
        Object cached = RedisUtils.getClient().getBucket(CODE_PREFIX + raw).getAndDelete();
        if (cached == null) {
            return null;
        }
        String[] parts = cached.toString().split(SEP, -1);
        if (parts.length != 4 || !parts[0].matches("^[0-9]{1,20}$")) {
            return null;
        }
        return new Grant(Long.valueOf(parts[0]), parts[1], parts[2], parts[3]);
    }

    public String issueToken(Long userId) {
        String token = random();
        RedisUtils.setCacheObject(TOKEN_PREFIX + token, String.valueOf(userId), TOKEN_TTL);
        return token;
    }

    public long tokenTtlSeconds() {
        return TOKEN_TTL.toSeconds();
    }

    /**
     * 访问令牌对应的平台用户；无效或过期返回 null
     */
    public Long userOf(String token) {
        String raw = StringUtils.trimToEmpty(token);
        if (!raw.matches("^[0-9a-f]{64}$")) {
            return null;
        }
        Object cached = RedisUtils.getCacheObject(TOKEN_PREFIX + raw);
        return cached != null && cached.toString().matches("^[0-9]{1,20}$") ? Long.valueOf(cached.toString()) : null;
    }

    private static String random() {
        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        return HexFormat.of().formatHex(bytes);
    }

}
