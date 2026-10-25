package org.dromara.portal.controller.admin;

import cn.dev33.satoken.annotation.SaCheckPermission;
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
import org.dromara.portal.domain.bo.PortalComputeBo;
import org.dromara.portal.domain.vo.PortalComputeVo;
import org.dromara.portal.service.IPortalComputeService;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.Arrays;

/**
 * 门户管理 - 算力资源
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/portal/compute")
public class PortalComputeController extends BaseController {

    private final IPortalComputeService computeService;

    /**
     * 分页查询算力资源
     */
    @SaCheckPermission("portal:compute:list")
    @GetMapping("/list")
    public R<PageResult<PortalComputeVo>> list(PortalComputeBo bo, PageQuery pageQuery) {
        return R.ok(computeService.queryPageList(bo, pageQuery));
    }

    /**
     * 查询算力资源详情
     */
    @SaCheckPermission("portal:compute:query")
    @GetMapping("/{computeId}")
    public R<PortalComputeVo> getInfo(@PathVariable Long computeId) {
        return R.ok(computeService.queryById(computeId));
    }

    /**
     * 新增算力资源
     */
    @SaCheckPermission("portal:compute:add")
    @Log(title = "算力资源", businessType = BusinessType.INSERT)
    @RepeatSubmit()
    @PostMapping
    public R<Void> add(@Validated(AddGroup.class) @RequestBody PortalComputeBo bo) {
        return computeService.insertByBo(bo) ? R.ok() : R.fail();
    }

    /**
     * 修改算力资源
     */
    @SaCheckPermission("portal:compute:edit")
    @Log(title = "算力资源", businessType = BusinessType.UPDATE)
    @RepeatSubmit()
    @PutMapping
    public R<Void> edit(@Validated(EditGroup.class) @RequestBody PortalComputeBo bo) {
        return computeService.updateByBo(bo) ? R.ok() : R.fail();
    }

    /**
     * 删除算力资源
     */
    @SaCheckPermission("portal:compute:remove")
    @Log(title = "算力资源", businessType = BusinessType.DELETE)
    @DeleteMapping("/{computeIds}")
    public R<Void> remove(@PathVariable Long[] computeIds) {
        return computeService.deleteByIds(Arrays.asList(computeIds)) ? R.ok() : R.fail();
    }

}
