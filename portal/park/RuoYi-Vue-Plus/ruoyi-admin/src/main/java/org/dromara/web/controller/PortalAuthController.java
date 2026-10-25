package org.dromara.web.controller;

import cn.dev33.satoken.annotation.SaIgnore;
import cn.dev33.satoken.stp.StpUtil;
import cn.dev33.satoken.stp.parameter.SaLoginParameter;
import cn.hutool.core.util.RandomUtil;
import cn.hutool.crypto.digest.BCrypt;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dromara.common.core.constant.Constants;
import org.dromara.common.core.constant.GlobalConstants;
import org.dromara.common.core.domain.R;
import org.dromara.common.core.enums.UserType;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.ServletUtils;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.common.encrypt.annotation.ApiEncrypt;
import org.dromara.common.redis.annotation.RateLimiter;
import org.dromara.common.redis.enums.LimitType;
import org.dromara.common.redis.utils.RedisUtils;
import org.dromara.common.satoken.utils.LoginHelper;
import org.dromara.common.web.config.properties.CaptchaProperties;
import org.dromara.portal.service.impl.PortalCentralAuthService;
import org.dromara.sms4j.api.SmsBlend;
import org.dromara.sms4j.api.entity.SmsResponse;
import org.dromara.sms4j.core.factory.SmsFactory;
import org.dromara.system.api.model.LoginUser;
import org.dromara.system.domain.bo.SysUserBo;
import org.dromara.system.domain.vo.SysClientVo;
import org.dromara.system.domain.vo.SysUserVo;
import org.dromara.system.service.ISysClientService;
import org.dromara.system.service.ISysConfigService;
import org.dromara.system.service.ISysUserService;
import org.dromara.web.domain.vo.LoginVo;
import org.dromara.web.service.IAuthStrategy;
import org.dromara.web.service.SysLoginService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.io.Serial;
import java.io.Serializable;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 门户的手机号账号体系：发短信验证码、手机号注册、找回密码、绑定手机号。
 * <p>
 * 验证码存放的键与框架自带的短信登录策略（grantType=sms，见 SmsAuthStrategy）一致，
 * 所以「手机号 + 验证码」登录直接走 /auth/login，这里不再另写登录接口。
 * 手机号注册的账号 user_name 就是手机号，因此「手机号 + 密码」也能走原有的密码登录。
 * <p>
 * 没有配置短信服务时（portal.sms.mock=true）不发短信：验证码写进日志并随响应返回，前端自动填入，便于演示和联调。
 * 这时谁都能拿到任意手机号的验证码，所以测试模式下验证码只发给还没注册的手机号（注册用）：
 * 已注册的手机号不能用验证码登录、找回密码，防止冒用他人账号；开通阿里云短信后自动恢复。
 * <p>
 * 统一认证（portal.auth.central-url，见 PortalCentralAuthService）开启时，账号由公共 AI 平台管理：
 * 本门户不再发码、注册、找回密码、绑定手机，用户在平台登录后带一次性票据回来，走 /auth/platform/login。
 */
@Slf4j
@Validated
@RequiredArgsConstructor
@RestController
@RequestMapping("/auth")
public class PortalAuthController {

    private static final String MOBILE = "^1[3-9]\\d{9}$";
    private static final String IP_LIMIT_KEY = "portal:sms:ip:";
    private static final String DAY_LIMIT_KEY = "portal:sms:day:";
    private static final String CENTRAL_MSG = "账号已统一到 AIupOPC AI 平台，请在 AI 平台注册、登录或找回密码";
    private static final String MOCK_MSG = "短信服务开通前，已注册的手机号请用密码登录；忘记密码请联系平台运营";

    private final CaptchaProperties captchaProperties;
    private final ISysConfigService configService;
    private final ISysUserService userService;
    private final SysLoginService loginService;
    private final ISysClientService clientService;
    private final PortalCentralAuthService centralAuth;

    @Value("${portal.sms.mock:true}")
    private boolean smsMock;
    @Value("${portal.sms.blend:config1}")
    private String smsBlend;
    @Value("${portal.sms.template-id:}")
    private String smsTemplateId;
    @Value("${portal.sms.code-minutes:5}")
    private int codeMinutes;
    @Value("${portal.sms.ip-hour-max:20}")
    private int ipHourMax;
    @Value("${portal.sms.phone-day-max:10}")
    private int phoneDayMax;

    /**
     * 发送短信验证码：先过图形验证码，再按手机号（1 分钟 1 条、每天 10 条）和 IP（每小时 20 条）限流
     */
    @SaIgnore
    @RateLimiter(key = "#bo.phone", time = 60, count = 1, message = "发送太频繁，请 1 分钟后再试")
    @PostMapping("/sms/send")
    public R<Map<String, Object>> sendSmsCode(@Validated @RequestBody SmsSendBo bo) {
        if (centralAuth.enabled()) {
            return R.fail(CENTRAL_MSG);
        }
        if (smsMock && userService.selectUserByPhoneNumber(bo.getPhone()) != null) {
            return R.fail(MOCK_MSG);
        }
        validateImageCaptcha(bo.getCode(), bo.getUuid());
        checkQuota(bo.getPhone());
        String code = RandomUtil.randomNumbers(6);
        if (smsMock) {
            log.info("[短信测试模式] 手机号 {} 的验证码：{}", bo.getPhone(), code);
        } else {
            LinkedHashMap<String, String> params = new LinkedHashMap<>(1);
            params.put("code", code);
            SmsBlend blend = SmsFactory.getSmsBlend(smsBlend);
            SmsResponse resp = blend.sendMessage(bo.getPhone(), smsTemplateId, params);
            if (!resp.isSuccess()) {
                log.error("验证码短信发送失败 phone={} resp={}", bo.getPhone(), resp);
                throw new ServiceException("验证码发送失败，请稍后再试");
            }
        }
        RedisUtils.setCacheObject(GlobalConstants.CAPTCHA_CODE_KEY + bo.getPhone(), code, Duration.ofMinutes(codeMinutes));
        Map<String, Object> data = new LinkedHashMap<>();
        data.put("expireMinutes", codeMinutes);
        if (smsMock) {
            data.put("mock", true);
            data.put("code", code);
        }
        return R.ok(data);
    }

    /**
     * 手机号注册：账号名 = 手机号
     */
    @SaIgnore
    @ApiEncrypt
    @PostMapping("/phone/register")
    public R<Void> registerByPhone(@Validated @RequestBody PhoneRegisterBo bo) {
        if (centralAuth.enabled()) {
            return R.fail(CENTRAL_MSG);
        }
        if (!configService.selectRegisterEnabled()) {
            return R.fail("当前系统没有开启注册功能！");
        }
        String phone = bo.getPhone();
        consumeSmsCode(phone, bo.getSmsCode());
        SysUserBo user = new SysUserBo();
        user.setUserName(phone);
        user.setNickName(StringUtils.blankToDefault(bo.getNickName(), "用户" + phone.substring(7)));
        user.setPhoneNumber(phone);
        user.setPassword(BCrypt.hashpw(bo.getPassword()));
        user.setUserType(UserType.SYS_USER.getUserType());
        if (!userService.checkUserNameUnique(user) || !userService.checkPhoneUnique(user)) {
            throw new ServiceException("该手机号已注册，请直接登录");
        }
        if (!userService.registerUser(user)) {
            throw new ServiceException("注册失败，请稍后再试");
        }
        loginService.recordLoginInfo(phone, Constants.REGISTER, "手机号注册成功");
        return R.ok();
    }

    /**
     * 找回密码：手机号 + 短信验证码设置新密码，其他地方的登录态一并失效
     */
    @SaIgnore
    @ApiEncrypt
    @PostMapping("/password/reset")
    public R<Void> resetPassword(@Validated @RequestBody PasswordResetBo bo) {
        if (centralAuth.enabled()) {
            return R.fail(CENTRAL_MSG);
        }
        if (smsMock) {
            return R.fail(MOCK_MSG);
        }
        consumeSmsCode(bo.getPhone(), bo.getSmsCode());
        SysUserVo user = userService.selectUserByPhoneNumber(bo.getPhone());
        if (user == null) {
            throw new ServiceException("该手机号还没有注册");
        }
        userService.resetUserPwd(user.getUserId(), BCrypt.hashpw(bo.getPassword()));
        try {
            StpUtil.logout(user.getUserType() + ":" + user.getUserId());
        } catch (Exception e) {
            log.warn("重置密码后注销旧会话失败 userId={}: {}", user.getUserId(), e.getMessage());
        }
        loginService.recordLoginInfo(user.getUserName(), Constants.LOGIN_SUCCESS, "通过手机号重置密码");
        return R.ok();
    }

    /**
     * 当前登录用户绑定 / 更换手机号
     */
    @PostMapping("/phone/bind")
    public R<Void> bindPhone(@Validated @RequestBody PhoneBindBo bo) {
        if (centralAuth.enabled()) {
            return R.fail(CENTRAL_MSG);
        }
        consumeSmsCode(bo.getPhone(), bo.getSmsCode());
        SysUserBo user = new SysUserBo();
        user.setUserId(LoginHelper.getUserId());
        user.setPhoneNumber(bo.getPhone());
        if (!userService.checkPhoneUnique(user)) {
            throw new ServiceException("该手机号已绑定其他账号");
        }
        userService.updateUserProfile(user);
        return R.ok();
    }

    /**
     * 统一认证登录：用户在 AI 平台登录后，平台签发去向是本门户的一次性票据；这里换到平台用户，
     * 找到（或建立）对应的本地账号并登录。老账号按手机号自动关联。
     */
    @SaIgnore
    @RateLimiter(time = 60, count = 20, limitType = LimitType.IP, message = "操作太频繁，请稍后再试")
    @PostMapping("/platform/login")
    public R<LoginVo> loginByPlatform(@Validated @RequestBody PlatformLoginBo bo) {
        if (!centralAuth.enabled()) {
            return R.fail("本站没有开启统一认证");
        }
        SysClientVo client = clientService.queryByClientId(bo.getClientId());
        if (client == null || !"0".equals(client.getStatus())) {
            return R.fail("客户端不可用");
        }
        Map<String, Object> info = centralAuth.exchange(bo.getTicket());
        Long platformUserId = Long.valueOf(String.valueOf(info.get("platformUserId")));
        String phone = StringUtils.trimToEmpty(String.valueOf(info.getOrDefault("phone", "")));
        SysUserVo user = userService.selectUserById(resolveLocalUser(platformUserId, phone, String.valueOf(info.get("nickName"))));
        if (user == null || !"0".equals(user.getStatus())) {
            return R.fail("本站账号已停用，请联系平台运营");
        }
        centralAuth.link(user.getUserId(), platformUserId, phone);
        LoginUser loginUser = loginService.buildLoginUser(user);
        loginUser.setClientKey(client.getClientKey());
        loginUser.setDeviceType(client.getDeviceType());
        SaLoginParameter model = IAuthStrategy.buildLoginParameter(client);
        LoginHelper.login(loginUser, model);
        loginService.recordLoginInfo(user.getUserName(), Constants.LOGIN_SUCCESS, "AI 平台统一登录");
        LoginVo vo = new LoginVo();
        vo.setAccessToken(StpUtil.getTokenValue());
        vo.setExpireIn(StpUtil.getTokenTimeout());
        vo.setClientId(client.getClientId());
        return R.ok(vo);
    }

    /**
     * 平台用户对应的本地账号：先看关联表，再按手机号找统一认证上线前注册的老账号，都没有就新建一个
     * （账号名优先用手机号，密码随机——本地不会用密码登录）
     */
    private Long resolveLocalUser(Long platformUserId, String phone, String nickName) {
        Long linked = centralAuth.localUserIdOf(platformUserId);
        if (linked != null) {
            return linked;
        }
        Long byPhone = centralAuth.localUserIdByPhone(phone);
        if (byPhone != null) {
            return byPhone;
        }
        SysUserBo user = new SysUserBo();
        user.setUserName(phone.matches(MOBILE) ? phone : "u" + platformUserId);
        if (!userService.checkUserNameUnique(user)) {
            user.setUserName("u" + platformUserId);
        }
        user.setNickName(StringUtils.blankToDefault(StringUtils.substring(nickName, 0, 30),
            phone.length() >= 11 ? "用户" + phone.substring(7) : user.getUserName()));
        if (phone.matches(MOBILE)) {
            user.setPhoneNumber(phone);
            if (!userService.checkPhoneUnique(user)) {
                user.setPhoneNumber(null);
            }
        }
        user.setPassword(BCrypt.hashpw(RandomUtil.randomString(32)));
        user.setUserType(UserType.SYS_USER.getUserType());
        if (!userService.registerUser(user)) {
            throw new ServiceException("开通本站账号失败，请稍后再试");
        }
        loginService.recordLoginInfo(user.getUserName(), Constants.REGISTER, "AI 平台统一认证，首次登录开通本站账号");
        return userService.selectUserByUserName(user.getUserName()).getUserId();
    }

    private void validateImageCaptcha(String code, String uuid) {
        if (!captchaProperties.getEnable()) {
            return;
        }
        String key = GlobalConstants.CAPTCHA_CODE_KEY + StringUtils.blankToDefault(uuid, "");
        String captcha = RedisUtils.getCacheObject(key);
        RedisUtils.deleteObject(key);
        if (captcha == null) {
            throw new ServiceException("图形验证码已过期，请刷新后重试");
        }
        if (!StringUtils.equalsIgnoreCase(code, captcha)) {
            throw new ServiceException("图形验证码不正确");
        }
    }

    private void checkQuota(String phone) {
        bump(IP_LIMIT_KEY + ServletUtils.getClientIP(), Duration.ofHours(1), ipHourMax, "当前网络发送验证码过多，请稍后再试");
        bump(DAY_LIMIT_KEY + phone, Duration.ofDays(1), phoneDayMax, "该手机号今天收取的验证码已达上限");
    }

    private void bump(String key, Duration ttl, int max, String message) {
        long n = RedisUtils.incrAtomicValue(key);
        if (n == 1) {
            RedisUtils.expire(key, ttl);
        }
        if (n > max) {
            throw new ServiceException(message);
        }
    }

    private void consumeSmsCode(String phone, String smsCode) {
        String key = GlobalConstants.CAPTCHA_CODE_KEY + phone;
        String code = RedisUtils.getCacheObject(key);
        if (StringUtils.isBlank(code)) {
            throw new ServiceException("短信验证码已过期，请重新获取");
        }
        if (!code.equals(smsCode)) {
            throw new ServiceException("短信验证码不正确");
        }
        RedisUtils.deleteObject(key);
    }

    @Data
    public static class SmsSendBo implements Serializable {
        @Serial
        private static final long serialVersionUID = 1L;
        @NotBlank(message = "请输入手机号")
        @Pattern(regexp = MOBILE, message = "手机号格式不正确")
        private String phone;
        /** 图形验证码及其标识 */
        private String code;
        private String uuid;
    }

    @Data
    public static class PhoneRegisterBo implements Serializable {
        @Serial
        private static final long serialVersionUID = 1L;
        @NotBlank(message = "请输入手机号")
        @Pattern(regexp = MOBILE, message = "手机号格式不正确")
        private String phone;
        @NotBlank(message = "请输入短信验证码")
        private String smsCode;
        @NotBlank(message = "请设置密码")
        @Size(min = 6, max = 30, message = "密码长度为 6-30 个字符")
        private String password;
        @Size(max = 30, message = "昵称不能超过 30 个字符")
        private String nickName;
    }

    @Data
    public static class PasswordResetBo implements Serializable {
        @Serial
        private static final long serialVersionUID = 1L;
        @NotBlank(message = "请输入手机号")
        @Pattern(regexp = MOBILE, message = "手机号格式不正确")
        private String phone;
        @NotBlank(message = "请输入短信验证码")
        private String smsCode;
        @NotBlank(message = "请设置新密码")
        @Size(min = 6, max = 30, message = "密码长度为 6-30 个字符")
        private String password;
    }

    @Data
    public static class PhoneBindBo implements Serializable {
        @Serial
        private static final long serialVersionUID = 1L;
        @NotBlank(message = "请输入手机号")
        @Pattern(regexp = MOBILE, message = "手机号格式不正确")
        private String phone;
        @NotBlank(message = "请输入短信验证码")
        private String smsCode;
    }

    @Data
    public static class PlatformLoginBo implements Serializable {
        @Serial
        private static final long serialVersionUID = 1L;
        @NotBlank(message = "登录票据无效")
        private String ticket;
        @NotBlank(message = "客户端不能为空")
        private String clientId;
    }

}
