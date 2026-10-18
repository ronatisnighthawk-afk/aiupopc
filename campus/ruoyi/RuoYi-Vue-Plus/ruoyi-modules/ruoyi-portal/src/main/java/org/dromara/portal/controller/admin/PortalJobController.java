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
import org.dromara.portal.domain.bo.PortalJobBo;
import org.dromara.portal.domain.vo.PortalJobVo;
import org.dromara.portal.service.IPortalJobService;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.Arrays;

/**
 * 门户管理 - 岗位与项目订单
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/portal/job")
public class PortalJobController extends BaseController {

    private final IPortalJobService jobService;

    /**
     * 分页查询岗位
     */
    @SaCheckPermission("portal:job:list")
    @GetMapping("/list")
    public R<PageResult<PortalJobVo>> list(PortalJobBo bo, PageQuery pageQuery) {
        return R.ok(jobService.queryPageList(bo, pageQuery));
    }

    /**
     * 查询岗位详情
     */
    @SaCheckPermission("portal:job:query")
    @GetMapping("/{jobId}")
    public R<PortalJobVo> getInfo(@PathVariable Long jobId) {
        return R.ok(jobService.queryById(jobId));
    }

    /**
     * 新增岗位
     */
    @SaCheckPermission("portal:job:add")
    @Log(title = "门户岗位", businessType = BusinessType.INSERT)
    @RepeatSubmit()
    @PostMapping
    public R<Void> add(@Validated(AddGroup.class) @RequestBody PortalJobBo bo) {
        return jobService.insertByBo(bo) ? R.ok() : R.fail();
    }

    /**
     * 修改岗位
     */
    @SaCheckPermission("portal:job:edit")
    @Log(title = "门户岗位", businessType = BusinessType.UPDATE)
    @RepeatSubmit()
    @PutMapping
    public R<Void> edit(@Validated(EditGroup.class) @RequestBody PortalJobBo bo) {
        return jobService.updateByBo(bo) ? R.ok() : R.fail();
    }

    /**
     * 删除岗位
     */
    @SaCheckPermission("portal:job:remove")
    @Log(title = "门户岗位", businessType = BusinessType.DELETE)
    @DeleteMapping("/{jobIds}")
    public R<Void> remove(@PathVariable Long[] jobIds) {
        return jobService.deleteByIds(Arrays.asList(jobIds)) ? R.ok() : R.fail();
    }

    /**
     * 审核门户用户发布的任务，通过后自动上架
     */
    @SaCheckPermission("portal:job:audit")
    @Log(title = "任务审核", businessType = BusinessType.UPDATE)
    @RepeatSubmit()
    @PutMapping("/audit")
    public R<Void> audit(@Validated @RequestBody AuditBody body) {
        return jobService.auditTask(body.jobId(), body.status(), body.auditRemark()) ? R.ok() : R.fail();
    }

    /**
     * 审核参数
     *
     * @param jobId       任务ID
     * @param status      审核结果（1通过 2驳回）
     * @param auditRemark 审核意见，驳回时必填
     */
    public record AuditBody(@NotNull(message = "任务ID不能为空") Long jobId,
                            @NotBlank(message = "审核结果不能为空") String status,
                            String auditRemark) {
    }

}
