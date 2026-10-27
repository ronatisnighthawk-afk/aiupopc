package org.dromara.portal.controller;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dromara.common.core.domain.PageResult;
import org.dromara.common.core.domain.R;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.satoken.utils.LoginHelper;
import org.dromara.common.web.core.BaseController;
import org.dromara.portal.domain.vo.PortalMessageVo;
import org.dromara.portal.platform.PlatformClient;
import org.dromara.portal.service.impl.PortalCentralAuthService;
import org.dromara.portal.service.impl.PortalMessageService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import tools.jackson.core.type.TypeReference;

import java.util.HashMap;
import java.util.Map;

/**
 * 我的消息（站内通知）：审核结果、申请进度、券到账 / 快到期 / 作废。消息只在公共 AI 平台，
 * 园区版、校园版门户只取未读数显示在铃铛上，点开跳到 AI 平台「我的 → 消息」。
 */
@Slf4j
@RequiredArgsConstructor
@RestController
@RequestMapping("/portal/user/message")
public class PortalMessageController extends BaseController {

    private final PlatformClient platform;
    private final PortalCentralAuthService centralAuth;
    private final PortalMessageService messageService;

    /**
     * 我的消息，新的在前
     *
     * @param category apply 申请进度 / wallet 钱包与券，空为全部
     * @param unread   true 只看未读
     */
    @GetMapping("/list")
    public R<PageResult<PortalMessageVo>> list(String category, Boolean unread, PageQuery pageQuery) {
        requirePlatform();
        return R.ok(messageService.myMessages(LoginHelper.getUserId(), category, Boolean.TRUE.equals(unread), pageQuery));
    }

    /**
     * 未读数（顶栏铃铛）。门户向平台取统一认证关联的平台用户的未读数，取不到时按 0 显示
     */
    @GetMapping("/unread")
    public R<Map<String, Object>> unread() {
        Map<String, Object> data = new HashMap<>();
        if (!platform.isRemote()) {
            data.put("count", messageService.unreadCount(LoginHelper.getUserId()));
            return R.ok(data);
        }
        long count = 0;
        Long platformUserId = centralAuth.platformUserIdOf(LoginHelper.getUserId());
        if (platformUserId != null) {
            try {
                Map<String, Object> remote = platform.get("/portal/internal/message/unread", Map.of("platformUserId", platformUserId),
                    new TypeReference<Map<String, Object>>() {
                    });
                Object n = remote == null ? null : remote.get("count");
                count = n instanceof Number num ? num.longValue() : 0;
            } catch (Exception e) {
                log.debug("取平台未读消息数失败：{}", e.getMessage());
            }
        }
        data.put("count", count);
        return R.ok(data);
    }

    /**
     * 标一条已读
     */
    @PutMapping("/{messageId}/read")
    public R<Void> read(@PathVariable Long messageId) {
        requirePlatform();
        messageService.markRead(LoginHelper.getUserId(), messageId);
        return R.ok();
    }

    /**
     * 全部标为已读
     */
    @PutMapping("/read-all")
    public R<Integer> readAll() {
        requirePlatform();
        return R.ok(messageService.markAllRead(LoginHelper.getUserId()));
    }

    private void requirePlatform() {
        if (platform.isRemote()) {
            throw new ServiceException("消息在 AIupOPC AI 平台「我的 → 消息」统一查看");
        }
    }

}
