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
import org.dromara.portal.domain.bo.PortalModelBo;
import org.dromara.portal.domain.vo.PortalModelVo;
import org.dromara.portal.service.IPortalModelService;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.Arrays;

/**
 * 门户管理 - 模型广场
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/portal/model")
public class PortalModelController extends BaseController {

    private final IPortalModelService modelService;

    /**
     * 分页查询模型
     */
    @SaCheckPermission("portal:model:list")
    @GetMapping("/list")
    public R<PageResult<PortalModelVo>> list(PortalModelBo bo, PageQuery pageQuery) {
        return R.ok(modelService.queryPageList(bo, pageQuery));
    }

    /**
     * 查询模型详情
     */
    @SaCheckPermission("portal:model:query")
    @GetMapping("/{modelId}")
    public R<PortalModelVo> getInfo(@PathVariable Long modelId) {
        return R.ok(modelService.queryById(modelId));
    }

    /**
     * 新增模型
     */
    @SaCheckPermission("portal:model:add")
    @Log(title = "模型广场", businessType = BusinessType.INSERT)
    @RepeatSubmit()
    @PostMapping
    public R<Void> add(@Validated(AddGroup.class) @RequestBody PortalModelBo bo) {
        return modelService.insertByBo(bo) ? R.ok() : R.fail();
    }

    /**
     * 修改模型
     */
    @SaCheckPermission("portal:model:edit")
    @Log(title = "模型广场", businessType = BusinessType.UPDATE)
    @RepeatSubmit()
    @PutMapping
    public R<Void> edit(@Validated(EditGroup.class) @RequestBody PortalModelBo bo) {
        return modelService.updateByBo(bo) ? R.ok() : R.fail();
    }

    /**
     * 删除模型
     */
    @SaCheckPermission("portal:model:remove")
    @Log(title = "模型广场", businessType = BusinessType.DELETE)
    @DeleteMapping("/{modelIds}")
    public R<Void> remove(@PathVariable Long[] modelIds) {
        return modelService.deleteByIds(Arrays.asList(modelIds)) ? R.ok() : R.fail();
    }

    /**
     * 从 new-api 同步模型
     */
    @SaCheckPermission("portal:model:sync")
    @Log(title = "模型广场", businessType = BusinessType.OTHER)
    @RepeatSubmit()
    @PostMapping("/syncNewApi")
    public R<Void> syncNewApi() {
        return R.ok(modelService.syncFromNewApi());
    }

}
