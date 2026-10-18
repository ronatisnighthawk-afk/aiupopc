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
import org.dromara.portal.domain.bo.PortalNewsBo;
import org.dromara.portal.domain.vo.PortalNewsVo;
import org.dromara.portal.service.IPortalNewsService;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.Arrays;

/**
 * 门户管理 - 资讯
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/portal/news")
public class PortalNewsController extends BaseController {

    private final IPortalNewsService newsService;

    /**
     * 分页查询资讯
     */
    @SaCheckPermission("portal:news:list")
    @GetMapping("/list")
    public R<PageResult<PortalNewsVo>> list(PortalNewsBo bo, PageQuery pageQuery) {
        return R.ok(newsService.queryPageList(bo, pageQuery));
    }

    /**
     * 查询资讯详情
     */
    @SaCheckPermission("portal:news:query")
    @GetMapping("/{newsId}")
    public R<PortalNewsVo> getInfo(@PathVariable Long newsId) {
        return R.ok(newsService.queryById(newsId));
    }

    /**
     * 新增资讯
     */
    @SaCheckPermission("portal:news:add")
    @Log(title = "门户资讯", businessType = BusinessType.INSERT)
    @RepeatSubmit()
    @PostMapping
    public R<Void> add(@Validated(AddGroup.class) @RequestBody PortalNewsBo bo) {
        return newsService.insertByBo(bo) ? R.ok() : R.fail();
    }

    /**
     * 修改资讯
     */
    @SaCheckPermission("portal:news:edit")
    @Log(title = "门户资讯", businessType = BusinessType.UPDATE)
    @RepeatSubmit()
    @PutMapping
    public R<Void> edit(@Validated(EditGroup.class) @RequestBody PortalNewsBo bo) {
        return newsService.updateByBo(bo) ? R.ok() : R.fail();
    }

    /**
     * 删除资讯
     */
    @SaCheckPermission("portal:news:remove")
    @Log(title = "门户资讯", businessType = BusinessType.DELETE)
    @DeleteMapping("/{newsIds}")
    public R<Void> remove(@PathVariable Long[] newsIds) {
        return newsService.deleteByIds(Arrays.asList(newsIds)) ? R.ok() : R.fail();
    }

}
