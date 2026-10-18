import { reactive } from 'vue';
import { type AccountForm, getInfo, login as loginApi, logout as logoutApi } from '@/api/auth';
import { getToken, removeToken, setToken } from '@/utils/auth';

interface UserState {
  token: string | null;
  userName: string;
  nickName: string;
}

export const userState = reactive<UserState>({
  token: getToken(),
  userName: '',
  nickName: ''
});

export const isLoggedIn = () => !!userState.token;

export function clearUser() {
  removeToken();
  userState.token = null;
  userState.userName = '';
  userState.nickName = '';
}

export async function loadUserInfo() {
  if (!userState.token) {
    return;
  }
  try {
    const res = await getInfo();
    userState.userName = res.data.user?.userName || '';
    userState.nickName = res.data.user?.nickName || '';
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

export async function logout() {
  try {
    await logoutApi();
  } finally {
    clearUser();
  }
}
