package org.dromara.portal.service.impl;

import org.dromara.common.core.constant.HttpStatus;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.StringUtils;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * 客户账本的时间窗和行合并。口径见 docs/客户账本日月CSV导出契约.md。
 * <p>
 * 入账 = 兑换成功金额 + 券发放（issue）+ new-api 在线充值成功单；消耗 = 模型券使用（use）+ 算力券抵扣（deduct）。
 * 作废（void）不计入。兑换映射不到平台用户的行跳过。
 */
public final class CustomerLedgerRows {

    static final int MAX_ROWS = 50_000;
    static final String DAY = "day";
    static final String MONTH = "month";

    private CustomerLedgerRows() {
    }

    /**
     * 含首尾两天。按日跨度不超过 93 天，按月不超过 12 个自然月
     */
    public record Window(String grain, LocalDate from, LocalDate to, LocalDateTime start, LocalDateTime endExclusive, String sqlPattern) {
    }

    /**
     * 一个平台用户在一个周期上的金额，尚未四舍五入
     */
    record Line(long userId, String period, BigDecimal redeem, BigDecimal voucher, BigDecimal topup,
                BigDecimal use, BigDecimal deduct) {
    }

    static Window window(String grain, String from, String to) {
        if (!DAY.equals(grain) && !MONTH.equals(grain)) {
            throw bad("grain 只能是 day 或 month");
        }
        if (StringUtils.isBlank(from) || StringUtils.isBlank(to)) {
            throw bad("请填写开始日期和结束日期（yyyy-MM-dd）");
        }
        LocalDate startDate;
        LocalDate endDate;
        try {
            startDate = LocalDate.parse(from.trim());
            endDate = LocalDate.parse(to.trim());
        } catch (DateTimeParseException e) {
            throw bad("日期格式应为 yyyy-MM-dd");
        }
        if (endDate.isBefore(startDate)) {
            throw bad("结束日期不能早于开始日期");
        }
        if (DAY.equals(grain)) {
            long days = ChronoUnit.DAYS.between(startDate, endDate) + 1;
            if (days > 93) {
                throw bad("按日导出最多 93 天");
            }
        } else {
            long months = ChronoUnit.MONTHS.between(startDate.withDayOfMonth(1), endDate.withDayOfMonth(1)) + 1;
            if (months > 12) {
                throw bad("按月导出最多 12 个月");
            }
        }
        String pattern = DAY.equals(grain) ? "%Y-%m-%d" : "%Y-%m";
        return new Window(grain, startDate, endDate, startDate.atStartOfDay(), endDate.plusDays(1).atStartOfDay(), pattern);
    }

    public static String filename(Window window) {
        return "ledger-" + window.grain() + "-" + window.from() + "_" + window.to() + ".csv";
    }

    static List<Line> merge(List<Map<String, Object>> redeems, List<Map<String, Object>> vouchers, List<TopupSlice> topups) {
        Map<Key, Acc> rows = new TreeMap<>();
        if (redeems != null) {
            for (Map<String, Object> row : redeems) {
                add(rows, id(row.get("userId")), text(row.get("period")), money(row.get("amount")), BigDecimal.ZERO,
                    BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO);
            }
        }
        if (vouchers != null) {
            for (Map<String, Object> row : vouchers) {
                add(rows, id(row.get("userId")), text(row.get("period")), BigDecimal.ZERO, money(row.get("issueAmount")),
                    BigDecimal.ZERO, money(row.get("useAmount")), money(row.get("deductAmount")));
            }
        }
        if (topups != null) {
            for (TopupSlice slice : topups) {
                add(rows, slice.userId(), slice.period(), BigDecimal.ZERO, BigDecimal.ZERO, slice.yuan(),
                    BigDecimal.ZERO, BigDecimal.ZERO);
            }
        }
        List<Line> lines = new ArrayList<>(rows.size());
        for (Map.Entry<Key, Acc> entry : rows.entrySet()) {
            Acc acc = entry.getValue();
            if (acc.zero()) {
                continue;
            }
            lines.add(new Line(entry.getKey().userId(), entry.getKey().period(), acc.redeem, acc.voucher, acc.topup, acc.use, acc.deduct));
        }
        return lines;
    }

    private static void add(Map<Key, Acc> rows, Long userId, String period, BigDecimal redeem, BigDecimal voucher,
                            BigDecimal topup, BigDecimal use, BigDecimal deduct) {
        if (userId == null || StringUtils.isBlank(period)) {
            return;
        }
        if (redeem.signum() == 0 && voucher.signum() == 0 && topup.signum() == 0 && use.signum() == 0 && deduct.signum() == 0) {
            return;
        }
        Key key = new Key(userId, period);
        Acc acc = rows.get(key);
        if (acc == null) {
            if (rows.size() >= MAX_ROWS) {
                throw bad("导出结果超过 5 万行，请缩小时间范围或指定用户");
            }
            acc = new Acc();
            rows.put(key, acc);
        }
        acc.redeem = acc.redeem.add(redeem);
        acc.voucher = acc.voucher.add(voucher);
        acc.topup = acc.topup.add(topup);
        acc.use = acc.use.add(use);
        acc.deduct = acc.deduct.add(deduct);
    }

    private static ServiceException bad(String message) {
        return new ServiceException(message, HttpStatus.BAD_REQUEST);
    }

    private static Long id(Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof Number number) {
            return number.longValue();
        }
        String text = value.toString().trim();
        return text.isEmpty() ? null : Long.parseLong(text);
    }

    private static String text(Object value) {
        return value == null ? "" : value.toString();
    }

    private static BigDecimal money(Object value) {
        if (value instanceof BigDecimal amount) {
            return amount;
        }
        return value == null ? BigDecimal.ZERO : new BigDecimal(value.toString());
    }

    private record Key(long userId, String period) implements Comparable<Key> {
        @Override
        public int compareTo(Key other) {
            int byUser = Long.compare(userId, other.userId);
            return byUser != 0 ? byUser : period.compareTo(other.period);
        }
    }

    private static final class Acc {
        private BigDecimal redeem = BigDecimal.ZERO;
        private BigDecimal voucher = BigDecimal.ZERO;
        private BigDecimal topup = BigDecimal.ZERO;
        private BigDecimal use = BigDecimal.ZERO;
        private BigDecimal deduct = BigDecimal.ZERO;

        private boolean zero() {
            return redeem.signum() == 0 && voucher.signum() == 0 && topup.signum() == 0 && use.signum() == 0 && deduct.signum() == 0;
        }
    }

    /**
     * new-api 在线充值成功单折成的元，已经按平台用户和周期加总
     */
    public record TopupSlice(long userId, String period, BigDecimal yuan) {
    }

}
