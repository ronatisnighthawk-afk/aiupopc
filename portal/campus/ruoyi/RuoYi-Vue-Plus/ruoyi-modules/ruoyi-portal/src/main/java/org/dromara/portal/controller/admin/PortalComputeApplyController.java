package org.dromara.portal.controller.admin;

import cn.dev33.satoken.annotation.SaCheckPermission;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.PageResult;
import org.dromara.common.core.domain.R;
import org.dromara.common.log.annotation.Log;
import org.dromara.common.log.enums.BusinessType;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.redis.annotation.RepeatSubmit;
import org.dromara.common.web.core.BaseController;
import org.dromara.portal.domain.bo.PortalComputeApplyBo;
import org.dromara.portal.domain.vo.PortalComputeApplyVo;
import org.dromara.portal.domain.vo.PortalVoucherVo;
import org.dromara.portal.service.IPortalComputeApplyService;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.List;

/**
 * 门户管理 - 算力申请审核
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/portal/computeApply")
public class PortalComputeApplyController extends BaseController {

    private final IPortalComputeApplyService applyService;

    /**
     * 分页查询算力申请
     */
    @SaCheckPermission("portal:computeApply:list")
    @GetMapping("/list")
    public R<PageResult<PortalComputeApplyVo>> list(PortalComputeApplyBo bo, PageQuery pageQuery) {
        return R.ok(applyService.queryPageList(bo, pageQuery));
    }

    /**
     * 查询算力申请详情
     */
    @SaCheckPermission("portal:computeApply:query")
    @GetMapping("/{applyId}")
    public R<PortalComputeApplyVo> getInfo(@PathVariable Long applyId) {
        return R.ok(applyService.queryById(applyId));
    }

    /**
     * 申请人现在可用的算力券（审核通过时可以选择抵扣）
     */
    @SaCheckPermission("portal:computeApply:audit")
    @GetMapping("/{applyId}/vouchers")
    public R<List<PortalVoucherVo>> vouchers(@PathVariable Long applyId) {
        return R.ok(applyService.applicantVouchers(applyId));
    }

    /**
     * 审核算力申请；通过时可以用申请人的算力券抵扣（交付仍走人工）
     */
    @SaCheckPermission("portal:computeApply:audit")
    @Log(title = "算力申请", businessType = BusinessType.UPDATE)
    @RepeatSubmit()
    @PutMapping("/audit")
    public R<Void> audit(@Validated @RequestBody AuditBody body) {
        return applyService.audit(body.applyId(), body.status(), body.auditRemark(), body.voucherAmount()) ? R.ok() : R.fail();
    }

    /**
     * 删除算力申请
     */
    @SaCheckPermission("portal:computeApply:remove")
    @Log(title = "算力申请", businessType = BusinessType.DELETE)
    @DeleteMapping("/{applyIds}")
    public R<Void> remove(@PathVariable Long[] applyIds) {
        return applyService.deleteByIds(Arrays.asList(applyIds)) ? R.ok() : R.fail();
    }

    /**
     * 审核参数
     *
     * @param applyId     申请ID
     * @param status      审核结果（1通过 2驳回）
     * @param auditRemark   审核意见
     * @param voucherAmount 用算力券抵扣的金额（元），不抵扣不填
     */
    public record AuditBody(@NotNull(message = "申请ID不能为空") Long applyId,
                            @NotBlank(message = "审核结果不能为空") String status,
                            String auditRemark,
                            @DecimalMin(value = "0", message = "抵扣金额不能小于 0")
                            @DecimalMax(value = "1000000", message = "抵扣金额太大") BigDecimal voucherAmount) {
    }

}
