package org.dromara.portal.controller;

import cn.dev33.satoken.annotation.SaIgnore;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.extern.slf4j.Slf4j;
import org.dromara.common.core.constant.HttpStatus;
import org.dromara.common.core.domain.PageResult;
import org.dromara.common.core.domain.R;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.ServletUtils;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.common.core.validate.AddGroup;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.web.core.BaseController;
import org.dromara.portal.domain.bo.PortalComputeApplyBo;
import org.dromara.portal.domain.bo.PortalOfficeLeadBo;
import org.dromara.portal.domain.vo.PortalComputeApplyVo;
import org.dromara.portal.domain.vo.PortalOfficeLeadVo;
import org.dromara.portal.domain.vo.PortalRedeemCodeVo;
import org.dromara.portal.mapper.PortalNewapiAccountMapper;
import org.dromara.portal.platform.PlatformClient;
import org.dromara.portal.service.IPortalComputeApplyService;
import org.dromara.portal.service.IPortalOfficeLeadService;
import org.dromara.portal.service.IPortalRedeemService;
import org.dromara.portal.service.impl.PortalNewapiAccountService;
import org.dromara.portal.service.impl.PortalSsoTicketService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/**
 * 公共 AI 平台的内部接口：园区版、校园版门户后端在服务器之间调用（不经过门户登录）。
 * <p>
 * AI 办公咨询线索、算力申请和兑换码统一由平台管理，两版门户的用户在各自门户提交，由门户后端带上该用户在本版本的 ID 转到这里
 * （见 {@link PlatformClient}）。调用方用请求头 X-Platform-Client / X-Platform-Secret 认证，
 * 密钥配在 portal.platform.client-secrets（形如 park=密钥,edu=密钥）；前台和运营后台的 nginx 都不对外转发 /portal/internal/。
 */
@SaIgnore
@Slf4j
@Validated
@RestController
@RequestMapping("/portal/internal")
public class PortalPlatformInternalController extends BaseController {

    private final Map<String, String> clientSecrets;
    private final IPortalOfficeLeadService leadService;
    private final IPortalComputeApplyService computeApplyService;
    private final IPortalRedeemService redeemService;
    private final PortalSsoTicketService ticketService;
    private final PortalNewapiAccountService accountService;
    private final PortalNewapiAccountMapper accountMapper;

    public PortalPlatformInternalController(@Value("${portal.platform.client-secrets:}") String clientSecrets,
                                            IPortalOfficeLeadService leadService,
                                            IPortalComputeApplyService computeApplyService,
                                            IPortalRedeemService redeemService,
                                            PortalSsoTicketService ticketService,
                                            PortalNewapiAccountService accountService,
                                            PortalNewapiAccountMapper accountMapper) {
        this.clientSecrets = parseSecrets(clientSecrets);
        this.leadService = leadService;
        this.computeApplyService = computeApplyService;
        this.redeemService = redeemService;
        this.ticketService = ticketService;
        this.accountService = accountService;
        this.accountMapper = accountMapper;
    }

    /**
     * 统一认证：门户用平台签给它的一次性票据换平台用户（票据去向必须是调用方自己）
     */
    @PostMapping("/sso/exchange")
    public R<Map<String, Object>> exchangeTicket(@RequestBody Map<String, String> body) {
        String source = caller();
        PortalSsoTicketService.Ticket ticket = ticketService.consume(body == null ? null : body.get("ticket"));
        if (ticket == null || !source.equals(ticket.target())) {
            return R.fail("登录票据已过期，请重新登录");
        }
        Map<String, Object> brief = accountMapper.selectUserBrief(ticket.userId());
        if (brief == null) {
            return R.fail("账号不存在或已停用");
        }
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("platformUserId", String.valueOf(ticket.userId()));
        data.put("userName", brief.get("userName"));
        data.put("nickName", Objects.toString(brief.get("nickName"), Objects.toString(brief.get("userName"), "")));
        data.put("phone", Objects.toString(brief.get("phoneNumber"), ""));
        return R.ok(data);
    }

    /**
     * 统一认证：平台用户的模型 API 账号（没开通的当场开通），门户用它显示余额、发令牌、充值
     */
    @GetMapping("/account")
    public R<Map<String, Object>> account(@NotNull Long platformUserId) {
        caller();
        if (accountMapper.selectUserBrief(platformUserId) == null) {
            return R.fail("账号不存在或已停用");
        }
        PortalNewapiAccountService.Account account = accountService.ensure(platformUserId);
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("newapiUserId", String.valueOf(account.newapiUserId()));
        data.put("username", account.username());
        data.put("tokenKey", account.tokenKey());
        return R.ok(data);
    }

    /**
     * 收下其他版本门户转来的试用或采购咨询
     */
    @PostMapping("/office/lead")
    public R<Void> submitLead(@NotNull Long extUserId, @Size(max = 100) String sourceHost,
                              @Validated(AddGroup.class) @RequestBody PortalOfficeLeadBo bo) {
        String source = caller();
        return leadService.submitExternal(source, extUserId, sourceHost, bo) ? R.ok() : R.fail("提交失败");
    }

    /**
     * 其他版本门户用户的咨询记录
     */
    @GetMapping("/office/lead/list")
    public R<PageResult<PortalOfficeLeadVo>> leads(@NotNull Long extUserId, PageQuery pageQuery) {
        return R.ok(leadService.queryExternalPage(caller(), extUserId, pageQuery));
    }

    /**
     * 收下其他版本门户转来的算力申请
     */
    @PostMapping("/compute/apply")
    public R<Void> submitComputeApply(@NotNull Long extUserId, @Size(max = 100) String sourceHost,
                                      @Validated(AddGroup.class) @RequestBody PortalComputeApplyBo bo) {
        String source = caller();
        return computeApplyService.submitExternal(source, extUserId, sourceHost, bo) ? R.ok() : R.fail("提交失败");
    }

    /**
     * 其他版本门户用户的算力申请
     */
    @GetMapping("/compute/apply/list")
    public R<PageResult<PortalComputeApplyVo>> computeApplies(@NotNull Long extUserId, PageQuery pageQuery) {
        return R.ok(computeApplyService.queryExternalPage(caller(), extUserId, pageQuery));
    }

    /**
     * 其他版本门户用户取消自己待审核的算力申请
     */
    @PostMapping("/compute/apply/{applyId}/cancel")
    public R<Void> cancelComputeApply(@PathVariable Long applyId, @NotNull Long extUserId) {
        String source = caller();
        return computeApplyService.cancelExternal(source, extUserId, applyId) ? R.ok() : R.fail();
    }

    /**
     * 其他版本门户的用户兑换：额度充进该用户在 Token 超市的账号
     */
    @PostMapping("/redeem")
    public R<Map<String, Object>> redeem(@Validated @RequestBody RedeemBody body) {
        String source = caller();
        return R.ok("兑换成功", redeemService.redeemExternal(source, body.extUserId(), body.userName(), body.newapiUserId(), body.code()));
    }

    /**
     * 其他版本门户用户的兑换记录
     */
    @GetMapping("/redeem/list")
    public R<PageResult<PortalRedeemCodeVo>> redeems(@NotNull Long extUserId, PageQuery pageQuery) {
        return R.ok(redeemService.queryExternalPage(caller(), extUserId, pageQuery));
    }

    /**
     * 核对调用方，返回它的名称（park / edu）
     */
    private String caller() {
        HttpServletRequest request = ServletUtils.getRequest();
        String client = request == null ? null : request.getHeader(PlatformClient.CLIENT_HEADER);
        String secret = request == null ? null : request.getHeader(PlatformClient.SECRET_HEADER);
        String expected = client == null ? null : clientSecrets.get(client);
        if (expected == null || secret == null
            || !MessageDigest.isEqual(expected.getBytes(StandardCharsets.UTF_8), secret.getBytes(StandardCharsets.UTF_8))) {
            log.warn("拒绝了未授权的平台内部接口调用：client={}", client);
            throw new ServiceException("未授权的调用方", HttpStatus.FORBIDDEN);
        }
        return client;
    }

    private static Map<String, String> parseSecrets(String spec) {
        Map<String, String> out = new HashMap<>();
        for (String item : StringUtils.split(StringUtils.trimToEmpty(spec), ",")) {
            String[] pair = item.trim().split("=", 2);
            if (pair.length == 2 && StringUtils.isNotBlank(pair[0]) && StringUtils.isNotBlank(pair[1])) {
                out.put(pair[0].trim(), pair[1].trim());
            }
        }
        return out;
    }

    /**
     * 兑换参数
     *
     * @param code         兑换码，大小写、空格和短横线都可以
     * @param extUserId    来源版本里的用户ID
     * @param userName     账号名称快照（运营后台展示用）
     * @param newapiUserId 该用户在 Token 超市的账号ID
     */
    public record RedeemBody(@NotBlank(message = "请输入兑换码") @Size(max = 40, message = "兑换码格式不正确") String code,
                             @NotNull Long extUserId,
                             @Size(max = 100) String userName,
                             @NotNull Long newapiUserId) {
    }

}
