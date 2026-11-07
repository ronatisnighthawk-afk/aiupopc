package org.dromara.portal.newapi;

import lombok.extern.slf4j.Slf4j;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.portal.mapper.PortalCustomerLedgerMapper;
import org.dromara.portal.service.impl.CustomerLedgerRows.TopupSlice;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * 只读 new-api 的在线充值成功单（rc.46 表 {@code top_ups}，status = success），折进客户账本的 credit_topup_yuan。
 * <p>
 * 平台已配置 {@code portal.newapi.db-url} 时用它做 SELECT（与一键登录写 oidc_id 同一条连接，这里不写库）。
 * 库没配、连不上、表或列对不上时记一条警告并返回空：账本仍导出，这一列填 0。
 * Stripe 的 money 是美元（见 new-api model/topup.go），按 {@code portal.newapi.usd-to-cny} 折人民币；
 * 其他渠道的 money 是实付金额，本站按人民币计。用余额支付的订单（payment_method / payment_provider = balance）不是新入账，不算。
 * 订单上的 new-api 用户经 portal_newapi_account 映射到平台用户，映射不上的跳过。
 */
@Slf4j
@Component
public class NewApiTopupCredits {

    static final ZoneId ZONE = ZoneId.of("Asia/Shanghai");
    private static final DateTimeFormatter MONTH = DateTimeFormatter.ofPattern("yyyy-MM");

    private static final int TIMEOUT_SECONDS = 5;
    private static final String SUCCESS = "success";
    private static final String BALANCE = "balance";
    private static final String STRIPE = "stripe";

    private final PortalCustomerLedgerMapper ledgerMapper;
    private final String url;
    private final String user;
    private final String password;
    private final BigDecimal usdToCny;

    public NewApiTopupCredits(PortalCustomerLedgerMapper ledgerMapper,
                              @Value("${portal.newapi.db-url:}") String url,
                              @Value("${portal.newapi.db-user:}") String user,
                              @Value("${portal.newapi.db-password:}") String password,
                              @Value("${portal.newapi.usd-to-cny:7.3}") BigDecimal usdToCny) {
        this.ledgerMapper = ledgerMapper;
        this.url = StringUtils.trimToEmpty(url);
        this.user = StringUtils.trimToEmpty(user);
        this.password = Objects.toString(password, "");
        this.usdToCny = usdToCny == null ? new BigDecimal("7.3") : usdToCny;
        if (enabled()) {
            try {
                Class.forName("org.postgresql.Driver");
            } catch (ClassNotFoundException e) {
                throw new IllegalStateException("配置了 portal.newapi.db-url，但缺少 Postgres 驱动", e);
            }
        }
    }

    public boolean enabled() {
        return StringUtils.isNotBlank(url);
    }

    /**
     * 时间窗内的在线充值成功金额。拿不到订单时返回空列表，调用方把 credit_topup_yuan 填 0
     */
    public List<TopupSlice> credits(LocalDateTime start, LocalDateTime endExclusive, boolean month, Long platformUserId) {
        if (!enabled() || start == null || endExclusive == null || !endExclusive.isAfter(start)) {
            return List.of();
        }
        Map<Long, Long> platformByNewapi = links(platformUserId);
        if (platformByNewapi.isEmpty()) {
            return List.of();
        }
        long fromSec = start.atZone(ZONE).toEpochSecond();
        long toSec = endExclusive.atZone(ZONE).toEpochSecond();
        Map<Key, BigDecimal> sums = new HashMap<>();
        DriverManager.setLoginTimeout(TIMEOUT_SECONDS);
        try (Connection conn = DriverManager.getConnection(url, user, password);
             PreparedStatement ps = conn.prepareStatement(
                 "select user_id, money, payment_method, payment_provider, complete_time from top_ups"
                     + " where status = ? and complete_time >= ? and complete_time < ?")) {
            ps.setQueryTimeout(TIMEOUT_SECONDS);
            ps.setString(1, SUCCESS);
            ps.setLong(2, fromSec);
            ps.setLong(3, toSec);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    long newapiUserId = rs.getLong(1);
                    Long platformId = platformByNewapi.get(newapiUserId);
                    if (platformId == null) {
                        continue;
                    }
                    BigDecimal yuan = yuanOf(rs.getBigDecimal(2), rs.getString(3), rs.getString(4), usdToCny);
                    if (yuan.signum() == 0) {
                        continue;
                    }
                    long completeTime = rs.getLong(5);
                    String period = periodOf(completeTime, month);
                    Key key = new Key(platformId, period);
                    sums.merge(key, yuan, BigDecimal::add);
                }
            }
        } catch (SQLException e) {
            // 表结构或网络不可用时不阻断兑换码和券流水的导出
            log.warn("读取 new-api 在线充值订单失败，credit_topup_yuan 按 0 导出：{}", e.getMessage());
            return List.of();
        }
        List<TopupSlice> slices = new ArrayList<>(sums.size());
        for (Map.Entry<Key, BigDecimal> entry : sums.entrySet()) {
            slices.add(new TopupSlice(entry.getKey().userId(), entry.getKey().period(), entry.getValue()));
        }
        return slices;
    }

    /**
     * Stripe 的 money 按汇率折人民币；余额支付不算入账；其余渠道的 money 视为人民币实付
     */
    static BigDecimal yuanOf(BigDecimal money, String paymentMethod, String paymentProvider, BigDecimal usdToCny) {
        if (money == null || money.signum() == 0) {
            return BigDecimal.ZERO;
        }
        if (BALANCE.equalsIgnoreCase(paymentMethod) || BALANCE.equalsIgnoreCase(paymentProvider)) {
            return BigDecimal.ZERO;
        }
        if (STRIPE.equalsIgnoreCase(paymentMethod) || STRIPE.equalsIgnoreCase(paymentProvider)) {
            BigDecimal rate = usdToCny == null ? BigDecimal.ONE : usdToCny;
            return money.multiply(rate);
        }
        return money;
    }

    /**
     * complete_time 是秒级 Unix 时间，按上海时区归到日（yyyy-MM-dd）或月（yyyy-MM）
     */
    static String periodOf(long completeTimeSeconds, boolean month) {
        LocalDate date = Instant.ofEpochSecond(completeTimeSeconds).atZone(ZONE).toLocalDate();
        return month ? MONTH.format(date) : date.toString();
    }

    private Map<Long, Long> links(Long platformUserId) {
        Map<Long, Long> platformByNewapi = new HashMap<>();
        for (Map<String, Object> row : ledgerMapper.selectNewapiLinks(platformUserId)) {
            Long platformId = id(row.get("userId"));
            Long newapiUserId = id(row.get("newapiUserId"));
            if (platformId != null && newapiUserId != null) {
                platformByNewapi.put(newapiUserId, platformId);
            }
        }
        return platformByNewapi;
    }

    private static Long id(Object value) {
        if (value instanceof Number number) {
            return number.longValue();
        }
        if (value == null || value.toString().isBlank()) {
            return null;
        }
        return Long.parseLong(value.toString().trim());
    }

    private record Key(long userId, String period) {
    }

}
