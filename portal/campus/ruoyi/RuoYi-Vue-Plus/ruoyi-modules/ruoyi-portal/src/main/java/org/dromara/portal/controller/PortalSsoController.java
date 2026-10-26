package org.dromara.portal.controller;

import cn.dev33.satoken.annotation.SaIgnore;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.R;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.common.satoken.utils.LoginHelper;
import org.dromara.common.web.core.BaseController;
import org.dromara.portal.mapper.PortalNewapiAccountMapper;
import org.dromara.portal.service.IPortalStudentAuthService;
import org.dromara.portal.service.IPortalWorkService;
import org.dromara.portal.service.impl.PortalCentralAuthService;
import org.dromara.portal.service.impl.PortalNewapiAccountService;
import org.dromara.portal.service.impl.PortalNewapiAccountService.Account;
import org.dromara.portal.service.impl.PortalSsoTicketService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * 单点登录与 AI 账号
 * <p>
 * 校园社区账号是统一身份：子系统（AIGC 创作台）把用户带回门户登录，门户签发一次性票据，
 * 子系统在服务端用票据（加共享密钥）换取用户信息和该用户的 Token 平台令牌。
 */
@RequiredArgsConstructor
@RestController
public class PortalSsoController extends BaseController {

    private final PortalNewapiAccountService accountService;
    private final PortalNewapiAccountMapper accountMapper;
    private final PortalSsoTicketService ticketService;
    private final PortalCentralAuthService centralAuth;
    private final IPortalStudentAuthService studentAuthService;
    private final IPortalWorkService workService;

    @Value("${portal.sso.secret:}")
    private String ssoSecret;

    /**
     * 签发一次性登录票据（2 分钟内有效，只能用一次）。
     * 不带 target 的给 AIGC 创作台；公共 AI 平台还给园区版、校园版门户签票据（target=park / edu，统一认证）
     */
    @PostMapping("/portal/user/sso/ticket")
    public R<Map<String, String>> ticket(@RequestParam(required = false) String target) {
        if (StringUtils.isBlank(target)) {
            if (StringUtils.isBlank(ssoSecret)) {
                return R.fail("单点登录未配置");
            }
            return R.ok(Map.of("ticket", ticketService.issue(LoginHelper.getUserId(), null)));
        }
        // 只有账号中心（公共 AI 平台）给门户签票据
        if (!centralAuth.isCenter() || !target.matches("^[a-z]{2,16}$")) {
            return R.fail("要进入的站点不存在");
        }
        return R.ok(Map.of("ticket", ticketService.issue(LoginHelper.getUserId(), target)));
    }

    /**
     * 子系统用票据换取用户信息（服务端调用，必须带共享密钥）
     */
    @SaIgnore
    @PostMapping("/portal/open/sso/exchange")
    public R<Map<String, Object>> exchange(@RequestHeader(value = "X-Sso-Secret", required = false) String secret,
                                           @RequestBody Map<String, String> body) {
        if (!secretOk(secret)) {
            return R.fail("无权调用");
        }
        // 取出即删除（原子操作），同一张票据并发换取也只有一次成功；签给门户的票据不能拿来进 AIGC
        PortalSsoTicketService.Ticket ticket = ticketService.consume(body == null ? null : body.get("ticket"));
        if (ticket == null || ticket.target() != null) {
            return R.fail("登录票据已过期，请重新进入");
        }
        Long userId = ticket.userId();
        Map<String, Object> brief = accountMapper.selectUserBrief(userId);
        if (brief == null) {
            return R.fail("账号不存在或已停用");
        }
        Account account = accountService.ensure(userId);
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("userId", String.valueOf(userId));
        // 统一用户 ID（平台用户 ID）：AIGC 按它识别同一个人，三个入口看到同一批作品；没有关联的老账号不带
        Long unifiedUserId = centralAuth.unifiedUserIdOf(userId);
        if (unifiedUserId != null) {
            data.put("platformUserId", String.valueOf(unifiedUserId));
        }
        data.put("userName", brief.get("userName"));
        data.put("nickName", Objects.toString(brief.get("nickName"), Objects.toString(brief.get("userName"), "")));
        // 校园版：通过学生认证的同学在子系统里显示为「已认证学生」
        data.put("settled", studentAuthService.isVerified(userId));
        data.put("admin", LoginHelper.isSuperAdmin(userId));
        data.put("newapiUserId", account.newapiUserId());
        data.put("newapiUsername", account.username());
        data.put("tokenKey", account.tokenKey());
        return R.ok(data);
    }

    /**
     * 子系统查询用户余额（服务端调用，必须带共享密钥）
     */
    @SaIgnore
    @PostMapping("/portal/open/sso/balance")
    public R<Map<String, Object>> balance(@RequestHeader(value = "X-Sso-Secret", required = false) String secret,
                                          @RequestBody Map<String, String> body) {
        if (!secretOk(secret)) {
            return R.fail("无权调用");
        }
        Long userId = parseUserId(body);
        if (userId == null) {
            return R.fail("用户不存在");
        }
        return R.ok(accountService.balance(accountService.ensure(userId)));
    }

    /**
     * 子系统查询用户消耗记录（服务端调用，必须带共享密钥）
     */
    @SaIgnore
    @PostMapping("/portal/open/sso/logs")
    public R<List<Map<String, Object>>> logs(@RequestHeader(value = "X-Sso-Secret", required = false) String secret,
                                             @RequestBody Map<String, String> body) {
        if (!secretOk(secret)) {
            return R.fail("无权调用");
        }
        Long userId = parseUserId(body);
        if (userId == null) {
            return R.fail("用户不存在");
        }
        int page = parseInt(body.get("page"), 1);
        int size = parseInt(body.get("size"), 20);
        return R.ok(accountService.consumeLogs(accountService.ensure(userId), Math.max(page, 1), Math.min(Math.max(size, 1), 50)));
    }

    /**
     * AIGC 发布到本门户作品展厅前，先确认作者在本门户有账号（统一认证的用户按平台用户找；老账号按本门户用户ID）
     */
    @SaIgnore
    @PostMapping("/portal/open/sso/member")
    public R<Map<String, Object>> member(@RequestHeader(value = "X-Sso-Secret", required = false) String secret,
                                         @RequestBody Map<String, String> body) {
        if (!secretOk(secret)) {
            return R.fail("无权调用");
        }
        Long userId = resolveAuthor(body);
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("member", userId != null);
        data.put("userId", userId == null ? null : String.valueOf(userId));
        return R.ok(data);
    }

    /**
     * AIGC 创作平台审核通过的作品同步进本门户的作品展厅（action=publish），作者撤回或平台撤下时下架（action=withdraw）
     */
    @SaIgnore
    @PostMapping("/portal/open/sso/work")
    public R<Map<String, Object>> syncWork(@RequestHeader(value = "X-Sso-Secret", required = false) String secret,
                                           @RequestBody Map<String, String> body) {
        if (!secretOk(secret)) {
            return R.fail("无权调用");
        }
        String action = StringUtils.blankToDefault(body.get("action"), "publish");
        Long authorId = resolveAuthor(body);
        if (authorId == null && !"withdraw".equals(action)) {
            return R.fail("作者在本社区还没有账号，请先登录一次社区门户再发布");
        }
        Long workId = workService.syncAigcWork(authorId, new IPortalWorkService.AigcWork(body.get("jobId"), action, body.get("title"),
            body.get("prompt"), body.get("modeLabel"), body.get("pageUrl"), body.get("coverUrl"), body.get("mediaUrl"), body.get("note")));
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("workId", workId == null ? null : String.valueOf(workId));
        return R.ok(data);
    }

    /**
     * 作者在本门户的用户ID：统一认证的用户按平台用户ID找关联的本地账号；没有关联平台的老账号直接用本门户用户ID
     */
    private Long resolveAuthor(Map<String, String> body) {
        String platformUserId = body == null ? null : body.get("platformUserId");
        if (platformUserId != null && platformUserId.matches("^[0-9]{1,20}$")) {
            Long pid = Long.valueOf(platformUserId);
            return centralAuth.isCenter() ? (accountMapper.selectUserBrief(pid) == null ? null : pid) : centralAuth.localUserIdOf(pid);
        }
        return parseUserId(body);
    }

    private boolean secretOk(String secret) {
        return StringUtils.isNotBlank(ssoSecret) && secret != null
            && MessageDigest.isEqual(ssoSecret.getBytes(StandardCharsets.UTF_8), secret.getBytes(StandardCharsets.UTF_8));
    }

    private Long parseUserId(Map<String, String> body) {
        String raw = body == null ? null : body.get("userId");
        if (raw == null || !raw.matches("^[0-9]{1,20}$")) {
            return null;
        }
        Long userId = Long.valueOf(raw);
        return accountMapper.selectUserBrief(userId) == null ? null : userId;
    }

    private static int parseInt(String raw, int fallback) {
        try {
            return raw == null ? fallback : Integer.parseInt(raw);
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    /**
     * 我的 Token 平台账号：令牌（脱敏）与余额。第一次访问时自动开通。
     */
    @GetMapping("/portal/user/token")
    public R<Map<String, Object>> myToken() {
        Account account = accountService.ensure(LoginHelper.getUserId());
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("username", account.username());
        data.put("keyMasked", PortalNewapiAccountService.mask(account.tokenKey()));
        data.putAll(accountService.balance(account));
        return R.ok(data);
    }

    /**
     * 完整令牌（用户点「复制」时才返回）
     */
    @PostMapping("/portal/user/token/key")
    public R<Map<String, String>> myTokenKey() {
        Account account = accountService.ensure(LoginHelper.getUserId());
        return R.ok(Map.of("key", account.tokenKey()));
    }

    /**
     * 最近的消耗记录
     */
    @GetMapping("/portal/user/token/logs")
    public R<List<Map<String, Object>>> myTokenLogs(@RequestParam(defaultValue = "1") int page,
                                                    @RequestParam(defaultValue = "20") int size) {
        Account account = accountService.ensure(LoginHelper.getUserId());
        return R.ok(accountService.consumeLogs(account, Math.max(page, 1), Math.min(Math.max(size, 1), 50)));
    }

}
