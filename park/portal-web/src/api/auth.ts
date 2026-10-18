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
  };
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

/** 自助注册（请求体加密） */
export const register = (data: AccountForm) =>
  request<void>({
    url: '/auth/register',
    method: 'post',
    withToken: false,
    encrypt: true,
    data: { ...data, userType: 'sys_user', clientId, grantType: 'password' }
  });

/** 退出登录 */
export const logout = () => request<void>({ url: '/auth/logout', method: 'post', silent: true });

/** 当前用户信息 */
export const getInfo = () => request<UserInfoResult>({ url: '/system/user/getInfo', method: 'get', silent: true });
