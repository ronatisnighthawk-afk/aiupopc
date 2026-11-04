import { computed, reactive } from 'vue';
import { api } from './api';

// 全局状态：当前用户、模型目录、轻提示
export const state = reactive({
  ready: false,
  user: null,
  portalUrl: '',
  /** park = 园区/政府版，edu = 校园版，ai = 公共 AI 平台；由访问地址决定（后端 /api/site、/api/me 返回） */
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

// 各版本的界面文案：园区/政府版讲入驻与模型券，校园版讲学生认证与 AI 额度，AI 平台讲兑换码充值
const EDITIONS = {
  park: {
    brand: 'AIupOPC 社区', label: '园区版', login: '使用社区账号登录', back: '返回社区门户',
    member: '社区成员', settled: '已入驻 OPC', wallet: '领模型券 / 充值', perk: '入驻 OPC 可用模型券抵扣',
    showroom: '园区作品展厅'
  },
  edu: {
    brand: 'AIupOPC 校园社区', label: '校园版', login: '使用社区账号登录', back: '返回社区门户',
    member: '校园社区成员', settled: '已认证学生', wallet: '领取 AI 额度', perk: '完成学生认证可领取 AI 额度',
    showroom: '校园作品广场'
  },
  ai: {
    brand: 'AIupOPC AI 平台', label: 'AI 平台', login: '使用 AI 平台账号登录', back: '返回 AI 平台',
    member: 'AI 平台用户', settled: 'AI 平台用户', wallet: '兑换码充值', perk: '用兑换码充值后按量扣费',
    // AI 平台的用户发布时自己选园区作品展厅或校园作品广场
    showroom: ''
  }
};
export const copy = computed(() => EDITIONS[state.edition] || EDITIONS.park);

/** 作品展厅：作品默认私有，发布到所在门户的展厅（审核通过后公开，同时出现在灵感广场） */
export const SHOWROOMS = { park: '园区作品展厅', edu: '校园作品广场' };

/** 与后端 media.public_marks 同一句。接口没带字段时，生成成功的作品仍显示。 */
export const AIGC_LABEL = 'AI 生成';
export const AIGC_LABEL_TITLE = '本内容由人工智能生成';
export const AIGC_NOTE = '本作品由 AIupOPC AIGC 创作平台使用 AI 生成，已通过平台审核。';

export function aigcLabel(job) {
  if (!job) return '';
  if (job.aigc_label) return job.aigc_label;
  return job.status === 'succeeded' || job.merged_url ? AIGC_LABEL : '';
}

export function aigcLabelTitle(job) {
  return (job && job.aigc_label_title) || AIGC_LABEL_TITLE;
}

export function aigcNote(job) {
  return (job && job.aigc_note) || AIGC_NOTE;
}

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
