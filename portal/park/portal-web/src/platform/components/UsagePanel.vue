<template>
  <div class="usage">
    <div v-loading="loading" class="u-stats">
      <div class="u-stat">
        <span>累计消耗</span>
        <b>¥{{ money(token?.used) }}</b>
      </div>
      <div class="u-stat">
        <span>调用次数</span>
        <b>{{ token?.requestCount ?? 0 }}</b>
      </div>
      <div class="u-stat">
        <span>可用余额</span>
        <b>¥{{ money(token?.balance) }}</b>
      </div>
    </div>
    <p class="u-hint">模型 API 调用和 AIGC 创作都记在这里，先扣券、后扣余额；更细的明细可以进 Token 超市查看。</p>

    <h4>消耗明细</h4>
    <el-table v-loading="logsLoading" :data="logs" size="small" empty-text="还没有消耗记录">
      <el-table-column prop="time" label="时间" width="170" />
      <el-table-column prop="model" label="模型" min-width="150" show-overflow-tooltip />
      <el-table-column prop="content" label="说明" min-width="180" show-overflow-tooltip />
      <el-table-column label="消耗（元）" width="110" align="right">
        <template #default="{ row }">{{ row.amount }}</template>
      </el-table-column>
    </el-table>
    <div class="u-pager">
      <el-button size="small" :disabled="page <= 1" @click="loadLogs(page - 1)">上一页</el-button>
      <span class="muted">第 {{ page }} 页</span>
      <el-button size="small" :disabled="logs.length < 10" @click="loadLogs(page + 1)">下一页</el-button>
    </div>
    <div class="u-acts">
      <a :href="site.tokenConsoleUrl" target="_blank" rel="noopener" class="el-button">进入 Token 超市看用量 ↗</a>
    </div>
  </div>
</template>

<script setup lang="ts">
import { onMounted, ref } from 'vue';
import { getMyToken, listMyTokenLogs, type MyToken, type TokenLog } from '@/api/portal';
import { site } from '@/config/site';

const loading = ref(true);
const logsLoading = ref(false);
const token = ref<MyToken | null>(null);
const logs = ref<TokenLog[]>([]);
const page = ref(1);

const money = (value?: number | string | null) => {
  const n = Number(value || 0);
  return n >= 100 ? n.toFixed(0) : n.toFixed(2);
};

const loadLogs = async (p: number) => {
  logsLoading.value = true;
  try {
    logs.value = (await listMyTokenLogs(p)).data || [];
    page.value = p;
  } catch {
    // 错误信息已由请求工具提示
  } finally {
    logsLoading.value = false;
  }
};

onMounted(async () => {
  try {
    token.value = (await getMyToken()).data;
  } catch {
    // 错误信息已由请求工具提示
  } finally {
    loading.value = false;
  }
  await loadLogs(1);
});
</script>

<style scoped>
.usage { min-width: 0; }
.u-stats { display: grid; grid-template-columns: repeat(3, minmax(0, 1fr)); gap: 12px; }
.u-stat { display: flex; flex-direction: column; gap: 4px; padding: 14px 16px; border-radius: 6px; border-left: 2px solid var(--portal-border); background: var(--surface-subtle, var(--c-soft)); }
.u-stat span { font-size: 13px; color: var(--portal-text-3); }
.u-stat b { font-size: 24px; font-weight: 600; font-variant-numeric: tabular-nums; color: var(--portal-text); }
.u-hint { margin: 12px 0 18px; font-size: 13px; line-height: 1.7; color: var(--portal-text-3); }
h4 { margin: 0 0 10px; font-size: 15px; }
.u-pager { display: flex; align-items: center; justify-content: flex-end; gap: 12px; margin-top: 10px; font-size: 13px; }
.u-acts { margin-top: 16px; }
.u-acts .el-button { text-decoration: none; }
@media (max-width: 640px) {
  .u-stats { grid-template-columns: minmax(0, 1fr); }
}
</style>
