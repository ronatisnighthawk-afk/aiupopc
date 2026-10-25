/// <reference types="vite/client" />

declare module '*.vue' {
  import type { DefineComponent } from 'vue';
  const component: DefineComponent<object, object, any>;
  export default component;
}

interface ImportMetaEnv {
  readonly VITE_APP_BASE_API: string;
  readonly VITE_APP_CLIENT_ID: string;
  readonly VITE_APP_ENCRYPT: string;
  readonly VITE_APP_RSA_PUBLIC_KEY: string;
  readonly VITE_APP_API_BASE_URL?: string;
  readonly VITE_APP_STUDIO_URL?: string;
  readonly VITE_APP_TOKEN_CONSOLE_URL?: string;
  /** 统一认证：账号中心（公共 AI 平台）地址，设了就把登录、注册、找回密码交给它 */
  readonly VITE_APP_AUTH_CENTRAL_URL?: string;
  /** 本门户在账号中心的名称（park / edu） */
  readonly VITE_APP_AUTH_CLIENT?: string;
  readonly VITE_APP_DEMO_NOTICE?: string;
}

interface ImportMeta {
  readonly env: ImportMetaEnv;
}
