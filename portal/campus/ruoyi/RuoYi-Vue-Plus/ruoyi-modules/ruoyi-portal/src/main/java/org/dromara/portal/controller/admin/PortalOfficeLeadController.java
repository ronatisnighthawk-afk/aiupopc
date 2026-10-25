package org.dromara.portal.controller.admin;

import cn.dev33.satoken.annotation.SaCheckPermission;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.PageResult;
import org.dromara.common.core.domain.R;
import org.dromara.common.log.annotation.Log;
import org.dromara.common.log.enums.BusinessType;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.redis.annotation.RepeatSubmit;
import org.dromara.common.web.core.BaseController;
import org.dromara.portal.domain.bo.PortalOfficeLeadBo;
import org.dromara.portal.domain.vo.PortalOfficeLeadVo;
import org.dromara.portal.service.IPortalOfficeLeadService;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.Arrays;

/**
 * AI 办公 - 咨询线索池
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/portal/officeLead")
public class PortalOfficeLeadController extends BaseController {

    private final IPortalOfficeLeadService leadService;

    /**
     * 分页查询线索
     */
    @SaCheckPermission("portal:officeLead:list")
    @GetMapping("/list")
    public R<PageResult<PortalOfficeLeadVo>> list(PortalOfficeLeadBo bo, PageQuery pageQuery) {
        return R.ok(leadService.queryPageList(bo, pageQuery));
    }

    /**
     * 查询线索详情
     */
    @SaCheckPermission("portal:officeLead:query")
    @GetMapping("/{leadId}")
    public R<PortalOfficeLeadVo> getInfo(@PathVariable Long leadId) {
        return R.ok(leadService.queryById(leadId));
    }

    /**
     * 跟进线索
     */
    @SaCheckPermission("portal:officeLead:follow")
    @Log(title = "AI 办公线索", businessType = BusinessType.UPDATE)
    @RepeatSubmit()
    @PutMapping("/follow")
    public R<Void> follow(@Validated @RequestBody FollowBody body) {
        return leadService.follow(body.leadId(), body.status(), body.note()) ? R.ok() : R.fail();
    }

    /**
     * 删除线索
     */
    @SaCheckPermission("portal:officeLead:remove")
    @Log(title = "AI 办公线索", businessType = BusinessType.DELETE)
    @DeleteMapping("/{leadIds}")
    public R<Void> remove(@PathVariable Long[] leadIds) {
        return leadService.deleteByIds(Arrays.asList(leadIds)) ? R.ok() : R.fail();
    }

    /**
     * 跟进参数
     *
     * @param leadId 线索ID
     * @param status 状态（0新线索 1跟进中 2已试用 3已成交 4无效）
     * @param note   本次跟进说明，追加到跟进记录
     */
    public record FollowBody(@NotNull(message = "线索ID不能为空") Long leadId,
                             @NotBlank(message = "请选择状态") String status,
                             @Size(max = 500, message = "跟进说明不能超过{max}个字符") String note) {
    }

}
