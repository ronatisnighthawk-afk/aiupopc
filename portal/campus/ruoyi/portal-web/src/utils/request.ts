import axios, { type AxiosRequestConfig } from 'axios';
import { ElMessage } from 'element-plus';
import { getToken, removeToken } from './auth';
import { encryptBase64, encryptWithAes, generateAesKey } from './crypto';
import { encrypt } from './jsencrypt';

export interface ApiResult<T = unknown> {
  code: number;
  msg: string;
  data: T;
}

export interface PageResult<T> {
  rows: T[];
  total: number;
}

interface RequestOptions extends AxiosRequestConfig {
  /** 加密请求体（登录、注册接口要求） */
  encrypt?: boolean;
  /** 是否携带登录令牌，默认携带 */
  withToken?: boolean;
  /** 出错时不弹提示 */
  silent?: boolean;
}

/** 登录失效时的回调，由 main.ts 注册 */
export const unauthorizedHook: { handler?: () => void } = {};

const service = axios.create({
  baseURL: import.meta.env.VITE_APP_BASE_API,
  timeout: 30000
});

export async function request<T = unknown>(options: RequestOptions): Promise<ApiResult<T>> {
  const { encrypt: needEncrypt, withToken = true, silent = false, ...config } = options;
  const headers: Record<string, string> = {
    'Content-Type': 'application/json;charset=utf-8',
    clientid: import.meta.env.VITE_APP_CLIENT_ID
  };
  const token = getToken();
  if (withToken && token) {
    headers.Authorization = 'Bearer ' + token;
  }

  let data = config.data;
  if (needEncrypt && import.meta.env.VITE_APP_ENCRYPT === 'true') {
    const aesKey = generateAesKey();
    headers['encrypt-key'] = String(encrypt(encryptBase64(aesKey)));
    data = encryptWithAes(JSON.stringify(data), aesKey);
  }

  let body: ApiResult<T>;
  try {
    const res = await service.request<ApiResult<T>>({ ...config, headers, data });
    body = res.data;
  } catch (error: any) {
    if (!silent) {
      ElMessage.error(error?.response?.data?.msg || '网络异常，请稍后重试');
    }
    throw error;
  }

  if (body.code === 200) {
    return body;
  }
  if (body.code === 401) {
    removeToken();
    unauthorizedHook.handler?.();
  }
  if (!silent) {
    ElMessage.error(body.msg || '请求失败');
  }
  throw new Error(body.msg || '请求失败');
}
