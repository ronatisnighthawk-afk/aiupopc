package org.dromara.portal.service.impl;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.portal.domain.PortalNewapiAccount;
import org.dromara.portal.mapper.PortalNewapiAccountMapper;
import org.dromara.portal.newapi.NewApiAdminClient;
import org.dromara.portal.newapi.SecretBox;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * 门户账号与 Token 平台账号打通。
 * <p>
 * 门户用户第一次用到 AI 能力（AIGC 创作、Token 超市）时，自动在 Token 平台开一个账号并建好令牌；
 * 之后该用户的调用都扣他自己的余额，模型券也发到这个账号上。
 */
@Slf4j
@RequiredArgsConstructor
@Service
public class PortalNewapiAccountService {

    /**
     * new-api 额度单位：500000 = 1 美元
     */
    public static final BigDecimal QUOTA_PER_USD = BigDecimal.valueOf(500000);

    private static final ZoneId ZONE = ZoneId.of("Asia/Shanghai");
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final PortalNewapiAccountMapper mapper;
    private final NewApiAdminClient newApi;
    private final PortalCentralAuthService centralAuth;

    @Value("${portal.newapi.account-secret:}")
    private String accountSecret;

    /**
     * 新开账号赠送的体验额度（额度单位），默认不送
     */
    @Value("${portal.newapi.trial-quota:0}")
    private long trialQuota;

    @Value("${portal.newapi.usd-to-cny:7.3}")
    private BigDecimal usdToCny;

    /**
     * 开户用户名前缀。多个门户共用一个 Token 平台时靠它区分（园区/政府版 aiup，校园版 edu），各门户的用户 ID 可能相同
     */
    @Value("${portal.newapi.username-prefix:aiup}")
    private String usernamePrefix;

    /**
     * 自动创建的令牌名称
     */
    @Value("${portal.newapi.token-name:AIupOPC}")
    private String tokenName;

    /**
     * 已开通的账号信息（令牌已解密）
     */
    public record Account(Long userId, Long newapiUserId, String username, String tokenKey) {
    }

    /**
     * 拿到门户用户的 Token 平台账号，没有就当场开通。
     * 统一认证下，关联了平台账号的用户用平台那份（每人一份余额，在哪个站点充值、消费都一样）
     */
    public Account ensure(Long userId) {
        Long platformUserId = centralAuth.platformUserIdOf(userId);
        if (platformUserId != null) {
            Map<String, Object> remote = centralAuth.account(platformUserId);
            return new Account(userId, Long.valueOf(Objects.toString(remote.get("newapiUserId"))),
                Objects.toString(remote.get("username"), ""), Objects.toString(remote.get("tokenKey"), ""));
        }
        return ensureLocal(userId);
    }

    /**
     * 本站开通的 Token 平台账号（平台自己、没开统一认证的门户、以及没关联平台的老账号）
     */
    private synchronized Account ensureLocal(Long userId) {
        PortalNewapiAccount row = mapper.selectById(userId);
        if (row != null && StringUtils.isNotBlank(row.getTokenKeyEnc())) {
            return new Account(userId, row.getNewapiUserId(), row.getNewapiUsername(), box().decrypt(row.getTokenKeyEnc()));
        }
        if (!newApi.isConfigured()) {
            throw new ServiceException("AI 能力暂未开通，请联系平台运营");
        }
        String username = usernamePrefix + Long.toString(userId, 36);
        String password = SecretBox.randomPassword(20);
        Map<String, Object> brief = mapper.selectUserBrief(userId);
        String displayName = StringUtils.substring(brief == null ? username : Objects.toString(brief.get("nickName"), username), 0, 20);

        Long newapiUserId = newApi.findUserId(username);
        if (newapiUserId != null) {
            // 上次开户中途失败留下的账号：重设密码后继续。new-api rc.41 起管理员重设密码要网页二次验证，
            // 重设不了就换一个用户名重新开户（留下的那个账号没有记录，也没有余额）
            try {
                newApi.resetPassword(newapiUserId, password);
            } catch (ServiceException e) {
                if (StringUtils.startsWith(e.getMessage(), "Token 平台暂时无法访问")) {
                    throw e;
                }
                log.warn("Token 平台账号 {} 已存在且重设不了密码（{}），换用户名开户", username, e.getMessage());
                username = freeUsername(username);
                newapiUserId = null;
            }
        }
        if (newapiUserId == null) {
            newApi.createUser(username, password, displayName);
            newapiUserId = newApi.findUserId(username);
            if (newapiUserId == null) {
                throw new ServiceException("Token 平台开户失败，请稍后再试");
            }
        }
        String accessToken = newApi.login(username, password);
        String tokenKey = newApi.createTokenKey(newapiUserId, accessToken, tokenName);

        long trial = 0;
        if (row == null && trialQuota > 0) {
            newApi.addQuota(newapiUserId, trialQuota);
            trial = trialQuota;
        }

        SecretBox box = box();
        LocalDateTime now = LocalDateTime.now(ZONE);
        PortalNewapiAccount account = row != null ? row : new PortalNewapiAccount();
        account.setUserId(userId);
        account.setNewapiUserId(newapiUserId);
        account.setNewapiUsername(username);
        account.setPasswordEnc(box.encrypt(password));
        account.setTokenKeyEnc(box.encrypt(tokenKey));
        if (row == null) {
            account.setTrialQuota(trial);
            account.setCreateTime(now);
            account.setUpdateTime(now);
            mapper.insert(account);
        } else {
            account.setUpdateTime(now);
            mapper.updateById(account);
        }
        log.info("门户用户 {} 已开通 Token 平台账号 {}（体验额度 {}）", userId, username, trial);
        return new Account(userId, newapiUserId, username, tokenKey);
    }

    /**
     * 原用户名被占用时依次试 base2 … base9
     */
    private String freeUsername(String base) {
        for (int i = 2; i <= 9; i++) {
            String candidate = base + i;
            if (newApi.findUserId(candidate) == null) {
                return candidate;
            }
        }
        throw new ServiceException("Token 平台开户失败，请联系平台运营");
    }

    /**
     * 余额与用量（元）
     */
    public Map<String, Object> balance(Account account) {
        Map<String, Object> user = newApi.getUser(account.newapiUserId());
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("balance", toYuan(user.get("quota")));
        out.put("used", toYuan(user.get("used_quota")));
        out.put("requestCount", user.get("request_count"));
        return out;
    }

    /**
     * 最近的消耗记录
     */
    public List<Map<String, Object>> consumeLogs(Account account, int page, int size) {
        List<Map<String, Object>> rows = new ArrayList<>();
        for (Map<String, Object> entry : newApi.consumeLogs(account.username(), page, size)) {
            Map<String, Object> row = new LinkedHashMap<>();
            Object created = entry.get("created_at");
            row.put("time", created instanceof Number n
                ? Instant.ofEpochSecond(n.longValue()).atZone(ZONE).format(TIME) : Objects.toString(created, ""));
            row.put("model", entry.get("model_name"));
            row.put("amount", toYuan(entry.get("quota")));
            row.put("tokens", toLong(entry.get("prompt_tokens")) + toLong(entry.get("completion_tokens")));
            row.put("content", entry.get("content"));
            rows.add(row);
        }
        return rows;
    }

    /**
     * 额度单位换算成元（按配置的汇率），保留 4 位小数
     */
    /**
     * 人民币金额换成 Token 平台额度（与 toYuan 互逆，向下取整），兑换码充值用
     */
    public long fromYuan(BigDecimal yuan) {
        boolean cny = usdToCny != null && usdToCny.compareTo(BigDecimal.ZERO) > 0;
        BigDecimal usd = cny ? yuan.divide(usdToCny, 10, RoundingMode.DOWN) : yuan;
        return usd.multiply(QUOTA_PER_USD).setScale(0, RoundingMode.DOWN).longValueExact();
    }

    public BigDecimal toYuan(Object quota) {
        BigDecimal usd = BigDecimal.valueOf(toLong(quota)).divide(QUOTA_PER_USD, 8, RoundingMode.HALF_UP);
        boolean cny = usdToCny != null && usdToCny.compareTo(BigDecimal.ZERO) > 0;
        return (cny ? usd.multiply(usdToCny) : usd).setScale(4, RoundingMode.HALF_UP).stripTrailingZeros();
    }

    public static String mask(String key) {
        if (StringUtils.isBlank(key) || key.length() < 12) {
            return "";
        }
        return key.substring(0, 6) + "****" + key.substring(key.length() - 4);
    }

    private SecretBox box() {
        return new SecretBox(accountSecret);
    }

    private static long toLong(Object value) {
        if (value instanceof Number number) {
            return number.longValue();
        }
        try {
            return value == null ? 0 : Long.parseLong(value.toString());
        } catch (NumberFormatException e) {
            return 0;
        }
    }

}
