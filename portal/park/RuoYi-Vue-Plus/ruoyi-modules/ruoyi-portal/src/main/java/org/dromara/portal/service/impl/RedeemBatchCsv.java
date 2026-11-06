package org.dromara.portal.service.impl;

import org.dromara.portal.domain.PortalRedeemCode;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * 兑换码批次 CSV：表头与列顺序见《企业批次兑换码-客户备注与导出契约》。
 * UTF-8 带 BOM，CRLF，便于 Excel 打开。
 */
final class RedeemBatchCsv {

    static final String HEADER = "code,amount,expire_time,status,batch_no,batch_name,remark,used_time,used_name";

    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private RedeemBatchCsv() {
    }

    static byte[] toBytes(List<PortalRedeemCode> rows) {
        StringBuilder csv = new StringBuilder(HEADER.length() + 2 + rows.size() * 96);
        csv.append('\uFEFF').append(HEADER).append("\r\n");
        for (PortalRedeemCode row : rows) {
            csv.append(cell(row.getCode())).append(',')
                .append(cell(amount(row.getAmount()))).append(',')
                .append(cell(time(row.getExpireTime()))).append(',')
                .append(cell(row.getStatus())).append(',')
                .append(cell(row.getBatchNo())).append(',')
                .append(cell(row.getBatchName())).append(',')
                .append(cell(row.getRemark())).append(',')
                .append(cell(time(row.getUsedTime()))).append(',')
                .append(cell(row.getUsedName()))
                .append("\r\n");
        }
        return csv.toString().getBytes(StandardCharsets.UTF_8);
    }

    private static String amount(BigDecimal amount) {
        return amount == null ? null : amount.toPlainString();
    }

    private static String time(LocalDateTime time) {
        return time == null ? null : TIME.format(time);
    }

    /**
     * 含逗号、引号或换行时用双引号包裹，内部引号写成两个引号
     */
    private static String cell(String value) {
        if (value == null || value.isEmpty()) {
            return "";
        }
        boolean quote = value.indexOf(',') >= 0 || value.indexOf('"') >= 0 || value.indexOf('\n') >= 0 || value.indexOf('\r') >= 0;
        if (!quote) {
            return value;
        }
        return '"' + value.replace("\"", "\"\"") + '"';
    }

}
