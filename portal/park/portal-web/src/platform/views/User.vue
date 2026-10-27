<template>
  <div>
    <PageHero kicker="我的" :title="displayName" desc="一个账号、一个钱包：余额与券、API 令牌、用量、AIGC 作品、各类申请和消息都在这里，园区版、校园版通用。" />

    <div class="container user-page">
      <div class="card user-card">
        <el-tabs ref="tabsRef" v-model="tab">
          <el-tab-pane label="钱包与券" name="wallet">
            <WalletPanel v-if="tab === 'wallet'" />
          </el-tab-pane>

          <el-tab-pane label="Token 与 API" name="dev">
            <template v-if="tab === 'dev'">
              <p class="tab-tip">
                充值、兑换码和券在「<a href="#" @click.prevent="tab = 'wallet'">钱包与券</a>」；调用明细在「<a href="#" @click.prevent="tab = 'usage'">用量</a>」。
              </p>
              <TokenPanel :show-logs="false" />
            </template>
          </el-tab-pane>

          <el-tab-pane label="用量" name="usage">
            <UsagePanel v-if="tab === 'usage'" />
          </el-tab-pane>

          <el-tab-pane label="我的作品" name="works">
            <WorksPanel v-if="tab === 'works'" />
          </el-tab-pane>

          <el-tab-pane label="我的申请" name="apply">
            <ApplyPanel v-if="tab === 'apply'" :initial-kind="applyKind" />
          </el-tab-pane>

          <el-tab-pane name="messages">
            <template #label>
              <span class="tab-label">消息<em v-if="unreadCount > 0" class="tab-badge">{{ unreadCount > 99 ? '99+' : unreadCount }}</em></span>
            </template>
            <MessagePanel v-if="tab === 'messages'" />
          </el-tab-pane>
        </el-tabs>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import type { TabsInstance } from 'element-plus';
import { computed, onBeforeUnmount, onMounted, ref, watch } from 'vue';
import { useRoute } from 'vue-router';
import PageHero from '@/components/PageHero.vue';
import TokenPanel from '@/components/TokenPanel.vue';
import { userState } from '@/store/user';
import ApplyPanel from '../components/ApplyPanel.vue';
import MessagePanel from '../components/MessagePanel.vue';
import UsagePanel from '../components/UsagePanel.vue';
import WalletPanel from '../components/WalletPanel.vue';
import WorksPanel from '../components/WorksPanel.vue';
import { unreadCount } from '../unread';

const route = useRoute();
const tabs = ['wallet', 'dev', 'usage', 'works', 'apply', 'messages'];
/** 旧链接里的申请类标签（office / compute / coop）都并进「我的申请」，并按类型筛好 */
const legacyApplyTabs: Record<string, string> = { office: 'office', compute: 'compute', coop: 'coop' };

const tabOf = (value: unknown) => {
  const name = String(value || '');
  if (tabs.includes(name)) {
    return name;
  }
  return legacyApplyTabs[name] ? 'apply' : 'wallet';
};

const tabsRef = ref<TabsInstance>();
const tab = ref(tabOf(route.query.tab));
const applyKind = ref(legacyApplyTabs[String(route.query.tab || '')] || String(route.query.kind || ''));
const displayName = computed(() => userState.nickName || userState.userName || '我的账号');

watch(
  () => [route.query.tab, route.query.kind],
  ([value, kind]) => {
    if (typeof value === 'string') {
      tab.value = tabOf(value);
      applyKind.value = legacyApplyTabs[value] || (typeof kind === 'string' ? kind : '');
    }
  }
);

// 手机上标签放不下时，Element Plus 首次渲染还没算出标签栏要滚动就去滚选中的标签，结果没滚：
// 从铃铛直接打开「消息」（最后一个标签）时，选中的标签在屏幕外。标签栏尺寸一变（首次布局、未读角标出现、转屏）就再滚一次。
// Element Plus 也是在尺寸变化后的下一帧才算出能不能滚，所以隔两帧再滚，保证排在它后面。
let navObserver: ResizeObserver | undefined;
const scrollToActiveTab = () => tabsRef.value?.tabNavRef?.scrollToActiveTab();
onMounted(() => {
  const nav = tabsRef.value?.$el?.querySelector('.el-tabs__nav');
  if (nav) {
    navObserver = new ResizeObserver(() => requestAnimationFrame(() => requestAnimationFrame(scrollToActiveTab)));
    navObserver.observe(nav);
  }
});
onBeforeUnmount(() => navObserver?.disconnect());
</script>

<style scoped>
.user-page {
  padding-top: 28px;
}

.user-card {
  padding: 8px 24px 24px;
  min-width: 0;
}

.tab-tip {
  margin: 0 0 16px;
  font-size: 13px;
  color: var(--portal-text-3);
}

.tab-tip a {
  color: var(--primary);
}

.tab-label {
  display: inline-flex;
  align-items: center;
  gap: 4px;
}

.tab-badge {
  min-width: 18px;
  padding: 0 5px;
  border-radius: 9px;
  font-size: 12px;
  font-style: normal;
  line-height: 18px;
  text-align: center;
  color: #fff;
  background: var(--el-color-danger, #f56c6c);
}

@media (max-width: 900px) {
  .user-card {
    padding: 4px 12px 16px;
  }
}
</style>
