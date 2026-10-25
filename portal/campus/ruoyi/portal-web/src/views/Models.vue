<template>
  <div>
    <PageHero
      kicker="产品中心"
      title="模型超市"
      desc="汇聚主流大模型 API 服务，统一接入、统一计价、统一调用。注册一个账号即可调用全部模型，完成学生认证还能领取额度。"
    />

    <div class="container">
      <div class="filter-bar">
        <div class="filter-row">
          <span class="filter-label">类型</span>
          <span class="chip" :class="{ active: !filters.modelType }" @click="filters.modelType = ''">全部</span>
          <span
            v-for="item in modelTypes"
            :key="item.value"
            class="chip"
            :class="{ active: filters.modelType === item.value }"
            @click="filters.modelType = item.value"
          >
            {{ item.label }}
          </span>
        </div>
        <div v-if="vendors.length" class="filter-row">
          <span class="filter-label">厂商</span>
          <span class="chip" :class="{ active: !filters.vendor }" @click="filters.vendor = ''">全部</span>
          <span
            v-for="vendor in vendors"
            :key="vendor"
            class="chip"
            :class="{ active: filters.vendor === vendor }"
            @click="filters.vendor = vendor"
          >
            {{ vendor }}
          </span>
        </div>
        <div class="filter-row">
          <span class="filter-label">搜索</span>
          <el-input v-model="filters.keyword" placeholder="输入模型名称或关键字" clearable class="search-input" />
          <span class="muted result-count">共 {{ filtered.length }} 个模型</span>
        </div>
      </div>

      <div v-loading="loading" class="list-area">
        <div v-if="filtered.length" class="grid grid-4">
          <ModelCard v-for="item in filtered" :key="item.modelId" :model="item" @detail="showDetail" />
        </div>
        <el-empty v-else-if="!loading" description="没有找到符合条件的模型" />
      </div>

      <div class="card access-guide">
        <div>
          <h3>如何调用</h3>
          <ol>
            <li>在个人中心「Token 与 API」获取自动开通的令牌（API Key）</li>
            <li>接口地址填写 <code>{{ site.apiBaseUrl }}</code></li>
            <li>把模型卡片上的模型标识作为 <code>model</code> 参数传入</li>
          </ol>
        </div>
        <el-button type="primary" @click="goKey">获取 API Key</el-button>
      </div>
    </div>

    <el-dialog v-model="detailVisible" :title="current?.displayName || current?.modelName" width="640px" append-to-body>
      <template v-if="current">
        <div class="detail-meta">
          <span v-if="current.vendor" class="tag">{{ current.vendor }}</span>
          <span class="tag">{{ labelOf(modelTypes, current.modelType) || '模型' }}</span>
          <span v-if="current.contextLength" class="tag">上下文 {{ current.contextLength }}</span>
          <code>{{ current.modelName }}</code>
        </div>
        <p class="detail-desc">{{ current.description || '暂无简介' }}</p>
        <div class="detail-price">
          <template v-if="current.inputPrice != null">
            输入 <b>{{ formatPrice(current.inputPrice) }}</b>
            <template v-if="current.outputPrice != null">，输出 <b>{{ formatPrice(current.outputPrice) }}</b></template>
            <span class="muted">（{{ current.priceUnit }}<template v-if="(current.priceNote || '').startsWith('阶梯计价')"> 起</template>）</span>
            <div v-if="(current.priceNote || '').startsWith('阶梯计价')" class="muted">{{ current.priceNote }}</div>
          </template>
          <span v-else class="muted">{{ current.priceNote || '价格以页面公示为准' }}</span>
        </div>
        <div class="code-title">调用示例</div>
        <pre class="code-block">{{ curlExample }}</pre>
      </template>
      <template #footer>
        <el-button @click="copyExample">复制示例</el-button>
        <el-button type="primary" @click="goKey">获取 API Key</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ElMessage } from 'element-plus';
import { computed, onMounted, reactive, ref } from 'vue';
import { useRouter } from 'vue-router';
import { listModels, type ModelItem } from '@/api/portal';
import ModelCard from '@/components/ModelCard.vue';
import PageHero from '@/components/PageHero.vue';
import { site } from '@/config/site';
import { labelOf, modelTypes } from '@/constants/dicts';
import { formatPrice } from '@/utils/format';

const router = useRouter();

const loading = ref(true);
const all = ref<ModelItem[]>([]);
const filters = reactive({ modelType: '', vendor: '', keyword: '' });
const detailVisible = ref(false);
const current = ref<ModelItem | null>(null);

const vendors = computed(() => [...new Set(all.value.map(item => item.vendor).filter(Boolean))]);

const filtered = computed(() => {
  const keyword = filters.keyword.trim().toLowerCase();
  return all.value.filter(
    item =>
      (!filters.modelType || item.modelType === filters.modelType) &&
      (!filters.vendor || item.vendor === filters.vendor) &&
      (!keyword ||
        [item.modelName, item.displayName, item.description, item.tags].some(value =>
          (value || '').toLowerCase().includes(keyword)
        ))
  );
});

const curlExample = computed(() => {
  if (!current.value) {
    return '';
  }
  return [
    `curl ${site.apiBaseUrl}/chat/completions \\`,
    '  -H "Authorization: Bearer sk-你的令牌" \\',
    '  -H "Content-Type: application/json" \\',
    `  -d '{"model": "${current.value.modelName}", "messages": [{"role": "user", "content": "你好"}]}'`
  ].join('\n');
});

const showDetail = (item: ModelItem) => {
  current.value = item;
  detailVisible.value = true;
};

/** 令牌在个人中心「Token 与 API」自动开通（未登录会先去登录） */
const goKey = () => router.push('/user?tab=dev');

const copyExample = async () => {
  try {
    await navigator.clipboard.writeText(curlExample.value);
    ElMessage.success('已复制到剪贴板');
  } catch {
    ElMessage.warning('复制失败，请手动选择复制');
  }
};

onMounted(async () => {
  try {
    const res = await listModels();
    all.value = res.data || [];
  } catch {
    // 错误信息已由请求工具提示
  } finally {
    loading.value = false;
  }
});
</script>

<style scoped>
.search-input {
  width: 320px;
  max-width: 100%;
}

.access-guide {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 24px;
  padding: 24px 28px;
  margin-bottom: 56px;
}

.access-guide h3 {
  margin: 0 0 8px;
}

.access-guide ol {
  margin: 0;
  padding-left: 18px;
  line-height: 1.9;
  color: var(--portal-text-2);
}

.detail-meta {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 8px;
}

.detail-desc {
  line-height: 1.7;
  color: var(--portal-text-2);
}

.detail-price b {
  color: var(--brand-teal);
}

.code-title {
  margin: 18px 0 8px;
  font-weight: 600;
}

.code-block {
  margin: 0;
  padding: 16px;
  border-radius: 10px;
  background: #0f172a;
  color: #e2e8f0;
  font-family: var(--portal-mono);
  font-size: 13px;
  line-height: 1.6;
  white-space: pre-wrap;
  word-break: break-all;
}

@media (max-width: 640px) {
  .access-guide {
    flex-direction: column;
    align-items: flex-start;
  }
}
</style>
