<template>
  <div class="applies">
    <div class="ap-seg" role="group" aria-label="按类型筛选申请">
      <button v-for="k in kinds" :key="k.value" type="button" :class="{ on: kind === k.value }" :aria-pressed="kind === k.value" @click="switchKind(k.value)">
        {{ k.label }}
      </button>
    </div>

    <div v-loading="loading" class="ap-list">
      <article v-for="item in rows" :key="`${item.kind}-${item.refId}`" class="ap-item">
        <div class="ap-top">
          <span class="ap-kind">{{ kindLabel(item) }}</span>
          <el-tag size="small" :type="statusOf(item).type" effect="light">{{ statusOf(item).label }}</el-tag>
        </div>
        <b class="ap-title">{{ titleOf(item) }}</b>
        <p class="ap-meta">
          <span v-if="item.applicant">{{ item.applicant }}</span>
          <span>{{ sourceLabel(item) }}</span>
          <span>{{ (item.submitTime || '').slice(0, 16) }} 提交</span>
        </p>
        <p v-if="item.note" class="ap-note">{{ item.kind === 'coop' ? '回复' : '审核意见' }}：{{ item.note }}</p>
        <p v-if="item.voucherNote" class="ap-voucher">{{ item.voucherNote }}</p>
        <div v-if="canCancel(item)" class="ap-acts">
          <el-button link type="danger" @click="cancel(item)">取消申请</el-button>
        </div>
      </article>
      <el-empty v-if="!loading && !rows.length" :image-size="72" description="还没有申请记录" />
    </div>

    <div v-if="total > pageSize" class="ap-pager">
      <el-pagination v-model:current-page="pageNum" :page-size="pageSize" :total="total" layout="prev, pager, next" @current-change="load" />
    </div>
    <div class="ap-more">
      <router-link to="/office">AI 办公咨询 →</router-link>
      <router-link to="/compute">申请算力 →</router-link>
      <router-link to="/contact">企业采购与合作 →</router-link>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ElMessage, ElMessageBox } from 'element-plus';
import { onMounted, ref, watch } from 'vue';
import { officeLeadStatuses } from '@/api/office';
import { cancelComputeApply } from '@/api/portal';
import { applyStatuses, cooperationStatuses } from '@/constants/dicts';
import { platformCoopTypes } from '../constants';
import { listMyApplies, type MyApplyItem } from '../api';

type TagType = 'primary' | 'success' | 'info' | 'warning' | 'danger';

const props = defineProps<{ initialKind?: string }>();

const kinds = [
  { value: '', label: '全部' },
  { value: 'office', label: 'AI 办公咨询' },
  { value: 'compute', label: '算力申请' },
  { value: 'coop', label: '采购与合作' },
  { value: 'settle', label: '入驻申请' },
  { value: 'student', label: '学生认证' }
];
const SOURCES: Record<string, string> = { park: '园区版', edu: '校园版' };

const kind = ref(kinds.some(k => k.value === props.initialKind) ? props.initialKind || '' : '');
const rows = ref<MyApplyItem[]>([]);
const total = ref(0);
const pageNum = ref(1);
const pageSize = 10;
const loading = ref(false);

const kindLabel = (item: MyApplyItem) => {
  if (item.kind === 'settle') {
    return item.source === 'edu' ? '加入申请' : '入驻申请';
  }
  return kinds.find(k => k.value === item.kind)?.label || item.kind;
};

const titleOf = (item: MyApplyItem) => {
  if (item.kind === 'office') {
    return `${item.title} · ${item.subType === '1' ? '申请试用' : '采购咨询'}`;
  }
  if (item.kind === 'coop') {
    const type = platformCoopTypes.find(t => t.value === item.subType)?.label || '合作需求';
    return item.title ? `${type}：${item.title}` : type;
  }
  return item.title || '-';
};

const statusOf = (item: MyApplyItem): { label: string; type: TagType } => {
  if (item.kind === 'office') {
    const s = officeLeadStatuses.find(x => x.value === item.status);
    return s ? { label: s.label, type: s.type as TagType } : { label: item.status, type: 'info' };
  }
  const map = item.kind === 'coop' ? cooperationStatuses : applyStatuses;
  return map[item.status] || { label: item.status, type: 'info' };
};

const sourceLabel = (item: MyApplyItem) => (item.source ? `来自${SOURCES[item.source] || item.source}` : '来自 AI 平台');

/** 平台上提交、还在待审核的算力申请可以取消（门户里提交的回门户个人中心取消） */
const canCancel = (item: MyApplyItem) => item.kind === 'compute' && item.status === '0' && !item.source;

const load = async () => {
  loading.value = true;
  try {
    const res = await listMyApplies({ kind: kind.value || undefined, pageNum: pageNum.value, pageSize });
    rows.value = res.data?.rows || [];
    total.value = res.data?.total || 0;
  } catch {
    // 错误信息已由请求工具提示
  } finally {
    loading.value = false;
  }
};

const switchKind = (value: string) => {
  kind.value = value;
  pageNum.value = 1;
  load();
};

const cancel = async (item: MyApplyItem) => {
  try {
    await ElMessageBox.confirm('确定取消这条算力申请吗？', '取消确认', { type: 'warning' });
  } catch {
    return;
  }
  try {
    await cancelComputeApply(item.refId);
    ElMessage.success('已取消');
    load();
  } catch {
    // 错误信息已由请求工具提示
  }
};

watch(
  () => props.initialKind,
  value => {
    if (value !== undefined && value !== kind.value && kinds.some(k => k.value === value)) {
      switchKind(value);
    }
  }
);

onMounted(load);
</script>

<style scoped>
.applies { min-width: 0; }
.ap-seg { display: flex; flex-wrap: wrap; gap: 6px; margin-bottom: 16px; }
.ap-seg button { min-height: 36px; padding: 0 14px; border: 1px solid var(--portal-border); border-radius: 18px; font-size: 13px; color: var(--portal-text-2); background: #fff; cursor: pointer; }
.ap-seg button.on { border-color: var(--primary); color: var(--primary); background: var(--primary-soft); }
.ap-list { display: grid; gap: 10px; min-height: 120px; }
.ap-item { display: grid; gap: 6px; padding: 14px 16px; border: 1px solid var(--portal-border); border-radius: 8px; background: #fff; min-width: 0; }
.ap-top { display: flex; align-items: center; justify-content: space-between; gap: 10px; }
.ap-kind { font-size: 12px; color: var(--portal-text-3); }
.ap-title { font-size: 15px; line-height: 1.6; overflow-wrap: anywhere; }
.ap-meta { display: flex; flex-wrap: wrap; gap: 4px 14px; margin: 0; font-size: 12px; color: var(--portal-text-3); }
.ap-note, .ap-voucher { margin: 0; font-size: 13px; line-height: 1.7; color: var(--portal-text-2); overflow-wrap: anywhere; }
.ap-voucher { color: var(--success); }
.ap-acts { display: flex; justify-content: flex-end; }
.ap-pager { display: flex; justify-content: center; margin-top: 14px; }
.ap-more { display: flex; flex-wrap: wrap; gap: 8px 20px; margin-top: 18px; font-size: 14px; }
.ap-more a { color: var(--primary); }
</style>
