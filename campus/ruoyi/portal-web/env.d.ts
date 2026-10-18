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
  readonly VITE_APP_API_CONSOLE_URL?: string;
  readonly VITE_APP_API_BASE_URL?: string;
}

interface ImportMeta {
  readonly env: ImportMetaEnv;
}
