<template>
  <div class="page">
    <div class="page-head">
      <div>
        <h1>消耗记录</h1>
        <p>AIGC 创作、AI 帮写、分镜拆解都从你的模型 API 账户扣费，与 API 调用共用余额。</p>
      </div>
      <a :href="couponUrl" target="_blank" rel="noopener" class="btn btn-primary">{{ copy.wallet }} ↗</a>
    </div>

    <div class="cards">
      <div class="stat panel">
        <span class="muted">当前余额</span>
        <b>¥{{ yuan(state.user?.balance?.balance) }}</b>
      </div>
      <div class="stat panel">
        <span class="muted">累计消耗</span>
        <b>¥{{ yuan(state.user?.balance?.used) }}</b>
      </div>
      <div class="stat panel">
        <span class="muted">调用次数</span>
        <b>{{ state.user?.balance?.requestCount ?? 0 }}</b>
      </div>
    </div>

    <div class="panel table-wrap">
      <table>
        <thead>
          <tr>
            <th>时间</th>
            <th>模型</th>
            <th>说明</th>
            <th class="right">消耗（元）</th>
          </tr>
        </thead>
        <tbody>
          <tr v-for="(row, i) in rows" :key="i">
            <td>{{ row.time }}</td>
            <td>{{ row.model }}</td>
            <td class="muted desc" :title="row.content">{{ row.content || '—' }}</td>
            <td class="right">{{ row.amount }}</td>
          </tr>
          <tr v-if="!rows.length && !loading">
            <td colspan="4" class="empty">还没有消耗记录</td>
          </tr>
        </tbody>
      </table>
      <div class="pager">
        <button type="button" class="btn btn-sm" :disabled="page <= 1 || loading" @click="go(page - 1)">上一页</button>
        <span class="muted">第 {{ page }} 页</span>
        <button type="button" class="btn btn-sm" :disabled="rows.length < 20 || loading" @click="go(page + 1)">下一页</button>
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue';
import { api } from '@/api';
import { copy, refreshBalance, state, toast, yuan } from '@/store';

const rows = ref([]);
const page = ref(1);
const loading = ref(false);
const couponUrl = computed(() => `${state.portalUrl || ''}/user?tab=dev`);

const go = async p => {
  loading.value = true;
  try {
    rows.value = (await api.get(`/api/usage?page=${p}`)).rows;
    page.value = p;
  } catch (e) {
    toast(e.message, 'error');
  } finally {
    loading.value = false;
  }
};

onMounted(() => {
  refreshBalance();
  go(1);
});
</script>

<style scoped>
.cards {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 14px;
  margin-bottom: 18px;
}

.stat {
  display: flex;
  flex-direction: column;
  gap: 6px;
  padding: 18px;
}

.stat b {
  font-size: 26px;
}

.table-wrap {
  overflow: auto;
}

table {
  width: 100%;
  border-collapse: collapse;
  font-size: 13px;
}

th,
td {
  padding: 12px 16px;
  text-align: left;
  border-bottom: 1px solid var(--line);
}

th {
  font-weight: 500;
  color: var(--text-2);
  background: var(--bg-2);
}

tbody tr:hover { background: var(--brand-soft); }

.right {
  text-align: right;
}

.desc {
  max-width: 420px;
  overflow: hidden;
  white-space: nowrap;
  text-overflow: ellipsis;
}

.pager {
  display: flex;
  align-items: center;
  justify-content: flex-end;
  gap: 12px;
  padding: 12px 16px;
}

@media (max-width: 760px) {
  .cards {
    grid-template-columns: 1fr;
  }
}
</style>
