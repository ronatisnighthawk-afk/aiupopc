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
import org.dromara.portal.domain.bo.PortalWorkBo;
import org.dromara.portal.domain.vo.PortalWorkVo;
import org.dromara.portal.service.IPortalWorkService;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.Arrays;

/**
 * 门户管理 - 作品审核
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/portal/work")
public class PortalWorkController extends BaseController {

    private final IPortalWorkService workService;

    /**
     * 分页查询作品
     */
    @SaCheckPermission("portal:work:list")
    @GetMapping("/list")
    public R<PageResult<PortalWorkVo>> list(PortalWorkBo bo, PageQuery pageQuery) {
        return R.ok(workService.queryPageList(bo, pageQuery));
    }

    /**
     * 查询作品详情
     */
    @SaCheckPermission("portal:work:query")
    @GetMapping("/{workId}")
    public R<PortalWorkVo> getInfo(@PathVariable Long workId) {
        return R.ok(workService.queryById(workId));
    }

    /**
     * 审核作品：待审核的通过或驳回，已通过的可以下架
     */
    @SaCheckPermission("portal:work:audit")
    @Log(title = "作品审核", businessType = BusinessType.UPDATE)
    @RepeatSubmit()
    @PutMapping("/audit")
    public R<Void> audit(@Validated @RequestBody AuditBody body) {
        return workService.audit(body.workId(), body.status(), body.auditRemark()) ? R.ok() : R.fail();
    }

    /**
     * 删除作品
     */
    @SaCheckPermission("portal:work:remove")
    @Log(title = "作品审核", businessType = BusinessType.DELETE)
    @DeleteMapping("/{workIds}")
    public R<Void> remove(@PathVariable Long[] workIds) {
        return workService.deleteByIds(Arrays.asList(workIds)) ? R.ok() : R.fail();
    }

    /**
     * 审核参数
     *
     * @param workId      作品ID
     * @param status      审核结果（1通过 2驳回 3下架）
     * @param auditRemark 审核意见，驳回和下架时必填
     */
    public record AuditBody(@NotNull(message = "作品ID不能为空") Long workId,
                            @NotBlank(message = "审核结果不能为空") String status,
                            String auditRemark) {
    }

}
