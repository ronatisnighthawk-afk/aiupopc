<template>
  <div class="messages">
    <div class="ms-bar">
      <div class="ms-seg" role="group" aria-label="筛选消息">
        <button v-for="f in filters" :key="f.value" type="button" :class="{ on: filter === f.value }" :aria-pressed="filter === f.value" @click="switchFilter(f.value)">
          {{ f.label }}<em v-if="f.value === 'unread' && unreadCount > 0">{{ unreadCount > 99 ? '99+' : unreadCount }}</em>
        </button>
      </div>
      <el-button link type="primary" :disabled="unreadCount === 0" :loading="markingAll" @click="readAll">全部标为已读</el-button>
    </div>

    <div v-loading="loading" class="ms-list">
      <article
        v-for="item in rows"
        :key="item.messageId"
        class="ms-item"
        :class="{ unread: item.readFlag === '0', clickable: !!item.link }"
        :tabindex="item.link ? 0 : -1"
        @click="open(item)"
        @keydown.enter="open(item)"
      >
        <div class="ms-top">
          <span class="ms-kind">
            <i v-if="item.readFlag === '0'" class="ms-dot" aria-label="未读"></i>{{ item.category === 'wallet' ? '钱包与券' : '申请进度' }}
          </span>
          <time class="ms-time">{{ (item.createTime || '').slice(0, 16) }}</time>
        </div>
        <b class="ms-title">{{ item.title }}</b>
        <p v-if="item.content" class="ms-content">{{ item.content }}</p>
        <div class="ms-acts">
          <el-button v-if="item.readFlag === '0'" link @click.stop="markRead(item)">标为已读</el-button>
          <el-button v-if="item.link" link type="primary" @click.stop="open(item)">查看 →</el-button>
        </div>
      </article>
      <el-empty v-if="!loading && !rows.length" :image-size="72" :description="filter === 'unread' ? '没有未读消息' : '还没有消息'" />
    </div>

    <div v-if="total > pageSize" class="ms-pager">
      <el-pagination v-model:current-page="pageNum" :page-size="pageSize" :total="total" layout="prev, pager, next" @current-change="load" />
    </div>
    <p class="ms-tip">审核结果、申请进度、券到账和快到期提醒都会发到这里，园区版、校园版的申请也在这里看。</p>
  </div>
</template>

<script setup lang="ts">
import { ElMessage } from 'element-plus';
import { onMounted, ref } from 'vue';
import { useRouter } from 'vue-router';
import { listMyMessages, type MessageItem, readAllMessages, readMessage } from '../api';
import { refreshUnread, unreadCount } from '../unread';

const router = useRouter();
const filters = [
  { value: '', label: '全部' },
  { value: 'unread', label: '未读' },
  { value: 'apply', label: '申请进度' },
  { value: 'wallet', label: '钱包与券' }
];

const filter = ref('');
const rows = ref<MessageItem[]>([]);
const total = ref(0);
const pageNum = ref(1);
const pageSize = 10;
const loading = ref(false);
const markingAll = ref(false);

const load = async () => {
  loading.value = true;
  try {
    const res = await listMyMessages({
      category: filter.value === 'apply' || filter.value === 'wallet' ? filter.value : undefined,
      unread: filter.value === 'unread' || undefined,
      pageNum: pageNum.value,
      pageSize
    });
    rows.value = res.data?.rows || [];
    total.value = res.data?.total || 0;
  } catch {
    // 错误信息已由请求工具提示
  } finally {
    loading.value = false;
  }
  refreshUnread();
};

const switchFilter = (value: string) => {
  filter.value = value;
  pageNum.value = 1;
  load();
};

const markRead = async (item: MessageItem) => {
  if (item.readFlag !== '0') {
    return;
  }
  try {
    await readMessage(item.messageId);
    item.readFlag = '1';
    unreadCount.value = Math.max(0, unreadCount.value - 1);
  } catch {
    // 错误信息已由请求工具提示
  }
};

const open = async (item: MessageItem) => {
  await markRead(item);
  if (item.link) {
    router.push(item.link);
  }
};

const readAll = async () => {
  markingAll.value = true;
  try {
    const res = await readAllMessages();
    ElMessage.success(res.data ? `已把 ${res.data} 条标为已读` : '没有未读消息');
    await load();
  } catch {
    // 错误信息已由请求工具提示
  } finally {
    markingAll.value = false;
  }
};

onMounted(load);
</script>

<style scoped>
.messages { min-width: 0; }
.ms-bar { display: flex; flex-wrap: wrap; align-items: center; justify-content: space-between; gap: 10px; margin-bottom: 16px; }
.ms-seg { display: flex; flex-wrap: wrap; gap: 6px; min-width: 0; }
.ms-seg button { display: inline-flex; align-items: center; gap: 6px; min-height: 36px; padding: 0 14px; border: 1px solid var(--portal-border); border-radius: 18px; font-size: 13px; color: var(--portal-text-2); background: #fff; cursor: pointer; }
.ms-seg button.on { border-color: var(--primary); color: var(--primary); background: var(--primary-soft); }
.ms-seg em { min-width: 18px; padding: 0 5px; border-radius: 9px; font-size: 12px; font-style: normal; line-height: 18px; color: #fff; background: var(--el-color-danger, #f56c6c); }
.ms-list { display: grid; gap: 10px; min-height: 120px; }
.ms-item { display: grid; gap: 6px; padding: 14px 16px; border: 1px solid var(--portal-border); border-radius: 8px; background: #fff; min-width: 0; }
.ms-item.clickable { cursor: pointer; }
.ms-item.clickable:hover { border-color: var(--primary); }
.ms-item.unread { background: var(--primary-soft); }
.ms-top { display: flex; align-items: center; justify-content: space-between; gap: 10px; }
.ms-kind { display: inline-flex; align-items: center; gap: 6px; font-size: 12px; color: var(--portal-text-3); }
.ms-dot { width: 8px; height: 8px; border-radius: 50%; background: var(--el-color-danger, #f56c6c); }
.ms-time { font-size: 12px; color: var(--portal-text-3); white-space: nowrap; }
.ms-title { font-size: 15px; line-height: 1.6; overflow-wrap: anywhere; }
.ms-item:not(.unread) .ms-title { font-weight: 500; }
.ms-content { margin: 0; font-size: 13px; line-height: 1.7; color: var(--portal-text-2); overflow-wrap: anywhere; }
.ms-acts { display: flex; justify-content: flex-end; gap: 12px; }
.ms-acts .el-button { margin-left: 0; }
.ms-pager { display: flex; justify-content: center; margin-top: 14px; }
.ms-tip { margin: 18px 0 0; font-size: 12px; line-height: 1.7; color: var(--portal-text-3); }
</style>
