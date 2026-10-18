package org.dromara.portal.controller.admin;

import cn.dev33.satoken.annotation.SaCheckPermission;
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
import org.dromara.portal.domain.bo.PortalCooperationApplyBo;
import org.dromara.portal.domain.vo.PortalCooperationApplyVo;
import org.dromara.portal.service.IPortalCooperationApplyService;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.Arrays;

/**
 * 门户管理 - 合作申请处理
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/portal/cooperationApply")
public class PortalCooperationApplyController extends BaseController {

    private final IPortalCooperationApplyService applyService;

    /**
     * 分页查询合作申请
     */
    @SaCheckPermission("portal:cooperationApply:list")
    @GetMapping("/list")
    public R<PageResult<PortalCooperationApplyVo>> list(PortalCooperationApplyBo bo, PageQuery pageQuery) {
        return R.ok(applyService.queryPageList(bo, pageQuery));
    }

    /**
     * 查询合作申请详情
     */
    @SaCheckPermission("portal:cooperationApply:query")
    @GetMapping("/{applyId}")
    public R<PortalCooperationApplyVo> getInfo(@PathVariable Long applyId) {
        return R.ok(applyService.queryById(applyId));
    }

    /**
     * 处理合作申请
     */
    @SaCheckPermission("portal:cooperationApply:audit")
    @Log(title = "合作申请", businessType = BusinessType.UPDATE)
    @RepeatSubmit()
    @PutMapping("/audit")
    public R<Void> audit(@Validated @RequestBody AuditBody body) {
        return applyService.audit(body.applyId(), body.status(), body.auditRemark()) ? R.ok() : R.fail();
    }

    /**
     * 删除合作申请
     */
    @SaCheckPermission("portal:cooperationApply:remove")
    @Log(title = "合作申请", businessType = BusinessType.DELETE)
    @DeleteMapping("/{applyIds}")
    public R<Void> remove(@PathVariable Long[] applyIds) {
        return applyService.deleteByIds(Arrays.asList(applyIds)) ? R.ok() : R.fail();
    }

    /**
     * 处理参数
     *
     * @param applyId     申请ID
     * @param status      处理结果（1已对接 2已关闭）
     * @param auditRemark 处理意见
     */
    public record AuditBody(@NotNull(message = "申请ID不能为空") Long applyId,
                            @NotBlank(message = "处理结果不能为空") String status,
                            String auditRemark) {
    }

}
