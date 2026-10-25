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
import org.dromara.portal.domain.bo.PortalPromoChannelBo;
import org.dromara.portal.domain.vo.PortalPromoChannelVo;
import org.dromara.portal.service.IPortalPromoService;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.Arrays;

/**
 * AI 办公 - 推广渠道（推广链接与效果统计）
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/portal/promoChannel")
public class PortalPromoChannelController extends BaseController {

    private final IPortalPromoService promoService;

    /**
     * 分页查询渠道（带访问、点击、线索、成交统计）
     */
    @SaCheckPermission("portal:promoChannel:list")
    @GetMapping("/list")
    public R<PageResult<PortalPromoChannelVo>> list(PortalPromoChannelBo bo, PageQuery pageQuery) {
        return R.ok(promoService.queryChannelPage(bo, pageQuery));
    }

    /**
     * 查询渠道详情
     */
    @SaCheckPermission("portal:promoChannel:query")
    @GetMapping("/{channelId}")
    public R<PortalPromoChannelVo> getInfo(@PathVariable Long channelId) {
        return R.ok(promoService.queryChannelById(channelId));
    }

    /**
     * 新增渠道
     */
    @SaCheckPermission("portal:promoChannel:add")
    @Log(title = "推广渠道", businessType = BusinessType.INSERT)
    @RepeatSubmit()
    @PostMapping
    public R<Void> add(@Validated(AddGroup.class) @RequestBody PortalPromoChannelBo bo) {
        return promoService.insertChannel(bo) ? R.ok() : R.fail();
    }

    /**
     * 修改渠道
     */
    @SaCheckPermission("portal:promoChannel:edit")
    @Log(title = "推广渠道", businessType = BusinessType.UPDATE)
    @RepeatSubmit()
    @PutMapping
    public R<Void> edit(@Validated(EditGroup.class) @RequestBody PortalPromoChannelBo bo) {
        return promoService.updateChannel(bo) ? R.ok() : R.fail();
    }

    /**
     * 删除渠道（历史访问记录和线索里的编码保留）
     */
    @SaCheckPermission("portal:promoChannel:remove")
    @Log(title = "推广渠道", businessType = BusinessType.DELETE)
    @DeleteMapping("/{channelIds}")
    public R<Void> remove(@PathVariable Long[] channelIds) {
        return promoService.deleteChannels(Arrays.asList(channelIds)) ? R.ok() : R.fail();
    }

}
