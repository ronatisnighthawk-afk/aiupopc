<template>
  <div v-loading="loading" class="token-panel">
    <template v-if="token">
      <div class="stats">
        <div class="stat">
          <span>可用余额</span>
          <b>¥{{ money(token.balance) }}</b>
        </div>
        <div class="stat">
          <span>累计消耗</span>
          <b>¥{{ money(token.used) }}</b>
        </div>
        <div class="stat">
          <span>调用次数</span>
          <b>{{ token.requestCount ?? 0 }}</b>
        </div>
      </div>

      <div class="rows">
        <div class="row">
          <span class="row-label">API Key</span>
          <code>{{ token.keyMasked }}</code>
          <el-button size="small" :loading="copying" @click="copyKey">复制完整令牌</el-button>
        </div>
        <div class="row">
          <span class="row-label">接口地址</span>
          <code>{{ site.apiBaseUrl }}</code>
          <el-button size="small" @click="copy(site.apiBaseUrl)">复制</el-button>
        </div>
      </div>
      <p class="hint">
        {{ site.tokenNote }}
      </p>
      <div class="acts">
        <a :href="site.tokenConsoleUrl" target="_blank" rel="noopener" class="el-button el-button--primary">进入 Token 超市 ↗</a>
        <a v-if="site.studioUrl" :href="site.studioUrl" target="_blank" rel="noopener" class="el-button el-button--primary">打开 AIGC 创作平台 ↗</a>
        <router-link to="/developer" class="el-button">查看接入文档</router-link>
      </div>

      <template v-if="showLogs">
      <h4>最近消耗</h4>
      <el-table :data="logs" size="small" empty-text="还没有消耗记录">
        <el-table-column prop="time" label="时间" width="170" />
        <el-table-column prop="model" label="模型" min-width="160" show-overflow-tooltip />
        <el-table-column prop="content" label="说明" min-width="200" show-overflow-tooltip />
        <el-table-column label="消耗（元）" width="110" align="right">
          <template #default="{ row }">{{ row.amount }}</template>
        </el-table-column>
      </el-table>
      <div class="pager">
        <el-button size="small" :disabled="page <= 1" @click="loadLogs(page - 1)">上一页</el-button>
        <span class="muted">第 {{ page }} 页</span>
        <el-button size="small" :disabled="logs.length < 10" @click="loadLogs(page + 1)">下一页</el-button>
      </div>
      </template>
    </template>
    <el-empty v-else-if="!loading" :description="error || 'AI 账号暂未开通'" />
  </div>
</template>

<script setup lang="ts">
import { ElMessage } from 'element-plus';
import { onMounted, ref } from 'vue';
import { getMyToken, getMyTokenKey, listMyTokenLogs, type MyToken, type TokenLog } from '@/api/portal';
import { site } from '@/config/site';

/** showLogs：显示最近消耗（公共 AI 平台把消耗放在「用量」标签里，这里不再重复） */
const props = withDefaults(defineProps<{ showLogs?: boolean }>(), { showLogs: true });

const loading = ref(true);
const copying = ref(false);
const token = ref<MyToken | null>(null);
const logs = ref<TokenLog[]>([]);
const page = ref(1);
const error = ref('');

const money = (value?: number) => {
  const n = Number(value || 0);
  return n >= 100 ? n.toFixed(0) : n.toFixed(2);
};

const copy = async (text: string) => {
  try {
    await navigator.clipboard.writeText(text);
    ElMessage.success('已复制');
  } catch {
    ElMessage.warning('复制失败，请手动选择复制');
  }
};

const copyKey = async () => {
  copying.value = true;
  try {
    const res = await getMyTokenKey();
    await copy(res.data.key);
  } finally {
    copying.value = false;
  }
};

const loadLogs = async (p: number) => {
  try {
    const res = await listMyTokenLogs(p);
    logs.value = res.data || [];
    page.value = p;
  } catch {
    // 错误信息已由请求工具提示
  }
};

onMounted(async () => {
  try {
    const res = await getMyToken();
    token.value = res.data;
    if (props.showLogs) {
      await loadLogs(1);
    }
  } catch (e: any) {
    error.value = e?.message || '';
  } finally {
    loading.value = false;
  }
});
</script>

<style scoped>
.token-panel {
  min-height: 200px;
  padding: 4px 0;
}

.stats {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 12px;
  margin-bottom: 18px;
}

.stat {
  display: flex;
  flex-direction: column;
  gap: 4px;
  padding: 14px 16px;
  border-radius: 8px;
  background: var(--c-soft);
}

.stat span {
  font-size: 13px;
  color: var(--portal-text-3);
}

.stat b {
  font-size: 24px;
  color: var(--c-primary-deep);
}

.rows {
  display: grid;
  gap: 10px;
}

.row {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 10px;
}

.row-label {
  width: 70px;
  font-size: 13px;
  color: var(--portal-text-2);
}

.hint {
  margin: 14px 0;
  font-size: 13px;
  line-height: 1.7;
  color: var(--portal-text-3);
}

.acts {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
  margin-bottom: 22px;
}

.acts .el-button {
  text-decoration: none;
  margin-left: 0;
}

h4 {
  margin: 0 0 10px;
  font-size: 15px;
}

.pager {
  display: flex;
  align-items: center;
  justify-content: flex-end;
  gap: 12px;
  margin-top: 10px;
  font-size: 13px;
}

@media (max-width: 640px) {
  .stats {
    grid-template-columns: minmax(0, 1fr);
  }
}

.stat { border-radius: 6px; border-left: 2px solid var(--portal-border); background: var(--surface-subtle); } .stat b { font-variant-numeric: tabular-nums; font-weight: 600; color: var(--portal-text); } .row code { overflow-wrap: anywhere; word-break: break-all; }
</style>
