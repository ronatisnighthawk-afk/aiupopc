package org.dromara.portal.controller.admin;

import cn.dev33.satoken.annotation.SaCheckPermission;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.PageResult;
import org.dromara.common.core.domain.R;
import org.dromara.common.excel.utils.ExcelBuilder;
import org.dromara.common.log.annotation.Log;
import org.dromara.common.log.enums.BusinessType;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.redis.annotation.RepeatSubmit;
import org.dromara.common.web.core.BaseController;
import org.dromara.portal.domain.bo.PortalVoucherBo;
import org.dromara.portal.domain.vo.PortalVoucherVo;
import org.dromara.portal.service.IPortalVoucherService;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * 钱包与券补 - 券记录：每张券的剩余、到期与作废
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/portal/voucher")
public class PortalVoucherController extends BaseController {

    private final IPortalVoucherService voucherService;

    /**
     * 分页查询券
     */
    @SaCheckPermission("portal:voucher:list")
    @GetMapping("/list")
    public R<PageResult<PortalVoucherVo>> list(PortalVoucherBo bo, PageQuery pageQuery) {
        return R.ok(voucherService.queryVouchers(bo, pageQuery));
    }

    /**
     * 导出券（最多 1 万条）
     */
    @SaCheckPermission("portal:voucher:export")
    @Log(title = "券记录", businessType = BusinessType.EXPORT)
    @PostMapping("/export")
    public void export(PortalVoucherBo bo, HttpServletResponse response) {
        ExcelBuilder.of(voucherService.exportVouchers(bo), PortalVoucherVo.class).sheetName("券记录").toResponse(response);
    }

    /**
     * 手动作废一张可用的券：模型券回收 min(券剩余, 当前余额)，算力券清零，计入券补报表的「作废」
     */
    @SaCheckPermission("portal:voucher:edit")
    @Log(title = "券记录", businessType = BusinessType.UPDATE)
    @RepeatSubmit()
    @PutMapping("/{voucherId}/void")
    public R<PortalVoucherVo> voidVoucher(@PathVariable Long voucherId, @Validated @RequestBody(required = false) VoidBody body) {
        return R.ok("已作废", voucherService.voidVoucher(voucherId, body == null ? null : body.reason()));
    }

    /**
     * 立即执行一次记账与到期作废（平时每小时自动执行）
     */
    @SaCheckPermission("portal:voucher:expire")
    @Log(title = "券记录", businessType = BusinessType.OTHER)
    @RepeatSubmit()
    @PostMapping("/expire/run")
    public R<Map<String, Integer>> runExpire() {
        return R.ok(voucherService.runHourly());
    }

    /**
     * @param reason 作废原因（写进券的备注）
     */
    public record VoidBody(@Size(max = 200, message = "原因不能超过{max}个字符") String reason) {
    }

}
