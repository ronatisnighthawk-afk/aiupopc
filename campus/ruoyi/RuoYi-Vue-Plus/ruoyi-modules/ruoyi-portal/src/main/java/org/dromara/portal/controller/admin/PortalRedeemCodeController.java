package org.dromara.portal.controller.admin;

import cn.dev33.satoken.annotation.SaCheckPermission;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.PageResult;
import org.dromara.common.core.domain.R;
import org.dromara.common.log.annotation.Log;
import org.dromara.common.log.enums.BusinessType;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.redis.annotation.RepeatSubmit;
import org.dromara.common.web.core.BaseController;
import org.dromara.portal.domain.bo.PortalRedeemCodeBo;
import org.dromara.portal.domain.vo.PortalRedeemCodeVo;
import org.dromara.portal.service.IPortalRedeemService;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;

/**
 * AI 办公与充值 - 兑换码（Token 充值）
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/portal/redeemCode")
public class PortalRedeemCodeController extends BaseController {

    private final IPortalRedeemService redeemService;

    /**
     * 分页查询兑换码
     */
    @SaCheckPermission("portal:redeemCode:list")
    @GetMapping("/list")
    public R<PageResult<PortalRedeemCodeVo>> list(PortalRedeemCodeBo bo, PageQuery pageQuery) {
        return R.ok(redeemService.queryPageList(bo, pageQuery));
    }

    /**
     * 批量生成兑换码，返回生成的兑换码（方便直接复制发给客户）
     */
    @SaCheckPermission("portal:redeemCode:add")
    @Log(title = "兑换码", businessType = BusinessType.INSERT)
    @RepeatSubmit()
    @PostMapping("/generate")
    public R<List<String>> generate(@Validated @RequestBody GenerateBody body) {
        return R.ok(redeemService.generate(body.count(), body.amount(), body.batchName(), body.expireTime(), body.remark()));
    }

    /**
     * 作废未使用的兑换码
     */
    @SaCheckPermission("portal:redeemCode:edit")
    @Log(title = "兑换码", businessType = BusinessType.UPDATE)
    @PutMapping("/void/{codeIds}")
    public R<Void> voidCodes(@PathVariable Long[] codeIds) {
        int n = redeemService.voidCodes(Arrays.asList(codeIds));
        return R.ok("已作废 " + n + " 个（已使用的不受影响）", null);
    }

    /**
     * 删除未使用或已作废的兑换码；已使用的保留对账
     */
    @SaCheckPermission("portal:redeemCode:remove")
    @Log(title = "兑换码", businessType = BusinessType.DELETE)
    @DeleteMapping("/{codeIds}")
    public R<Void> remove(@PathVariable Long[] codeIds) {
        int n = redeemService.deleteCodes(Arrays.asList(codeIds));
        return R.ok("已删除 " + n + " 个（已使用的保留对账）", null);
    }

    /**
     * 生成参数
     *
     * @param count      数量
     * @param amount     面值（元）
     * @param batchName  批次名称
     * @param expireTime 兑换截止时间，可空
     * @param remark     备注
     */
    public record GenerateBody(@Min(value = 1, message = "至少生成 1 个") @Max(value = 500, message = "一次最多生成 500 个") int count,
                               @NotNull(message = "请填写面值") @DecimalMin(value = "0.01", message = "面值至少 0.01 元")
                               @DecimalMax(value = "100000", message = "面值不能超过 100000 元") BigDecimal amount,
                               @NotBlank(message = "请填写批次名称") @Size(max = 100, message = "批次名称不能超过{max}个字符") String batchName,
                               LocalDateTime expireTime,
                               @Size(max = 500, message = "备注不能超过{max}个字符") String remark) {
    }

}
