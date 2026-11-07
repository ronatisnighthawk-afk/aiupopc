package org.dromara.portal.newapi;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * new-api 成功单折人民币、按上海时区分日/月。不连库。
 */
@Tag("dev")
@DisplayName("new-api 在线充值入账")
class NewApiTopupCreditsTest {

    @Test
    @DisplayName("Stripe 按汇率折人民币，余额支付不算，其他渠道的 money 当人民币")
    void yuanDependsOnProvider() {
        BigDecimal rate = new BigDecimal("6.8");
        assertEquals(0, NewApiTopupCredits.yuanOf(null, "epay", "epay", rate).signum());
        assertEquals(0, NewApiTopupCredits.yuanOf(new BigDecimal("10"), "balance", "balance", rate).signum());
        assertEquals(0, NewApiTopupCredits.yuanOf(new BigDecimal("2"), "stripe", "stripe", rate).compareTo(new BigDecimal("13.60")));
        assertEquals(0, NewApiTopupCredits.yuanOf(new BigDecimal("2"), "card", "stripe", rate).compareTo(new BigDecimal("13.60")));
        assertEquals(0, NewApiTopupCredits.yuanOf(new BigDecimal("10"), "alipay", "epay", rate).compareTo(new BigDecimal("10")));
    }

    @Test
    @DisplayName("complete_time 按上海时区归到日或月")
    void periodUsesShanghai() {
        long epoch = LocalDateTime.of(2026, 11, 7, 0, 30).atZone(NewApiTopupCredits.ZONE).toEpochSecond();
        assertEquals("2026-11-07", NewApiTopupCredits.periodOf(epoch, false));
        assertEquals("2026-11", NewApiTopupCredits.periodOf(epoch, true));
        long previousEveningUtc = LocalDateTime.of(2026, 11, 6, 16, 30).atZone(java.time.ZoneOffset.UTC).toEpochSecond();
        assertEquals("2026-11-07", NewApiTopupCredits.periodOf(previousEveningUtc, false));
    }

}
