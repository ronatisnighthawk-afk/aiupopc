import { site } from '@/config/site';

/** 站内跳转地址：只认以 / 开头的本站路径，防止被拿来做任意跳转 */
export function safeNext(raw: unknown): string {
  return typeof raw === 'string' && raw.startsWith('/') && !raw.startsWith('//') ? raw : '/';
}

/**
 * 统一认证：登录、注册、找回密码在账号中心（公共 AI 平台）完成的地址。
 * 登录 = 平台的单点登录页（已登录直接签票据，没登录先去平台登录），签好的一次性票据带回本门户的 /auth/platform；
 * 注册 = 平台注册，注册后登录，再回到同一个单点登录页。
 */
export function centralAuthUrl(page: string, redirect: unknown): string {
  const back = `/sso?target=${site.authClient}&next=${encodeURIComponent(safeNext(redirect))}`;
  if (page === 'register') {
    return `${site.authCentralUrl}/register?redirect=${encodeURIComponent(back)}`;
  }
  if (page === 'reset-password') {
    return `${site.authCentralUrl}/reset-password`;
  }
  return `${site.authCentralUrl}${back}`;
}
