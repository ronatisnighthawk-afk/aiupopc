package org.dromara.portal.controller;

import cn.dev33.satoken.annotation.SaIgnore;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dromara.common.core.domain.R;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.common.redis.annotation.RateLimiter;
import org.dromara.common.redis.enums.LimitType;
import org.dromara.common.satoken.utils.LoginHelper;
import org.dromara.common.web.core.BaseController;
import org.dromara.portal.domain.PortalNewapiAccount;
import org.dromara.portal.mapper.PortalNewapiAccountMapper;
import org.dromara.portal.newapi.NewApiDbClient;
import org.dromara.portal.platform.PlatformClient;
import org.dromara.portal.service.impl.PortalNewapiAccountService;
import org.dromara.portal.service.impl.PortalOidcService;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/**
 * Token 超市（new-api）的「用 AIupOPC 账号登录」：公共 AI 平台作为 OIDC 登录服务方。
 * <p>
 * 流程：new-api 前端拿到 state 后把浏览器带到平台前台 /oauth/authorize；平台用户登录后，前台调 {@code POST /portal/user/oidc/authorize}，
 * 平台确认 aip 账号存在并写好绑定，签发授权码，浏览器跳回 new-api 的 /oauth/oidc；new-api 后端在服务器内网调
 * {@code POST /portal/oidc/token} 换访问令牌，再调 {@code GET /portal/oidc/userinfo} 拿到 sub（平台用户ID），按 users.oidc_id 登录。
 * token、userinfo 两个接口只在服务器内网用（new-api 直连 platform-server:8080，前台 nginx 不转发）。
 * 只在公共 AI 平台开启（园区版、校园版不配 portal.oidc.client-secret）。
 */
@Slf4j
@Validated
@RequiredArgsConstructor
@RestController
public class PortalOidcController extends BaseController {

    /**
     * sub 之外 new-api 还要一个非空的 email：用平台用户ID合成，稳定、唯一，不是真实邮箱
     */
    private static final String EMAIL_DOMAIN = "@id.aiupopc.cn";

    private final PortalOidcService oidc;
    private final PortalNewapiAccountService accountService;
    private final PortalNewapiAccountMapper accountMapper;
    private final NewApiDbClient newApiDb;
    private final PlatformClient platform;

    /**
     * 登录用户同意授权：保证 aip 账号存在并已绑定，签发授权码，返回跳回 Token 超市的地址
     */
    @RateLimiter(time = 60, count = 30, limitType = LimitType.IP, message = "操作太频繁，请稍后再试")
    @PostMapping("/portal/user/oidc/authorize")
    public R<Map<String, Object>> authorize(@Validated @RequestBody AuthorizeBody body) {
        if (platform.isRemote() || !oidc.enabled()) {
            return R.fail("Token 超市一键登录未开启");
        }
        if (!oidc.validClient(body.clientId())) {
            return R.fail("未知的应用");
        }
        if (!oidc.validRedirect(body.redirectUri())) {
            return R.fail("回调地址不在允许范围内");
        }
        Long userId = LoginHelper.getUserId();
        PortalNewapiAccountService.Account account = accountService.ensure(userId);
        newApiDb.bindOidc(account.newapiUserId(), String.valueOf(userId));
        String code = oidc.issueCode(userId, body.clientId(), body.redirectUri(), body.scope());
        String redirect = body.redirectUri() + (body.redirectUri().contains("?") ? "&" : "?")
            + "code=" + encode(code) + "&state=" + encode(body.state());
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("redirect", redirect);
        return R.ok(data);
    }

    /**
     * 授权码换访问令牌（OAuth 2.0 token endpoint，表单提交；客户端凭据放表单或 HTTP Basic 都可以）
     */
    @SaIgnore
    @RateLimiter(time = 60, count = 120, limitType = LimitType.IP, message = "请求太频繁，请稍后再试")
    @PostMapping(value = "/portal/oidc/token", consumes = MediaType.APPLICATION_FORM_URLENCODED_VALUE)
    public ResponseEntity<Map<String, Object>> token(@RequestParam(value = "grant_type", required = false) String grantType,
                                                     @RequestParam(value = "code", required = false) String code,
                                                     @RequestParam(value = "redirect_uri", required = false) String redirectUri,
                                                     @RequestParam(value = "client_id", required = false) String clientId,
                                                     @RequestParam(value = "client_secret", required = false) String clientSecret,
                                                     @RequestHeader(value = "Authorization", required = false) String authorization) {
        String[] basic = basicCredentials(authorization);
        if (basic != null) {
            clientId = basic[0];
            clientSecret = basic[1];
        }
        if (!oidc.validSecret(clientId, clientSecret)) {
            log.warn("OIDC 换令牌：客户端认证失败 client_id={}", clientId);
            return error(HttpStatus.UNAUTHORIZED, "invalid_client");
        }
        if (!"authorization_code".equals(grantType)) {
            return error(HttpStatus.BAD_REQUEST, "unsupported_grant_type");
        }
        PortalOidcService.Grant grant = oidc.consumeCode(code);
        if (grant == null || !grant.clientId().equals(clientId)
            || (redirectUri != null && !grant.redirectUri().equals(redirectUri))) {
            return error(HttpStatus.BAD_REQUEST, "invalid_grant");
        }
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("access_token", oidc.issueToken(grant.userId()));
        body.put("token_type", "Bearer");
        body.put("expires_in", oidc.tokenTtlSeconds());
        body.put("scope", StringUtils.blankToDefault(grant.scope(), "openid profile email"));
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(body);
    }

    /**
     * 访问令牌查用户信息（OIDC userinfo endpoint）
     */
    @SaIgnore
    @GetMapping("/portal/oidc/userinfo")
    public ResponseEntity<Map<String, Object>> userinfo(@RequestHeader(value = "Authorization", required = false) String authorization) {
        String token = authorization != null && authorization.regionMatches(true, 0, "Bearer ", 0, 7)
            ? authorization.substring(7).trim() : null;
        Long userId = oidc.userOf(token);
        Map<String, Object> brief = userId == null ? null : accountMapper.selectUserBrief(userId);
        if (brief == null) {
            return error(HttpStatus.UNAUTHORIZED, "invalid_token");
        }
        PortalNewapiAccount account = accountMapper.selectById(userId);
        String userName = Objects.toString(brief.get("userName"), "");
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("sub", String.valueOf(userId));
        body.put("email", "u" + userId + EMAIL_DOMAIN);
        body.put("name", StringUtils.blankToDefault(Objects.toString(brief.get("nickName"), ""), userName));
        body.put("preferred_username", account != null && StringUtils.isNotBlank(account.getNewapiUsername())
            ? account.getNewapiUsername() : userName);
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(body);
    }

    private static ResponseEntity<Map<String, Object>> error(HttpStatus status, String code) {
        return ResponseEntity.status(status).cacheControl(CacheControl.noStore()).body(Map.of("error", code));
    }

    private static String[] basicCredentials(String authorization) {
        if (authorization == null || !authorization.regionMatches(true, 0, "Basic ", 0, 6)) {
            return null;
        }
        try {
            String decoded = new String(Base64.getDecoder().decode(authorization.substring(6).trim()), StandardCharsets.UTF_8);
            int i = decoded.indexOf(':');
            return i < 0 ? null : new String[]{decoded.substring(0, i), decoded.substring(i + 1)};
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    private static String encode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }

    /**
     * 授权参数（来自 Token 超市带过来的查询串）
     */
    public record AuthorizeBody(@NotBlank(message = "缺少应用标识") @Size(max = 64) String clientId,
                                @NotBlank(message = "缺少回调地址") @Size(max = 300) String redirectUri,
                                @NotBlank(message = "缺少 state") @Size(max = 512) String state,
                                @Size(max = 200) String scope) {
    }

}
