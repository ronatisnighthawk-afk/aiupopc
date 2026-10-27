<template>
  <div class="card agent-card" :class="agent.appUrl ? 'card--lift' : 'agent-card--soon'">
    <div class="agent-top">
      <img v-if="isImage(agent.icon)" :src="agent.icon" class="agent-icon" alt="" />
      <div v-else class="agent-icon agent-icon--emoji">{{ agent.icon || '🤖' }}</div>
      <div class="agent-title">
        <div class="agent-name">{{ agent.name }}</div>
        <span class="tag">{{ labelOf(agentCategories, agent.category) || '智能体' }}</span>
      </div>
    </div>

    <p class="agent-desc">{{ agent.description || '暂无简介' }}</p>

    <div class="agent-tags">
      <span v-for="tag in splitTags(agent.tags).slice(0, 3)" :key="tag" class="mini-tag">{{ tag }}</span>
    </div>

    <div class="agent-foot">
      <!-- 还没上线的不显示体验次数，免得和「即将上线」对不上 -->
      <template v-if="agent.appUrl">
        <span class="muted">{{ agent.viewCount || 0 }} 次体验</span>
        <el-button type="primary" size="small" @click="emit('open', agent)">立即体验</el-button>
      </template>
      <span v-else class="soon-note">即将上线，敬请期待</span>
    </div>
  </div>
</template>

<script setup lang="ts">
import type { AgentItem } from '@/api/portal';
import { agentCategories, labelOf, splitTags } from '@/constants/dicts';
import { isImage } from '@/utils/format';

defineProps<{ agent: AgentItem }>();
const emit = defineEmits<{ (e: 'open', agent: AgentItem): void }>();
</script>

<style scoped>
.agent-card {
  height: 100%;
  padding: 20px;
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.agent-top {
  display: flex;
  align-items: center;
  gap: 12px;
}

.agent-icon {
  width: 52px;
  height: 52px;
  border-radius: 8px;
  object-fit: cover;
  flex-shrink: 0;
}

.agent-icon--emoji {
  display: grid;
  place-items: center;
  font-size: 28px;
  background: var(--surface-subtle);
}

.agent-title {
  min-width: 0;
  display: flex;
  flex-direction: column;
  align-items: flex-start;
  gap: 4px;
}

.agent-name {
  max-width: 100%;
  font-size: 16px;
  font-weight: 600;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.agent-desc {
  margin: 0;
  min-height: 42px;
  font-size: 13px;
  line-height: 1.6;
  color: var(--portal-text-2);
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

.agent-tags {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
  min-height: 22px;
}

.agent-card--soon .agent-icon {
  opacity: 0.7;
}

.soon-note {
  color: var(--portal-text-3);
}

.agent-foot {
  margin-top: auto;
  padding-top: 12px;
  border-top: 1px solid var(--portal-border);
  display: flex;
  align-items: center;
  justify-content: space-between;
  font-size: 13px;
}
</style>
