package org.dromara.portal.controller.admin;

import cn.dev33.satoken.annotation.SaCheckPermission;
import jakarta.validation.constraints.NotBlank;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.PageResult;
import org.dromara.common.core.domain.R;
import org.dromara.common.log.annotation.Log;
import org.dromara.common.log.enums.BusinessType;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.redis.annotation.RepeatSubmit;
import org.dromara.common.satoken.utils.LoginHelper;
import org.dromara.common.web.core.BaseController;
import org.dromara.portal.domain.PortalSmsLog;
import org.dromara.portal.domain.vo.PortalMessageVo;
import org.dromara.portal.domain.vo.PortalSmsLogVo;
import org.dromara.portal.service.impl.PortalMessageService;
import org.dromara.portal.service.impl.PortalNotifySmsService;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * 消息通知（公共 AI 平台运营后台）：发出去的站内消息、通知短信的发送记录（含空跑），以及模板批下来后的测试短信
 */
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/portal/notify")
public class PortalNotifyController extends BaseController {

    private final PortalMessageService messageService;
    private final PortalNotifySmsService smsService;

    /**
     * 站内消息
     */
    @SaCheckPermission("portal:notify:list")
    @GetMapping("/message/list")
    public R<PageResult<PortalMessageVo>> messages(String phone, String event, String readFlag, PageQuery pageQuery) {
        return R.ok(messageService.queryMessages(phone, event, readFlag, pageQuery));
    }

    /**
     * 通知短信发送记录
     */
    @SaCheckPermission("portal:notify:list")
    @GetMapping("/sms/list")
    public R<PageResult<PortalSmsLogVo>> sms(String phone, String status, String event, PageQuery pageQuery) {
        return R.ok(messageService.querySms(phone, status, event, pageQuery));
    }

    /**
     * 短信现在是空跑还是真实发送、模板号、哪些审核结果发短信
     */
    @SaCheckPermission("portal:notify:list")
    @GetMapping("/sms/config")
    public R<Map<String, Object>> smsConfig() {
        return R.ok(smsService.config());
    }

    /**
     * 发一条测试短信（审核结果模板，变量填「算力申请」）：模板批下来后用自己的手机号实测
     */
    @SaCheckPermission("portal:notify:test")
    @Log(title = "通知短信", businessType = BusinessType.OTHER)
    @RepeatSubmit(interval = 10000)
    @PostMapping("/sms/test")
    public R<PortalSmsLog> smsTest(@Validated @RequestBody TestBody body) {
        return R.ok(smsService.sendTest(LoginHelper.getUserId(), body.phone(), body.templateKey()));
    }

    /**
     * @param phone       手机号
     * @param templateKey approved 审核通过 / rejected 审核未通过
     */
    public record TestBody(@NotBlank(message = "请填写手机号") String phone, @NotBlank(message = "请选择模板") String templateKey) {
    }

}
