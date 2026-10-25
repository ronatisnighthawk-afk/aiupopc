import { reactive } from 'vue';
import {
  type AccountForm,
  getInfo,
  login as loginApi,
  loginByPlatform as loginByPlatformApi,
  loginBySms as loginBySmsApi,
  logout as logoutApi
} from '@/api/auth';
import { getToken, removeToken, setToken } from '@/utils/auth';

interface UserState {
  token: string | null;
  userName: string;
  nickName: string;
  phoneNumber: string;
}

export const userState = reactive<UserState>({
  token: getToken(),
  userName: '',
  nickName: '',
  phoneNumber: ''
});

export const isLoggedIn = () => !!userState.token;

export function clearUser() {
  removeToken();
  userState.token = null;
  userState.userName = '';
  userState.nickName = '';
  userState.phoneNumber = '';
}

export async function loadUserInfo() {
  if (!userState.token) {
    return;
  }
  try {
    const res = await getInfo();
    userState.userName = res.data.user?.userName || '';
    userState.nickName = res.data.user?.nickName || '';
    userState.phoneNumber = res.data.user?.phoneNumber || '';
  } catch {
    clearUser();
  }
}

export async function login(form: AccountForm) {
  const res = await loginApi(form);
  setToken(res.data.access_token);
  userState.token = res.data.access_token;
  await loadUserInfo();
}

export async function loginBySms(form: { phoneNumber: string; smsCode: string }) {
  const res = await loginBySmsApi(form);
  setToken(res.data.access_token);
  userState.token = res.data.access_token;
  await loadUserInfo();
}

/** 统一认证：账号中心签发的一次性票据换成本站登录状态 */
export async function loginByPlatform(ticket: string) {
  const res = await loginByPlatformApi(ticket);
  setToken(res.data.access_token);
  userState.token = res.data.access_token;
  await loadUserInfo();
}

export async function logout() {
  try {
    await logoutApi();
  } finally {
    clearUser();
  }
}
