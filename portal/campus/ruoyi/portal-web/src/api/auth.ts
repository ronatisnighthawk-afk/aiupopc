import { request } from '@/utils/request';

const clientId = import.meta.env.VITE_APP_CLIENT_ID;

export interface CaptchaResult {
  captchaEnabled: boolean;
  uuid: string;
  img: string;
}

export interface LoginResult {
  access_token: string;
  expire_in: number;
  client_id: string;
}

export interface AccountForm {
  username: string;
  password: string;
  code?: string;
  uuid?: string;
}

export interface UserInfoResult {
  user: {
    userId: string;
    userName: string;
    nickName: string;
    /** 已绑定的手机号（非管理员看到的是打码后的） */
    phoneNumber?: string;
  };
}

export interface SmsSendResult {
  expireMinutes: number;
  /** 短信服务未开通时的联调模式：验证码直接返回 */
  mock?: boolean;
  code?: string;
}

export interface PhoneForm {
  phone: string;
  smsCode: string;
  password?: string;
}

/** 图形验证码 */
export const getCaptcha = () => request<CaptchaResult>({ url: '/auth/code', method: 'get', withToken: false });

/** 账号密码登录（请求体加密） */
export const login = (data: AccountForm) =>
  request<LoginResult>({
    url: '/auth/login',
    method: 'post',
    withToken: false,
    encrypt: true,
    data: { ...data, clientId, grantType: 'password' }
  });

/** 统一认证：用账号中心签发的一次性票据登录本站 */
export const loginByPlatform = (ticket: string) =>
  request<LoginResult>({
    url: '/auth/platform/login',
    method: 'post',
    withToken: false,
    data: { ticket, clientId }
  });

/** 自助注册（请求体加密） */
export const register = (data: AccountForm) =>
  request<void>({
    url: '/auth/register',
    method: 'post',
    withToken: false,
    encrypt: true,
    data: { ...data, userType: 'sys_user', clientId, grantType: 'password' }
  });

/** 发送短信验证码（需先通过图形验证码） */
export const sendSmsCode = (data: { phone: string; code?: string; uuid?: string }) =>
  request<SmsSendResult>({ url: '/auth/sms/send', method: 'post', withToken: false, data });

/** 手机号注册（请求体加密） */
export const registerByPhone = (data: PhoneForm) =>
  request<void>({ url: '/auth/phone/register', method: 'post', withToken: false, encrypt: true, data });

/** 手机号 + 短信验证码登录（请求体加密） */
export const loginBySms = (data: { phoneNumber: string; smsCode: string }) =>
  request<LoginResult>({
    url: '/auth/login',
    method: 'post',
    withToken: false,
    encrypt: true,
    data: { ...data, clientId, grantType: 'sms' }
  });

/** 用手机号找回密码（请求体加密） */
export const resetPassword = (data: PhoneForm) =>
  request<void>({ url: '/auth/password/reset', method: 'post', withToken: false, encrypt: true, data });

/** 当前用户绑定 / 更换手机号 */
export const bindPhone = (data: PhoneForm) => request<void>({ url: '/auth/phone/bind', method: 'post', data });

/** 退出登录 */
export const logout = () => request<void>({ url: '/auth/logout', method: 'post', silent: true });

/** 当前用户信息 */
export const getInfo = () => request<UserInfoResult>({ url: '/system/user/getInfo', method: 'get', silent: true });
