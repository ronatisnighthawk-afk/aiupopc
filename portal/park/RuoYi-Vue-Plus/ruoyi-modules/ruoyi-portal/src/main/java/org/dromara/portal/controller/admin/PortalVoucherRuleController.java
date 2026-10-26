package org.dromara.portal.controller.admin;

import cn.dev33.satoken.annotation.SaCheckPermission;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.PageResult;
import org.dromara.common.core.domain.R;
import org.dromara.common.core.validate.AddGroup;
import org.dromara.common.core.validate.EditGroup;
import org.dromara.common.log.annotation.Log;
import org.dromara.common.log.enums.BusinessType;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.redis.annotation.RepeatSubmit;
import org.dromara.common.web.core.BaseController;
import org.dromara.portal.domain.bo.PortalVoucherRuleBo;
import org.dromara.portal.domain.vo.PortalVoucherRuleVo;
import org.dromara.portal.service.IPortalVoucherService;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.Arrays;
import java.util.List;

/**
 * 钱包与券补 - 券种与发放规则（券种、面值、有效期、用途、自动发放时机；默认都不自动发放）
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/portal/voucherRule")
public class PortalVoucherRuleController extends BaseController {

    private final IPortalVoucherService voucherService;

    /**
     * 分页查询券种（带已发出张数）
     */
    @SaCheckPermission("portal:voucherRule:list")
    @GetMapping("/list")
    public R<PageResult<PortalVoucherRuleVo>> list(PageQuery pageQuery) {
        return R.ok(voucherService.queryRules(pageQuery));
    }

    /**
     * 全部券种（批量发放时选择）
     */
    @SaCheckPermission("portal:voucherBatch:list")
    @GetMapping("/options")
    public R<List<PortalVoucherRuleVo>> options() {
        return R.ok(voucherService.listRules());
    }

    /**
     * 券种详情
     */
    @SaCheckPermission("portal:voucherRule:query")
    @GetMapping("/{ruleId}")
    public R<PortalVoucherRuleVo> getInfo(@PathVariable Long ruleId) {
        return R.ok(voucherService.queryRule(ruleId));
    }

    /**
     * 新增券种（新建的先不自动发放）
     */
    @SaCheckPermission("portal:voucherRule:add")
    @Log(title = "券种与规则", businessType = BusinessType.INSERT)
    @RepeatSubmit()
    @PostMapping
    public R<Void> add(@Validated(AddGroup.class) @RequestBody PortalVoucherRuleBo bo) {
        return voucherService.insertRule(bo) ? R.ok() : R.fail();
    }

    /**
     * 修改券种（面值、有效期等只影响之后发的券）
     */
    @SaCheckPermission("portal:voucherRule:edit")
    @Log(title = "券种与规则", businessType = BusinessType.UPDATE)
    @RepeatSubmit()
    @PutMapping
    public R<Void> edit(@Validated(EditGroup.class) @RequestBody PortalVoucherRuleBo bo) {
        return voucherService.updateRule(bo) ? R.ok() : R.fail();
    }

    /**
     * 开启（0）/ 关闭（1）自动发放
     */
    @SaCheckPermission("portal:voucherRule:edit")
    @Log(title = "券种与规则", businessType = BusinessType.UPDATE)
    @PutMapping("/status")
    public R<Void> changeStatus(@Validated @RequestBody StatusBody body) {
        return voucherService.changeRuleStatus(body.ruleId(), body.status()) ? R.ok() : R.fail();
    }

    /**
     * 删除券种（已经发过券的不能删）
     */
    @SaCheckPermission("portal:voucherRule:remove")
    @Log(title = "券种与规则", businessType = BusinessType.DELETE)
    @DeleteMapping("/{ruleIds}")
    public R<Void> remove(@PathVariable Long[] ruleIds) {
        return voucherService.deleteRules(Arrays.asList(ruleIds)) ? R.ok() : R.fail();
    }

    /**
     * @param ruleId 规则ID
     * @param status 0开启自动发放 1关闭
     */
    public record StatusBody(@NotNull(message = "规则ID不能为空") Long ruleId,
                             @NotBlank(message = "状态不能为空") String status) {
    }

}
