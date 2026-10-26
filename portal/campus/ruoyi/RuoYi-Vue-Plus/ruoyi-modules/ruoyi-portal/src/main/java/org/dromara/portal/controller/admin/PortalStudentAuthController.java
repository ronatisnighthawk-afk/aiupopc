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
import org.dromara.portal.domain.bo.PortalStudentAuthBo;
import org.dromara.portal.domain.vo.PortalStudentAuthVo;
import org.dromara.portal.service.IPortalStudentAuthService;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.Arrays;

/**
 * 门户管理 - 学生认证审核
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/portal/studentAuth")
public class PortalStudentAuthController extends BaseController {

    private final IPortalStudentAuthService authService;

    /**
     * 分页查询学生认证
     */
    @SaCheckPermission("portal:studentAuth:list")
    @GetMapping("/list")
    public R<PageResult<PortalStudentAuthVo>> list(PortalStudentAuthBo bo, PageQuery pageQuery) {
        return R.ok(authService.queryPageList(bo, pageQuery));
    }

    /**
     * 查询学生认证详情
     */
    @SaCheckPermission("portal:studentAuth:query")
    @GetMapping("/{authId}")
    public R<PortalStudentAuthVo> getInfo(@PathVariable Long authId) {
        return R.ok(authService.queryById(authId));
    }

    /**
     * 审核学生认证
     */
    @SaCheckPermission("portal:studentAuth:audit")
    @Log(title = "学生认证", businessType = BusinessType.UPDATE)
    @RepeatSubmit()
    @PutMapping("/audit")
    public R<Void> audit(@Validated @RequestBody AuditBody body) {
        // 返回给运营看的说明：审核结果同步到 AI 平台申请中心，审核通过时平台按规则自动发券
        return R.ok(authService.audit(body.authId(), body.status(), body.auditRemark()), null);
    }

    /**
     * 删除学生认证
     */
    @SaCheckPermission("portal:studentAuth:remove")
    @Log(title = "学生认证", businessType = BusinessType.DELETE)
    @DeleteMapping("/{authIds}")
    public R<Void> remove(@PathVariable Long[] authIds) {
        return authService.deleteByIds(Arrays.asList(authIds)) ? R.ok() : R.fail();
    }

    /**
     * 审核参数
     *
     * @param authId      认证ID
     * @param status      审核结果（1通过 2驳回）
     * @param auditRemark 审核意见，驳回时必填
     */
    public record AuditBody(@NotNull(message = "认证ID不能为空") Long authId,
                            @NotBlank(message = "审核结果不能为空") String status,
                            String auditRemark) {
    }

}
