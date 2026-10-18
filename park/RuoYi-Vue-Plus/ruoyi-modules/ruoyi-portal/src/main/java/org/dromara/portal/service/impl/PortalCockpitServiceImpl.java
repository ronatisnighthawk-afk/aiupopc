package org.dromara.portal.service.impl;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dromara.portal.domain.vo.PortalCockpitVo;
import org.dromara.portal.domain.vo.PortalCockpitVo.DailyUsage;
import org.dromara.portal.domain.vo.PortalCockpitVo.NameValue;
import org.dromara.portal.domain.vo.PortalCockpitVo.TokenStats;
import org.dromara.portal.mapper.PortalCockpitMapper;
import org.dromara.portal.newapi.NewApiAdminClient;
import org.dromara.portal.service.IPortalCockpitService;
import org.dromara.portal.service.IPortalStatsService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * 运营监测驾驶舱 服务层实现
 * <p>
 * 社区业务数据直接汇总自门户各表；Token 用量来自 Token 平台的数据看板接口，未接入或调用失败时只返回提示，不影响其他指标。
 */
@Slf4j
@RequiredArgsConstructor
@Service
public class PortalCockpitServiceImpl implements IPortalCockpitService {

    private static final int TREND_WEEKS = 12;
    private static final int USAGE_DAYS = 30;
    private static final int USAGE_CHART_DAYS = 14;
    private static final int TOP_MODELS = 6;

    /**
     * new-api 内部额度单位：500000 = 1 美元
     */
    private static final BigDecimal QUOTA_PER_USD = BigDecimal.valueOf(500000);

    private static final ZoneId ZONE = ZoneId.of("Asia/Shanghai");
    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("MM-dd");

    private final IPortalStatsService statsService;
    private final PortalCockpitMapper cockpitMapper;
    private final NewApiAdminClient newApi;

    @Value("${portal.newapi.usd-to-cny:7.3}")
    private BigDecimal usdToCny;

    @Override
    public PortalCockpitVo cockpit() {
        PortalCockpitVo vo = new PortalCockpitVo();
        vo.setTotals(statsService.overview());
        vo.setIndustryDist(cockpitMapper.industryDist());
        vo.setEntityDist(cockpitMapper.entityDist());
        vo.setSettleTypeDist(cockpitMapper.settleTypeDist());
        vo.setSettleTrend(settleTrend());
        vo.setDemandTypeDist(cockpitMapper.demandTypeDist());
        vo.setDemandTrackDist(cockpitMapper.demandTrackDist());
        vo.setServiceTypeDist(cockpitMapper.serviceTypeDist());
        vo.setServiceStatusDist(cockpitMapper.serviceStatusDist());
        vo.setMatchStatusDist(cockpitMapper.matchStatusDist());
        vo.setEvents(cockpitMapper.latestEvents());
        vo.setToken(tokenStats());
        vo.setGeneratedAt(LocalDateTime.now(ZONE));
        return vo;
    }

    /**
     * 近 12 周的累计入驻数（每周一个点，空周沿用上周的累计值）
     */
    private List<NameValue> settleTrend() {
        LocalDate firstMonday = LocalDate.now(ZONE)
            .with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
            .minusWeeks(TREND_WEEKS - 1L);
        Map<LocalDate, Long> weekly = new LinkedHashMap<>();
        for (int i = 0; i < TREND_WEEKS; i++) {
            weekly.put(firstMonday.plusWeeks(i), 0L);
        }
        for (NameValue day : cockpitMapper.settleDaily(firstMonday)) {
            LocalDate monday = LocalDate.parse(day.getName()).with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
            weekly.computeIfPresent(monday, (k, v) -> v + day.getValue());
        }
        long total = cockpitMapper.settledBefore(firstMonday);
        List<NameValue> trend = new ArrayList<>();
        for (Map.Entry<LocalDate, Long> week : weekly.entrySet()) {
            total += week.getValue();
            trend.add(new NameValue(week.getKey().format(DAY), total));
        }
        return trend;
    }

    /**
     * Token 平台近 30 天用量：调用次数、Token 数、消耗金额、模型排行与每日走势
     */
    private TokenStats tokenStats() {
        TokenStats stats = new TokenStats();
        if (!newApi.isConfigured()) {
            stats.setMessage("尚未接入 Token 平台");
            return stats;
        }
        long end = Instant.now().getEpochSecond();
        long start = end - USAGE_DAYS * 86400L;
        List<Map<String, Object>> rows;
        try {
            rows = newApi.quotaData(start, end);
        } catch (Exception e) {
            log.warn("读取 Token 平台用量失败：{}", e.getMessage());
            stats.setMessage("Token 平台暂时无法访问");
            return stats;
        }
        stats.setConnected(true);

        long calls = 0;
        long tokens = 0;
        long quota = 0;
        Map<String, Long> byModel = new HashMap<>();
        Map<LocalDate, long[]> byDay = new LinkedHashMap<>();
        LocalDate today = LocalDate.now(ZONE);
        for (int i = USAGE_CHART_DAYS - 1; i >= 0; i--) {
            byDay.put(today.minusDays(i), new long[2]);
        }
        for (Map<String, Object> row : rows) {
            long count = toLong(row.get("count"));
            long used = toLong(row.get("token_used"));
            calls += count;
            tokens += used;
            quota += toLong(row.get("quota"));
            byModel.merge(Objects.toString(row.get("model_name"), "未知模型"), count, Long::sum);
            LocalDate day = Instant.ofEpochSecond(toLong(row.get("created_at"))).atZone(ZONE).toLocalDate();
            long[] bucket = byDay.get(day);
            if (bucket != null) {
                bucket[0] += count;
                bucket[1] += used;
            }
        }
        stats.setCalls(calls);
        stats.setTokens(tokens);
        BigDecimal usd = BigDecimal.valueOf(quota).divide(QUOTA_PER_USD, 6, RoundingMode.HALF_UP);
        boolean cny = usdToCny != null && usdToCny.compareTo(BigDecimal.ZERO) > 0;
        stats.setAmount((cny ? usd.multiply(usdToCny) : usd).setScale(2, RoundingMode.HALF_UP));
        stats.setByModel(byModel.entrySet().stream()
            .sorted(Map.Entry.<String, Long>comparingByValue().reversed())
            .limit(TOP_MODELS)
            .map(e -> new NameValue(e.getKey(), e.getValue()))
            .toList());
        List<DailyUsage> daily = new ArrayList<>();
        byDay.forEach((day, bucket) -> {
            DailyUsage usage = new DailyUsage();
            usage.setDay(day.format(DAY));
            usage.setCalls(bucket[0]);
            usage.setTokens(bucket[1]);
            daily.add(usage);
        });
        stats.setByDay(daily);
        return stats;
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
