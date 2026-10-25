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
import org.dromara.portal.domain.bo.PortalOfficeProductBo;
import org.dromara.portal.domain.vo.PortalOfficeProductVo;
import org.dromara.portal.service.IPortalOfficeProductService;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.Arrays;

/**
 * AI 办公 - 产品管理
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/portal/officeProduct")
public class PortalOfficeProductController extends BaseController {

    private final IPortalOfficeProductService productService;

    /**
     * 分页查询产品（带点击次数和线索数）
     */
    @SaCheckPermission("portal:officeProduct:list")
    @GetMapping("/list")
    public R<PageResult<PortalOfficeProductVo>> list(PortalOfficeProductBo bo, PageQuery pageQuery) {
        return R.ok(productService.queryPageList(bo, pageQuery));
    }

    /**
     * 查询产品详情
     */
    @SaCheckPermission("portal:officeProduct:query")
    @GetMapping("/{productId}")
    public R<PortalOfficeProductVo> getInfo(@PathVariable Long productId) {
        return R.ok(productService.queryById(productId));
    }

    /**
     * 新增产品
     */
    @SaCheckPermission("portal:officeProduct:add")
    @Log(title = "AI 办公产品", businessType = BusinessType.INSERT)
    @RepeatSubmit()
    @PostMapping
    public R<Void> add(@Validated(AddGroup.class) @RequestBody PortalOfficeProductBo bo) {
        return productService.insertByBo(bo) ? R.ok() : R.fail();
    }

    /**
     * 修改产品
     */
    @SaCheckPermission("portal:officeProduct:edit")
    @Log(title = "AI 办公产品", businessType = BusinessType.UPDATE)
    @RepeatSubmit()
    @PutMapping
    public R<Void> edit(@Validated(EditGroup.class) @RequestBody PortalOfficeProductBo bo) {
        return productService.updateByBo(bo) ? R.ok() : R.fail();
    }

    /**
     * 删除产品（已有线索保留产品名称快照）
     */
    @SaCheckPermission("portal:officeProduct:remove")
    @Log(title = "AI 办公产品", businessType = BusinessType.DELETE)
    @DeleteMapping("/{productIds}")
    public R<Void> remove(@PathVariable Long[] productIds) {
        return productService.deleteByIds(Arrays.asList(productIds)) ? R.ok() : R.fail();
    }

}
