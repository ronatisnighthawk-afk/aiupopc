package org.dromara.portal.service.impl;

import org.dromara.common.core.exception.ServiceException;
import org.dromara.portal.service.impl.CustomerLedgerRows.Line;
import org.dromara.portal.service.impl.CustomerLedgerRows.TopupSlice;
import org.dromara.portal.service.impl.CustomerLedgerRows.Window;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * 客户日/月账本的时间窗、合并和 CSV。不连库。
 */
@Tag("dev")
@DisplayName("客户账本 CSV")
class CustomerLedgerCsvTest {

    @Test
    @DisplayName("空结果仍带 BOM 和表头")
    void emptyHasHeaderAndBom() {
        byte[] csv = CustomerLedgerCsv.toBytes(List.of());
        assertEquals((byte) 0xEF, csv[0]);
        assertEquals((byte) 0xBB, csv[1]);
        assertEquals((byte) 0xBF, csv[2]);
        String text = new String(csv, StandardCharsets.UTF_8);
        assertEquals("\uFEFF" + CustomerLedgerCsv.HEADER + "\r\n", text);
    }

    @Test
    @DisplayName("同一用户同一天：兑换、发券、在线充值相加为入账，使用和抵扣相加为消耗")
    void mergesCreditAndConsumeForOneDay() {
        List<Line> lines = CustomerLedgerRows.merge(
            List.of(row("userId", 7L, "period", "2026-11-07", "amount", new BigDecimal("10.00"))),
            List.of(voucher(7L, "2026-11-07", "0.0500", "0.0100", "0.6000")),
            List.of(new TopupSlice(7L, "2026-11-07", new BigDecimal("2"))));

        String text = new String(CustomerLedgerCsv.toBytes(lines), StandardCharsets.UTF_8);
        String expected = "\uFEFF" + CustomerLedgerCsv.HEADER + "\r\n"
            + "7,2026-11-07,12.0500,0.6100,10.0000,0.0500,2.0000,0.0100,0.6000\r\n";
        assertEquals(expected, text);
    }

    @Test
    @DisplayName("按月把同一用户的两天合成一行，映射不上的兑换和全 0 行丢掉，用户和周期排序")
    void monthRowsSkipUnmappedAndSort() {
        Map<String, Object> unmapped = new HashMap<>();
        unmapped.put("userId", null);
        unmapped.put("period", "2026-11");
        unmapped.put("amount", new BigDecimal("9"));
        List<Line> lines = CustomerLedgerRows.merge(
            List.of(
                row("userId", 8L, "period", "2026-11", "amount", new BigDecimal("1.5")),
                row("userId", 3L, "period", "2026-11", "amount", new BigDecimal("4")),
                unmapped),
            List.of(
                voucher(8L, "2026-11", "0", "1.25", "0"),
                voucher(3L, "2026-10", "0", "0", "0.5")),
            List.of(new TopupSlice(3L, "2026-11", BigDecimal.ZERO)));

        assertEquals(List.of(3L, 3L, 8L), lines.stream().map(Line::userId).toList());
        assertEquals(List.of("2026-10", "2026-11", "2026-11"), lines.stream().map(Line::period).toList());
        Line november = lines.get(1);
        assertEquals(new BigDecimal("4"), november.redeem());
        assertEquals(0, november.topup().signum());
        assertEquals(0, november.deduct().signum());
        assertEquals(new BigDecimal("1.25"), lines.get(2).use());
    }

    @Test
    @DisplayName("按日最多 93 天，按月最多 12 个月，日期写错或颠倒返回 400")
    void windowLimits() {
        Window day = CustomerLedgerRows.window("day", "2026-01-01", "2026-04-03");
        assertEquals(LocalDate.of(2026, 1, 1), day.from());
        assertEquals(LocalDate.of(2026, 4, 4).atStartOfDay(), day.endExclusive());
        assertEquals("%Y-%m-%d", day.sqlPattern());
        assertEquals("ledger-day-2026-01-01_2026-04-03.csv", CustomerLedgerRows.filename(day));

        Window month = CustomerLedgerRows.window("month", "2026-01-15", "2026-12-20");
        assertEquals("%Y-%m", month.sqlPattern());
        assertEquals("ledger-month-2026-01-15_2026-12-20.csv", CustomerLedgerRows.filename(month));

        assertEquals(400, assertThrows(ServiceException.class, () -> CustomerLedgerRows.window("day", "2026-01-01", "2026-04-04")).getCode());
        assertEquals(400, assertThrows(ServiceException.class, () -> CustomerLedgerRows.window("month", "2026-01-01", "2027-01-01")).getCode());
        assertEquals(400, assertThrows(ServiceException.class, () -> CustomerLedgerRows.window("week", "2026-01-01", "2026-01-02")).getCode());
        assertEquals(400, assertThrows(ServiceException.class, () -> CustomerLedgerRows.window("day", "2026-02-02", "2026-02-01")).getCode());
        assertEquals(400, assertThrows(ServiceException.class, () -> CustomerLedgerRows.window("day", "2026/01/01", "2026-01-02")).getCode());
    }

    @Test
    @DisplayName("超过 5 万行返回 400")
    void rejectsMoreThanFiftyThousandRows() {
        List<Map<String, Object>> redeems = new ArrayList<>();
        for (int i = 0; i < CustomerLedgerRows.MAX_ROWS + 1; i++) {
            redeems.add(row("userId", (long) i + 1, "period", "2026-11-01", "amount", BigDecimal.ONE));
        }
        ServiceException ex = assertThrows(ServiceException.class, () -> CustomerLedgerRows.merge(redeems, List.of(), List.of()));
        assertEquals(400, ex.getCode());
    }

    private static Map<String, Object> row(Object... pairs) {
        Map<String, Object> row = new HashMap<>();
        for (int i = 0; i < pairs.length; i += 2) {
            row.put((String) pairs[i], pairs[i + 1]);
        }
        return row;
    }

    private static Map<String, Object> voucher(long userId, String period, String issue, String use, String deduct) {
        return row("userId", userId, "period", period, "issueAmount", new BigDecimal(issue),
            "useAmount", new BigDecimal(use), "deductAmount", new BigDecimal(deduct));
    }

}
