package org.dromara.web.service.impl;

import cn.dev33.satoken.stp.StpUtil;
import cn.dev33.satoken.stp.parameter.SaLoginParameter;
import cn.hutool.core.util.RandomUtil;
import cn.hutool.crypto.digest.BCrypt;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.dromara.common.core.constant.Constants;
import org.dromara.common.core.constant.GlobalConstants;
import org.dromara.common.core.constant.SystemConstants;
import org.dromara.common.core.enums.LoginType;
import org.dromara.common.core.enums.UserType;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.exception.user.CaptchaExpireException;
import org.dromara.common.core.exception.user.UserException;
import org.dromara.common.core.utils.MessageUtils;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.common.core.utils.ValidatorUtils;
import org.dromara.common.json.utils.JsonUtils;
import org.dromara.common.redis.utils.RedisUtils;
import org.dromara.common.satoken.utils.LoginHelper;
import org.dromara.system.api.model.LoginUser;
import org.dromara.system.api.model.SmsLoginBody;
import org.dromara.system.domain.SysUser;
import org.dromara.system.domain.bo.SysUserBo;
import org.dromara.system.domain.vo.SysClientVo;
import org.dromara.system.domain.vo.SysUserVo;
import org.dromara.system.mapper.SysUserMapper;
import org.dromara.system.service.ISysConfigService;
import org.dromara.system.service.ISysUserService;
import org.dromara.web.domain.vo.LoginVo;
import org.dromara.web.service.IAuthStrategy;
import org.dromara.web.service.SysLoginService;
import org.springframework.stereotype.Service;

/**
 * 短信认证策略。验证码登录即注册：还没有账号的手机号，验证码正确就按手机号注册的规则自动开户再登录
 *
 * @author Michelle.Chung
 */
@Slf4j
@Service("sms" + IAuthStrategy.BASE_NAME)
@RequiredArgsConstructor
public class SmsAuthStrategy implements IAuthStrategy {

    private final SysLoginService loginService;
    private final SysUserMapper userMapper;
    private final ISysUserService userService;
    private final ISysConfigService configService;

    /**
     * 执行短信验证码登录，并按客户端配置生成访问令牌。
     *
     * @param body   登录请求体
     * @param client 当前客户端配置
     * @return 登录结果
     */
    @Override
    public LoginVo login(String body, SysClientVo client) {
        SmsLoginBody loginBody = JsonUtils.parseObject(body, SmsLoginBody.class);
        ValidatorUtils.validate(loginBody);
        String phoneNumber = loginBody.getPhoneNumber();
        String smsCode = loginBody.getSmsCode();
        // 先核验证码再处理账号：验证通过前不暴露手机号有没有注册过；验证码用过即作废
        SysUserVo user = findUserByPhoneNumber(phoneNumber);
        loginService.checkLogin(LoginType.SMS, user != null ? user.getUserName() : phoneNumber, () -> !validateSmsCode(phoneNumber, smsCode));
        RedisUtils.deleteObject(GlobalConstants.CAPTCHA_CODE_KEY + phoneNumber);
        if (user == null) {
            user = registerByPhone(phoneNumber);
        }
        // 此处可根据登录用户的数据不同 自行创建 loginUser 属性不够用继承扩展就行了
        LoginUser loginUser = loginService.buildLoginUser(user);
        loginUser.setClientKey(client.getClientKey());
        loginUser.setDeviceType(client.getDeviceType());
        SaLoginParameter model = IAuthStrategy.buildLoginParameter(client);
        // 生成token
        LoginHelper.login(loginUser, model);

        LoginVo loginVo = new LoginVo();
        loginVo.setAccessToken(StpUtil.getTokenValue());
        loginVo.setExpireIn(StpUtil.getTokenTimeout());
        loginVo.setClientId(client.getClientId());
        return loginVo;
    }

    /**
     * 校验短信验证码是否存在且匹配。
     *
     * @param phoneNumber 手机号
     * @param smsCode     用户输入的短信验证码
     * @return 是否校验通过
     */
    private boolean validateSmsCode(String phoneNumber, String smsCode) {
        String code = RedisUtils.getCacheObject(GlobalConstants.CAPTCHA_CODE_KEY + phoneNumber);
        if (StringUtils.isBlank(code)) {
            loginService.recordLoginInfo(phoneNumber, Constants.LOGIN_FAIL, MessageUtils.message("user.jcaptcha.expire"));
            throw new CaptchaExpireException();
        }
        return code.equals(smsCode);
    }

    /**
     * 按手机号查用户：没有返回 null（由调用方自动开户），已停用的直接拒绝。
     *
     * @param phoneNumber 手机号
     * @return 用户信息
     */
    private SysUserVo findUserByPhoneNumber(String phoneNumber) {
        SysUserVo user = userMapper.lambda()
            .eq(SysUser::getPhoneNumber, phoneNumber)
            .voOne();
        if (user != null && SystemConstants.DISABLE.equals(user.getStatus())) {
            log.info("登录用户：{} 已被停用.", phoneNumber);
            throw new UserException("user.blocked", phoneNumber);
        }
        return user;
    }

    /**
     * 验证码登录即注册：和手机号注册同一套规则（账号名 = 手机号，昵称「用户」+ 尾号），密码随机，
     * 想用密码登录时走「忘记密码」设置。系统关闭注册时保持原来的「账号不存在」。
     *
     * @param phoneNumber 已通过短信验证的手机号
     * @return 新开的用户
     */
    private SysUserVo registerByPhone(String phoneNumber) {
        if (!configService.selectRegisterEnabled()) {
            log.info("登录用户：{} 不存在，系统没有开启注册.", phoneNumber);
            throw new UserException("user.not.exists", phoneNumber);
        }
        SysUserBo bo = new SysUserBo();
        bo.setUserName(phoneNumber);
        bo.setNickName("用户" + StringUtils.substring(phoneNumber, -4));
        bo.setPhoneNumber(phoneNumber);
        bo.setPassword(BCrypt.hashpw(RandomUtil.randomString(32)));
        bo.setUserType(UserType.SYS_USER.getUserType());
        if (!userService.checkUserNameUnique(bo) || !userService.checkPhoneUnique(bo)) {
            throw new ServiceException("这个手机号已被其他账号占用，请用密码登录或联系平台运营");
        }
        if (!userService.registerUser(bo)) {
            throw new ServiceException("自动注册失败，请稍后再试");
        }
        loginService.recordLoginInfo(phoneNumber, Constants.REGISTER, "验证码登录，自动注册");
        log.info("手机号 {} 验证码登录，自动注册", phoneNumber);
        return userMapper.lambda()
            .eq(SysUser::getPhoneNumber, phoneNumber)
            .voOne();
    }

}
