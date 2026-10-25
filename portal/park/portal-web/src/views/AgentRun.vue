<template>
  <div class="agent-run">
    <div class="run-bar">
      <div class="container run-bar-inner">
        <el-button text @click="router.push('/agents')">← 返回智能体广场</el-button>
        <div v-if="agent" class="run-title">
          <span class="run-icon">{{ isImage(agent.icon) ? '🤖' : agent.icon || '🤖' }}</span>
          <div class="run-text">
            <b>{{ agent.name }}</b>
            <span class="muted">{{ agent.description }}</span>
          </div>
        </div>
        <el-button v-if="agent?.appUrl" @click="openInNewWindow">新窗口打开</el-button>
      </div>
    </div>

    <div v-loading="loading" class="run-body">
      <iframe
        v-if="agent?.appUrl && allowed"
        :src="agent.appUrl"
        class="run-frame"
        allow="clipboard-write; microphone"
        title="智能体"
      ></iframe>
      <el-empty v-else-if="!loading && agent && !agent.appUrl" description="该智能体即将上线，敬请期待" />
      <el-empty v-else-if="!loading && !agent" description="智能体不存在或已下架" />
    </div>
  </div>
</template>

<script setup lang="ts">
import { ElMessage } from 'element-plus';
import { onMounted, ref } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import { type AgentItem, getAgent } from '@/api/portal';
import { isLoggedIn } from '@/store/user';
import { isImage } from '@/utils/format';

const route = useRoute();
const router = useRouter();
const agent = ref<AgentItem | null>(null);
const loading = ref(true);
const allowed = ref(false);

const openInNewWindow = () => {
  if (agent.value?.appUrl) {
    window.open(agent.value.appUrl, '_blank', 'noopener');
  }
};

onMounted(async () => {
  try {
    const res = await getAgent(String(route.params.id));
    agent.value = res.data;
    if (res.data.needLogin === 'Y' && !isLoggedIn()) {
      ElMessage.warning('请先登录后体验');
      router.replace({ path: '/login', query: { redirect: route.fullPath } });
      return;
    }
    allowed.value = true;
  } catch {
    agent.value = null;
  } finally {
    loading.value = false;
  }
});
</script>

<style scoped>
.run-bar {
  background: #fff;
  border-bottom: 1px solid var(--portal-border);
}

.run-bar-inner {
  min-height: 72px;
  display: flex;
  align-items: center;
  gap: 20px;
}

.run-title {
  flex: 1;
  min-width: 0;
  display: flex;
  align-items: center;
  gap: 12px;
}

.run-icon {
  width: 40px;
  height: 40px;
  border-radius: 8px;
  display: grid;
  place-items: center;
  font-size: 22px;
  background: var(--surface-subtle);
  flex-shrink: 0;
}

.run-text {
  min-width: 0;
  display: flex;
  flex-direction: column;
  gap: 2px;
}

.run-text span {
  font-size: 13px;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.run-body {
  height: calc(100vh - 64px - 73px);
  min-height: 480px;
  display: flex;
  justify-content: center;
}

.run-frame {
  width: 100%;
  height: 100%;
  border: 0;
  display: block;
  background: #fff;
}

.run-body :deep(.el-empty) {
  margin: auto;
}

.run-body { height: calc(100dvh - 76px - 73px); } @media (max-width: 640px) { .run-bar-inner { min-height: 80px; gap: 12px; flex-wrap: wrap; padding-top: 12px; padding-bottom: 12px; } .run-body { height: calc(100dvh - 68px - 100px); } }
</style>
