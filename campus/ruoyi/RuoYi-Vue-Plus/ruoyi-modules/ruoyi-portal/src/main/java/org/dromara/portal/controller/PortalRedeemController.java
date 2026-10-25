package org.dromara.portal.controller;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.PageResult;
import org.dromara.common.core.domain.R;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.redis.annotation.RateLimiter;
import org.dromara.common.redis.enums.LimitType;
import org.dromara.common.satoken.utils.LoginHelper;
import org.dromara.common.web.core.BaseController;
import org.dromara.portal.domain.vo.PortalRedeemCodeVo;
import org.dromara.portal.service.IPortalRedeemService;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * 门户用户兑换码充值（需要登录）：金额充进自己的 Token 账号
 */
@Validated
@RequiredArgsConstructor
@RestController
public class PortalRedeemController extends BaseController {

    private final IPortalRedeemService redeemService;

    /**
     * 兑换（每个 IP 每分钟最多 10 次，防止乱试）
     */
    @RateLimiter(time = 60, count = 10, limitType = LimitType.IP, message = "操作太频繁，请一分钟后再试")
    @PostMapping("/portal/user/redeem")
    public R<Map<String, Object>> redeem(@Validated @RequestBody RedeemBody body) {
        return R.ok("兑换成功", redeemService.redeem(LoginHelper.getUserId(), body.code()));
    }

    /**
     * 我的兑换记录
     */
    @GetMapping("/portal/user/redeem/list")
    public R<PageResult<PortalRedeemCodeVo>> myRedeems(PageQuery pageQuery) {
        return R.ok(redeemService.queryMyPage(LoginHelper.getUserId(), pageQuery));
    }

    /**
     * 兑换参数
     *
     * @param code 兑换码，大小写、空格和短横线都可以
     */
    public record RedeemBody(@NotBlank(message = "请输入兑换码") @Size(max = 40, message = "兑换码格式不正确") String code) {
    }

}
