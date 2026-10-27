<template>
  <div>
    <PageHero
      kicker="产品中心"
      title="智能体广场"
      :desc="site.agentsDesc"
    />

    <div class="container">
      <div class="filter-bar">
        <div class="filter-row">
          <span class="filter-label">分类</span>
          <span class="chip" :class="{ active: !category }" @click="category = ''">全部</span>
          <span
            v-for="item in usedCategories"
            :key="item.value"
            class="chip"
            :class="{ active: category === item.value }"
            @click="category = item.value"
          >
            {{ item.label }}
          </span>
        </div>
        <div class="filter-row">
          <span class="filter-label">搜索</span>
          <el-input v-model="keyword" placeholder="输入智能体名称或关键字" clearable class="search-input" />
          <span class="muted result-count">{{ loading ? '加载中…' : `共 ${filtered.length} 个智能体` }}</span>
        </div>
      </div>

      <div v-loading="loading" class="list-area">
        <div v-if="filtered.length" class="grid grid-4">
          <AgentCard v-for="item in filtered" :key="item.agentId" :agent="item" @open="openAgent" />
        </div>
        <el-empty v-else-if="!loading" description="没有找到符合条件的智能体" />
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue';
import { type AgentItem, listAgents } from '@/api/portal';
import AgentCard from '@/components/AgentCard.vue';
import PageHero from '@/components/PageHero.vue';
import { useAgentOpen } from '@/composables/useAgentOpen';
import { site } from '@/config/site';
import { agentCategories } from '@/constants/dicts';

const loading = ref(true);
const all = ref<AgentItem[]>([]);
const category = ref('');
const keyword = ref('');
const openAgent = useAgentOpen();

const usedCategories = computed(() => agentCategories.filter(item => all.value.some(agent => agent.category === item.value)));

const filtered = computed(() => {
  const kw = keyword.value.trim().toLowerCase();
  return all.value.filter(
    item =>
      (!category.value || item.category === category.value) &&
      (!kw || [item.name, item.description, item.tags].some(value => (value || '').toLowerCase().includes(kw)))
  );
});

onMounted(async () => {
  try {
    const res = await listAgents();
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
</style>
