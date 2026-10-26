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
import org.dromara.portal.domain.bo.PortalOpcApplyBo;
import org.dromara.portal.domain.vo.PortalOpcApplyVo;
import org.dromara.portal.service.IPortalOpcApplyService;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.Arrays;

/**
 * 门户管理 - OPC 入驻申请审核
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/portal/opcApply")
public class PortalOpcApplyController extends BaseController {

    private final IPortalOpcApplyService applyService;

    /**
     * 分页查询入驻申请
     */
    @SaCheckPermission("portal:opcApply:list")
    @GetMapping("/list")
    public R<PageResult<PortalOpcApplyVo>> list(PortalOpcApplyBo bo, PageQuery pageQuery) {
        return R.ok(applyService.queryPageList(bo, pageQuery));
    }

    /**
     * 查询入驻申请详情
     */
    @SaCheckPermission("portal:opcApply:query")
    @GetMapping("/{applyId}")
    public R<PortalOpcApplyVo> getInfo(@PathVariable Long applyId) {
        return R.ok(applyService.queryById(applyId));
    }

    /**
     * 审核入驻申请
     */
    @SaCheckPermission("portal:opcApply:audit")
    @Log(title = "OPC入驻申请", businessType = BusinessType.UPDATE)
    @RepeatSubmit()
    @PutMapping("/audit")
    public R<Void> audit(@Validated @RequestBody AuditBody body) {
        // 返回给运营看的说明：审核结果同步到 AI 平台申请中心，审核通过时平台按规则自动发券
        return R.ok(applyService.audit(body.applyId(), body.status(), body.auditRemark()), null);
    }

    /**
     * 删除入驻申请
     */
    @SaCheckPermission("portal:opcApply:remove")
    @Log(title = "OPC入驻申请", businessType = BusinessType.DELETE)
    @DeleteMapping("/{applyIds}")
    public R<Void> remove(@PathVariable Long[] applyIds) {
        return applyService.deleteByIds(Arrays.asList(applyIds)) ? R.ok() : R.fail();
    }

    /**
     * 审核参数
     *
     * @param applyId     申请ID
     * @param status      审核结果（1通过 2驳回）
     * @param auditRemark 审核意见
     */
    public record AuditBody(@NotNull(message = "申请ID不能为空") Long applyId,
                            @NotBlank(message = "审核结果不能为空") String status,
                            String auditRemark) {
    }

}
