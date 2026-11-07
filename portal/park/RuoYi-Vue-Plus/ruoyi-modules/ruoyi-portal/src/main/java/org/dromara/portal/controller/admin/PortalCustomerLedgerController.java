package org.dromara.portal.controller.admin;

import cn.dev33.satoken.annotation.SaCheckPermission;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.utils.file.FileUtils;
import org.dromara.common.log.annotation.Log;
import org.dromara.common.log.enums.BusinessType;
import org.dromara.common.web.core.BaseController;
import org.dromara.portal.service.impl.CustomerLedgerRows;
import org.dromara.portal.service.impl.CustomerLedgerRows.Window;
import org.dromara.portal.service.impl.PortalCustomerLedgerService;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

/**
 * 钱包与券补 - 客户日/月账本：按平台用户导出一段时间内的入账与消耗（CSV）。不做在线支付、发票。
 * <p>
 * 列和口径见 docs/客户账本日月CSV导出契约.md。在线充值成功单能从 new-api 只读拿到时并入 credit_topup_yuan，否则该列为 0。
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/portal/wallet/ledger")
public class PortalCustomerLedgerController extends BaseController {

    private final PortalCustomerLedgerService ledgerService;

    /**
     * 导出客户账本
     *
     * @param grain  day 或 month
     * @param from   开始日期 yyyy-MM-dd（含）
     * @param to     结束日期 yyyy-MM-dd（含）
     * @param userId 平台用户，空为全部
     */
    @SaCheckPermission("portal:wallet:export")
    @Log(title = "客户账本", businessType = BusinessType.EXPORT)
    @GetMapping("/export")
    public void export(String grain, String from, String to, Long userId, HttpServletResponse response) throws IOException {
        Window window = ledgerService.window(grain, from, to);
        byte[] csv = ledgerService.export(window, userId);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.setContentType("text/csv;charset=UTF-8");
        FileUtils.setAttachmentResponseHeader(response, CustomerLedgerRows.filename(window));
        response.getOutputStream().write(csv);
    }

}
