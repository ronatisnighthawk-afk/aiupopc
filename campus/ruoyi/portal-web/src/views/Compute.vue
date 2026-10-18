<template>
  <div>
    <PageHero
      kicker="产品中心"
      title="算力超市"
      desc="智算资源产品化上架，明示卡数、显存、存储与最短租期，按月明码标价，覆盖大模型训练、微调与推理部署。在线提交申请，审核后联系开通。"
    />

    <div class="container">
      <div class="filter-bar">
        <div class="filter-row">
          <span class="filter-label">部署</span>
          <span class="chip" :class="{ active: !deployType }" @click="deployType = ''">全部</span>
          <span
            v-for="item in deployTypes"
            :key="item.value"
            class="chip"
            :class="{ active: deployType === item.value }"
            @click="deployType = item.value"
          >
            {{ item.label }}
          </span>
        </div>
        <div class="filter-row">
          <span class="filter-label">类型</span>
          <span class="chip" :class="{ active: !domestic }" @click="domestic = ''">全部</span>
          <span class="chip" :class="{ active: domestic === 'Y' }" @click="domestic = 'Y'">国产算力</span>
          <span class="chip" :class="{ active: domestic === 'N' }" @click="domestic = 'N'">非国产</span>
          <el-input v-model="keyword" placeholder="搜索型号或名称" clearable class="search-input" />
          <span class="muted result-count">共 {{ filtered.length }} 个规格</span>
        </div>
      </div>

      <div v-loading="loading" class="list-area">
        <div v-if="filtered.length" class="grid grid-3">
          <ComputeCard v-for="item in filtered" :key="item.computeId" :compute="item" @apply="openApply" />
        </div>
        <el-empty v-else-if="!loading" description="暂无符合条件的算力资源" />
      </div>

      <div class="card process">
        <h3>申请流程</h3>
        <div class="steps">
          <div v-for="(step, index) in steps" :key="step.title" class="step">
            <span class="step-no">{{ index + 1 }}</span>
            <div>
              <b>{{ step.title }}</b>
              <p>{{ step.desc }}</p>
            </div>
          </div>
        </div>
      </div>
    </div>

    <ComputeApplyDialog v-model="applyVisible" :compute="applyTarget" />
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue';
import { type ComputeItem, listComputes } from '@/api/portal';
import ComputeApplyDialog from '@/components/ComputeApplyDialog.vue';
import ComputeCard from '@/components/ComputeCard.vue';
import PageHero from '@/components/PageHero.vue';
import { useComputeApply } from '@/composables/useComputeApply';
import { deployTypes } from '@/constants/dicts';

const loading = ref(true);
const all = ref<ComputeItem[]>([]);
const deployType = ref('');
const domestic = ref('');
const keyword = ref('');
const { applyVisible, applyTarget, openApply } = useComputeApply();

const steps = [
  { title: '选择规格', desc: '按训练规模与部署方式选择合适的算力规格' },
  { title: '在线申请', desc: '登录后填写企业信息、数量和租用时长' },
  { title: '运营审核', desc: '运营人员核实需求，并与你确认方案' },
  { title: '开通使用', desc: '审核通过后开通资源，进度可在个人中心查看' }
];

const filtered = computed(() => {
  const kw = keyword.value.trim().toLowerCase();
  return all.value.filter(
    item =>
      (!deployType.value || item.deployType === deployType.value) &&
      (!domestic.value || item.isDomestic === domestic.value) &&
      (!kw || [item.name, item.gpuModel, item.tags].some(value => (value || '').toLowerCase().includes(kw)))
  );
});

onMounted(async () => {
  try {
    const res = await listComputes();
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
  width: 240px;
  max-width: 100%;
  margin-left: 12px;
}

.process {
  padding: 24px 28px;
  margin-bottom: 56px;
}

.process:hover {
  box-shadow: none;
}

.process h3 {
  margin: 0 0 18px;
  font-family: var(--portal-display);
}

.steps {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 20px;
}

.step {
  display: flex;
  gap: 12px;
}

.step-no {
  width: 30px;
  height: 30px;
  border-radius: 50%;
  display: grid;
  place-items: center;
  flex-shrink: 0;
  font-weight: 700;
  color: #fff;
  background: linear-gradient(135deg, var(--c-primary), var(--c-primary-deep));
}

.step b {
  display: block;
  margin: 4px 0 6px;
}

.step p {
  margin: 0;
  font-size: 13px;
  line-height: 1.6;
  color: var(--portal-text-2);
}

@media (max-width: 860px) {
  .steps {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }

  .search-input {
    margin-left: 0;
  }
}
</style>
