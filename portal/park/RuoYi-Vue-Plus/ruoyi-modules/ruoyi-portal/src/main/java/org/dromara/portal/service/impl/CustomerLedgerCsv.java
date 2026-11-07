package org.dromara.portal.service.impl;

import org.dromara.portal.service.impl.CustomerLedgerRows.Line;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.util.List;

/**
 * 客户日/月账本 CSV：UTF-8 带 BOM，CRLF，便于 Excel 打开。不做支付、发票列。
 * <p>
 * credit_yuan = 兑换 + 发券 + 在线充值；consume_yuan = 模型券使用 + 算力券抵扣。金额保留四位小数（券流水本身就是四位）。
 */
final class CustomerLedgerCsv {

    static final String HEADER = "user_id,period,credit_yuan,consume_yuan,credit_redeem_yuan,credit_voucher_yuan,"
        + "credit_topup_yuan,consume_use_yuan,consume_deduct_yuan";

    private CustomerLedgerCsv() {
    }

    static byte[] toBytes(List<Line> lines) {
        StringBuilder csv = new StringBuilder(HEADER.length() + 2 + lines.size() * 80);
        csv.append('\uFEFF').append(HEADER).append("\r\n");
        for (Line line : lines) {
            BigDecimal credit = line.redeem().add(line.voucher()).add(line.topup());
            BigDecimal consume = line.use().add(line.deduct());
            csv.append(line.userId()).append(',')
                .append(line.period()).append(',')
                .append(amount(credit)).append(',')
                .append(amount(consume)).append(',')
                .append(amount(line.redeem())).append(',')
                .append(amount(line.voucher())).append(',')
                .append(amount(line.topup())).append(',')
                .append(amount(line.use())).append(',')
                .append(amount(line.deduct()))
                .append("\r\n");
        }
        return csv.toString().getBytes(StandardCharsets.UTF_8);
    }

    private static String amount(BigDecimal value) {
        return (value == null ? BigDecimal.ZERO : value).setScale(4, RoundingMode.HALF_UP).toPlainString();
    }

}
