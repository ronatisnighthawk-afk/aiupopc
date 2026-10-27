import { site } from '@/config/site';
import { request } from '@/utils/request';

/**
 * Token 超市（api 站点，new-api）的「用 AIupOPC 账号登录」：AI 平台是 OIDC 登录方。
 * 授权页 /oauth/authorize 处理 new-api 登录页发起的登录；/oauth/start 是平台上的一键进入（自己向 new-api 要 state）。
 */

/** Token 超市的站点地址（接口地址去掉 /v1） */
export const tokenOrigin = site.apiBaseUrl.replace(/\/v1\/?$/, '');
/** 在 new-api 里配置的客户端标识和回调地址（与平台后端 portal.oidc.* 一致） */
export const TOKEN_CLIENT_ID = 'token-market';
export const tokenRedirectUri = `${tokenOrigin}/oauth/oidc`;
/** 一键进入失败时的退路：Token 超市登录页（用户再点「用 AIupOPC 账号登录」） */
export const tokenLoginUrl = `${tokenOrigin}/login`;

export interface AuthorizeParams {
  clientId: string;
  redirectUri: string;
  state: string;
  scope?: string;
}

/** 已登录用户同意授权：后端确认账号绑定、签发授权码，返回跳回 Token 超市的地址 */
export const authorizeOidc = (data: AuthorizeParams) =>
  request<{ redirect: string }>({ url: '/portal/user/oidc/authorize', method: 'post', data, silent: true });

/** 向 new-api 要一个登录 state（跨域，不带 cookie；new-api 允许所有来源） */
export async function fetchTokenState(): Promise<string> {
  const res = await fetch(`${tokenOrigin}/api/oauth/state`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ provider: 'oidc', intent: 'login' }),
    credentials: 'omit'
  });
  const body = await res.json();
  const state = body?.data?.flow_token;
  if (!res.ok || !body?.success || !state) {
    throw new Error(body?.message || 'Token 超市暂时无法登录');
  }
  return state;
}
