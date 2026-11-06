package org.dromara.portal.service.impl;

import org.dromara.portal.domain.PortalRedeemCode;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 批次兑换码 CSV 的列、BOM 和转义。不连库。
 */
@Tag("dev")
@DisplayName("兑换码批次 CSV")
class RedeemBatchCsvTest {

    @Test
    @DisplayName("空批次仍带 BOM 和表头")
    void emptyBatchHasHeaderAndBom() {
        byte[] csv = RedeemBatchCsv.toBytes(List.of());
        assertEquals((byte) 0xEF, csv[0]);
        assertEquals((byte) 0xBB, csv[1]);
        assertEquals((byte) 0xBF, csv[2]);
        String text = new String(csv, StandardCharsets.UTF_8);
        assertTrue(text.startsWith("\uFEFF" + RedeemBatchCsv.HEADER + "\r\n"));
        assertEquals("\uFEFF" + RedeemBatchCsv.HEADER + "\r\n", text);
    }

    @Test
    @DisplayName("三种状态都写出，客户备注里的逗号和引号被转义")
    void rowsKeepStatusAndEscapeRemark() {
        PortalRedeemCode unused = row("AAAA-BBBB-CCCC-DDDD", "0", "合同号 \"HT,01\"\r\n第二行", null, null);
        PortalRedeemCode used = row("EEEE-FFFF-GGGG-HHHH", "1", "已交付", LocalDateTime.of(2026, 11, 6, 9, 8, 7), "园区用户");
        PortalRedeemCode voided = row("IIII-JJJJ-KKKK-LLLL", "2", null, null, null);

        String text = new String(RedeemBatchCsv.toBytes(List.of(unused, used, voided)), StandardCharsets.UTF_8);
        String expected = "\uFEFF" + RedeemBatchCsv.HEADER + "\r\n"
            + "AAAA-BBBB-CCCC-DDDD,100.00,2026-12-31 23:59:59,0,20261106120000AB,11月对公,\"合同号 \"\"HT,01\"\"\r\n第二行\",,\r\n"
            + "EEEE-FFFF-GGGG-HHHH,100.00,2026-12-31 23:59:59,1,20261106120000AB,11月对公,已交付,2026-11-06 09:08:07,园区用户\r\n"
            + "IIII-JJJJ-KKKK-LLLL,100.00,2026-12-31 23:59:59,2,20261106120000AB,11月对公,,,\r\n";
        assertEquals(expected, text);
    }

    private static PortalRedeemCode row(String code, String status, String remark, LocalDateTime usedTime, String usedName) {
        PortalRedeemCode row = new PortalRedeemCode();
        row.setCode(code);
        row.setAmount(new BigDecimal("100.00"));
        row.setExpireTime(LocalDateTime.of(2026, 12, 31, 23, 59, 59));
        row.setStatus(status);
        row.setBatchNo("20261106120000AB");
        row.setBatchName("11月对公");
        row.setRemark(remark);
        row.setUsedTime(usedTime);
        row.setUsedName(usedName);
        return row;
    }

}
