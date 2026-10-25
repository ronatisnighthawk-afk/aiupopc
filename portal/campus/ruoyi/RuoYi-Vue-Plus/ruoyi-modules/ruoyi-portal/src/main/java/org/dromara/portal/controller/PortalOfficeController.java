package org.dromara.portal.controller;

import cn.dev33.satoken.annotation.SaIgnore;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.PageResult;
import org.dromara.common.core.domain.R;
import org.dromara.common.core.validate.AddGroup;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.redis.annotation.RateLimiter;
import org.dromara.common.redis.annotation.RepeatSubmit;
import org.dromara.common.redis.enums.LimitType;
import org.dromara.common.satoken.utils.LoginHelper;
import org.dromara.common.web.core.BaseController;
import org.dromara.portal.domain.bo.PortalOfficeLeadBo;
import org.dromara.portal.domain.vo.PortalOfficeLeadVo;
import org.dromara.portal.domain.vo.PortalOfficeProductVo;
import org.dromara.portal.service.IPortalOfficeLeadService;
import org.dromara.portal.service.IPortalOfficeProductService;
import org.dromara.portal.service.IPortalPromoService;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.util.List;

/**
 * 门户 AI 办公专区：产品浏览与推广记录（无需登录），试用 / 采购咨询（需要登录）
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/portal")
public class PortalOfficeController extends BaseController {

    private final IPortalOfficeProductService productService;
    private final IPortalOfficeLeadService leadService;
    private final IPortalPromoService promoService;

    /**
     * 已上架产品
     */
    @SaIgnore
    @GetMapping("/open/office/list")
    public R<List<PortalOfficeProductVo>> list(String category, String keyword) {
        return R.ok(productService.queryOnShelfList(category, keyword));
    }

    /**
     * 产品详情
     */
    @SaIgnore
    @GetMapping("/open/office/{productId}")
    public R<PortalOfficeProductVo> detail(@PathVariable Long productId) {
        PortalOfficeProductVo vo = productService.queryOnShelfById(productId);
        return vo == null ? R.fail("产品不存在或已下架") : R.ok(vo);
    }

    /**
     * 「了解产品」：记录点击（带推广渠道）后跳转到渠道推广链接或官网；没有链接时回到门户产品页
     */
    @SaIgnore
    @GetMapping("/open/office/go/{productId}")
    public void go(@PathVariable Long productId, @RequestParam(required = false) String ref,
                   HttpServletResponse response) throws IOException {
        String target = promoService.recordClick(productId, ref);
        response.sendRedirect(target != null ? target : "/office/" + productId);
    }

    /**
     * 经推广链接进入门户时记录一次访问（门户每个会话每个编码只报一次）
     */
    @SaIgnore
    @RateLimiter(time = 60, count = 30, limitType = LimitType.IP)
    @PostMapping("/open/office/visit")
    public R<Void> visit(@Validated @RequestBody VisitBody body) {
        promoService.recordVisit(body.refCode(), body.page());
        return R.ok();
    }

    /**
     * 提交试用或采购咨询
     */
    @RepeatSubmit()
    @PostMapping("/user/office/lead")
    public R<Void> submitLead(@Validated(AddGroup.class) @RequestBody PortalOfficeLeadBo bo) {
        return leadService.submit(bo) ? R.ok("提交成功，我们会尽快与你联系") : R.fail("提交失败");
    }

    /**
     * 我的咨询
     */
    @GetMapping("/user/office/lead/list")
    public R<PageResult<PortalOfficeLeadVo>> myLeads(PageQuery pageQuery) {
        return R.ok(leadService.queryMyPage(LoginHelper.getUserId(), pageQuery));
    }

    /**
     * 访问记录参数
     *
     * @param refCode 推广渠道编码
     * @param page    进入的页面
     */
    public record VisitBody(@Size(max = 32) String refCode, @Size(max = 255) String page) {
    }

}
