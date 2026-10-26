declare module '*.vue' {
  import { DefineComponent } from 'vue';
  const Component: DefineComponent<{}, {}, any>;
  export default Component;
}

declare module 'virtual:svg-icons-register' {}
declare module 'virtual:*' {}

// 环境变量
interface ImportMetaEnv {
  VITE_APP_TITLE: string;
  /** 运营后台属于哪个站点：不填为社区门户（园区版），platform 为公共 AI 平台（ai-ops），登录页与首页按它换文案 */
  VITE_APP_EDITION?: string;
  /** 公共 AI 平台申请中心里「去门户后台」的地址（园区版、校园版运营后台），由 deploy-platform.sh 写入 */
  VITE_APP_PARK_ADMIN_URL?: string;
  VITE_APP_EDU_ADMIN_URL?: string;
  VITE_APP_PORT: number;
  VITE_APP_BASE_API: string;
  VITE_APP_BASE_URL: string;
  VITE_APP_CONTEXT_PATH: string;
  VITE_APP_MONITOR_ADMIN: string;
  VITE_APP_SNAILJOB_ADMIN: string;
  VITE_APP_SNAILAI_ADMIN: string;
  VITE_APP_ENV: string;
  VITE_APP_ENCRYPT: string;
  VITE_APP_RSA_PUBLIC_KEY: string;
  VITE_APP_RSA_PRIVATE_KEY: string;
  VITE_APP_CLIENT_ID: string;
  VITE_APP_MESSAGE_ENABLED: string;
  VITE_APP_MESSAGE_TRANSPORT: string;
  VITE_APP_MESSAGE_PATH: string;
}
interface ImportMeta {
  readonly env: ImportMetaEnv;
  // readonly glob: any;
}
