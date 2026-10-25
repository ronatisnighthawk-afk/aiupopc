import { computed, reactive } from 'vue';
import { api } from './api';

// 全局状态：当前用户、模型目录、轻提示
export const state = reactive({
  ready: false,
  user: null,
  portalUrl: '',
  /** park = 园区/政府版，edu = 校园版，由后端 STUDIO_EDITION 决定 */
  edition: 'park',
  models: [],
  ratios: [],
  modes: [],
  limits: {},
  toasts: []
});

export async function loadMe() {
  try {
    const me = await api.get('/api/me');
    state.user = me;
    state.portalUrl = me.portal_url || state.portalUrl;
    state.edition = me.edition || state.edition;
  } catch {
    state.user = null;
  } finally {
    state.ready = true;
  }
  if (!state.user) {
    try {
      const site = await api.get('/api/site');
      state.portalUrl = site.portal_url || state.portalUrl;
      state.edition = site.edition || state.edition;
    } catch {
      // 忽略
    }
  }
}

// 两个版本的界面文案：园区/政府版讲入驻与模型券，校园版讲学生认证与 AI 额度
const EDITIONS = {
  park: { brand: 'AIupOPC 社区', member: '社区成员', settled: '已入驻 OPC', wallet: '领模型券 / 充值', perk: '入驻 OPC 可用模型券抵扣' },
  edu: { brand: 'AIupOPC 校园社区', member: '校园社区成员', settled: '已认证学生', wallet: '领取 AI 额度', perk: '完成学生认证可领取 AI 额度' }
};
export const copy = computed(() => EDITIONS[state.edition] || EDITIONS.park);

export async function refreshBalance() {
  if (!state.user) return;
  try {
    const me = await api.get('/api/me');
    state.user = me;
  } catch {
    // 忽略
  }
}

export async function loadModels() {
  const data = await api.get('/api/models');
  state.models = data.models;
  state.ratios = data.ratios;
  state.modes = data.modes;
  state.limits = data.limits;
}

let toastSeq = 0;
export function toast(message, type = 'info') {
  const id = ++toastSeq;
  state.toasts.push({ id, message, type });
  setTimeout(() => {
    const index = state.toasts.findIndex(t => t.id === id);
    if (index >= 0) state.toasts.splice(index, 1);
  }, type === 'error' ? 5000 : 2800);
}

export function yuan(value) {
  const n = Number(value || 0);
  return n >= 100 ? n.toFixed(0) : n >= 1 ? n.toFixed(2) : n.toFixed(3);
}

export function timeAgo(ts) {
  const diff = Date.now() / 1000 - ts;
  if (diff < 60) return '刚刚';
  if (diff < 3600) return `${Math.floor(diff / 60)} 分钟前`;
  if (diff < 86400) return `${Math.floor(diff / 3600)} 小时前`;
  const d = new Date(ts * 1000);
  return `${d.getMonth() + 1}-${String(d.getDate()).padStart(2, '0')} ${String(d.getHours()).padStart(2, '0')}:${String(d.getMinutes()).padStart(2, '0')}`;
}

export async function copyText(text) {
  try {
    await navigator.clipboard.writeText(text);
    toast('已复制');
  } catch {
    toast('复制失败，请手动选择复制', 'error');
  }
}
