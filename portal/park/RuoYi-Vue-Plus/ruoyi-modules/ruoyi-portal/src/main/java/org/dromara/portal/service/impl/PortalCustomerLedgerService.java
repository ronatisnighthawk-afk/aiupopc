package org.dromara.portal.service.impl;

import lombok.RequiredArgsConstructor;
import org.dromara.portal.mapper.PortalCustomerLedgerMapper;
import org.dromara.portal.newapi.NewApiTopupCredits;
import org.dromara.portal.service.impl.CustomerLedgerRows.Line;
import org.dromara.portal.service.impl.CustomerLedgerRows.Window;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 管理端客户日/月账本：把兑换、发券、在线充值和券消耗合成 CSV 字节。
 */
@RequiredArgsConstructor
@Service
public class PortalCustomerLedgerService {

    private final PortalCustomerLedgerMapper ledgerMapper;
    private final NewApiTopupCredits topups;

    public Window window(String grain, String from, String to) {
        return CustomerLedgerRows.window(grain, from, to);
    }

    public byte[] export(Window window, Long userId) {
        boolean month = CustomerLedgerRows.MONTH.equals(window.grain());
        List<Line> lines = CustomerLedgerRows.merge(
            ledgerMapper.selectRedeem(window.start(), window.endExclusive(), window.sqlPattern(), userId),
            ledgerMapper.selectVoucher(window.start(), window.endExclusive(), window.sqlPattern(), userId),
            topups.credits(window.start(), window.endExclusive(), month, userId));
        return CustomerLedgerCsv.toBytes(lines);
    }

}
