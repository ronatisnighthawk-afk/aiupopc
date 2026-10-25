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
import org.dromara.portal.domain.bo.PortalOfficeLeadBo;
import org.dromara.portal.domain.vo.PortalOfficeLeadVo;
import org.dromara.portal.domain.vo.PortalRedeemCodeVo;
import org.dromara.portal.platform.PlatformClient;
import org.dromara.portal.service.IPortalOfficeLeadService;
import org.dromara.portal.service.IPortalRedeemService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HashMap;
import java.util.Map;

/**
 * 公共 AI 平台的内部接口：园区版、校园版门户后端在服务器之间调用（不经过门户登录）。
 * <p>
 * AI 办公咨询线索和兑换码统一由平台管理，两版门户的用户在各自门户提交，由门户后端带上该用户在本版本的 ID 转到这里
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
    private final IPortalRedeemService redeemService;

    public PortalPlatformInternalController(@Value("${portal.platform.client-secrets:}") String clientSecrets,
                                            IPortalOfficeLeadService leadService,
                                            IPortalRedeemService redeemService) {
        this.clientSecrets = parseSecrets(clientSecrets);
        this.leadService = leadService;
        this.redeemService = redeemService;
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
