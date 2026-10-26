package org.dromara.portal.controller.admin;

import cn.dev33.satoken.annotation.SaCheckPermission;
import jakarta.validation.constraints.NotBlank;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.PageResult;
import org.dromara.common.core.domain.R;
import org.dromara.common.log.annotation.Log;
import org.dromara.common.log.enums.BusinessType;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.redis.annotation.RepeatSubmit;
import org.dromara.common.web.core.BaseController;
import org.dromara.portal.domain.bo.PortalVoucherBatchBo;
import org.dromara.portal.domain.vo.PortalVoucherBatchVo;
import org.dromara.portal.service.IPortalVoucherService;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * 钱包与券补 - 批量发放：按版本（park / edu / ai）或手机号名单，先预览再确认
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/portal/voucherBatch")
public class PortalVoucherBatchController extends BaseController {

    private final IPortalVoucherService voucherService;

    /**
     * 发放记录
     */
    @SaCheckPermission("portal:voucherBatch:list")
    @GetMapping("/list")
    public R<PageResult<PortalVoucherBatchVo>> list(PageQuery pageQuery) {
        return R.ok(voucherService.queryBatches(pageQuery));
    }

    /**
     * 预览：人数、总金额、样例、没匹配上的手机号，和确认用的预览令牌（15 分钟有效）
     */
    @SaCheckPermission("portal:voucherBatch:add")
    @PostMapping("/preview")
    public R<Map<String, Object>> preview(@Validated @RequestBody PortalVoucherBatchBo bo) {
        return R.ok(voucherService.previewBatch(bo));
    }

    /**
     * 确认发放：按预览时的名单在后台逐个发券，返回批次号（列表里看进度）
     */
    @SaCheckPermission("portal:voucherBatch:add")
    @Log(title = "批量发券", businessType = BusinessType.INSERT)
    @RepeatSubmit()
    @PostMapping("/confirm")
    public R<String> confirm(@Validated @RequestBody ConfirmBody body) {
        return R.ok("已开始发放", voucherService.confirmBatch(body.token()));
    }

    /**
     * @param token 预览令牌
     */
    public record ConfirmBody(@NotBlank(message = "请先预览") String token) {
    }

}
