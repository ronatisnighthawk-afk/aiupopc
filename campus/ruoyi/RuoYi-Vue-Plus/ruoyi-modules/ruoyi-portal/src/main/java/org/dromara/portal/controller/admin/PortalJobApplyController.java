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
import org.dromara.portal.domain.bo.PortalJobApplyBo;
import org.dromara.portal.domain.vo.PortalJobApplyVo;
import org.dromara.portal.service.IPortalJobApplyService;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.Arrays;

/**
 * 门户管理 - 岗位投递处理
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/portal/jobApply")
public class PortalJobApplyController extends BaseController {

    private final IPortalJobApplyService applyService;

    /**
     * 分页查询岗位投递
     */
    @SaCheckPermission("portal:jobApply:list")
    @GetMapping("/list")
    public R<PageResult<PortalJobApplyVo>> list(PortalJobApplyBo bo, PageQuery pageQuery) {
        return R.ok(applyService.queryPageList(bo, pageQuery));
    }

    /**
     * 查询投递详情
     */
    @SaCheckPermission("portal:jobApply:query")
    @GetMapping("/{applyId}")
    public R<PortalJobApplyVo> getInfo(@PathVariable Long applyId) {
        return R.ok(applyService.queryById(applyId));
    }

    /**
     * 处理投递
     */
    @SaCheckPermission("portal:jobApply:audit")
    @Log(title = "岗位投递", businessType = BusinessType.UPDATE)
    @RepeatSubmit()
    @PutMapping("/audit")
    public R<Void> audit(@Validated @RequestBody AuditBody body) {
        return applyService.audit(body.applyId(), body.status(), body.auditRemark()) ? R.ok() : R.fail();
    }

    /**
     * 删除投递
     */
    @SaCheckPermission("portal:jobApply:remove")
    @Log(title = "岗位投递", businessType = BusinessType.DELETE)
    @DeleteMapping("/{applyIds}")
    public R<Void> remove(@PathVariable Long[] applyIds) {
        return applyService.deleteByIds(Arrays.asList(applyIds)) ? R.ok() : R.fail();
    }

    /**
     * 处理参数
     *
     * @param applyId     投递ID
     * @param status      处理结果（1通过初筛 2暂不合适）
     * @param auditRemark 反馈意见
     */
    public record AuditBody(@NotNull(message = "投递ID不能为空") Long applyId,
                            @NotBlank(message = "处理结果不能为空") String status,
                            String auditRemark) {
    }

}
