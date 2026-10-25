<template>
  <div class="card" :class="`is-${job.status}`">
    <div class="screen" :style="screenStyle" @click="$emit('open', job)" @mouseenter="hover(true)" @mouseleave="hover(false)">
      <video
        v-if="job.status === 'succeeded' && job.video_url"
        ref="videoRef"
        :src="job.video_url"
        :poster="job.poster_url || undefined"
        muted
        loop
        playsinline
        preload="none"
      ></video>
      <div v-else-if="job.status === 'failed'" class="state state-failed">
        <b>生成失败</b>
        <span>{{ job.error || '未知原因' }}</span>
      </div>
      <div v-else class="state">
        <span class="spinner"></span>
        <b>{{ job.status === 'running' ? '生成中' : '排队中' }}{{ progressText }}</b>
        <span>通常 1–3 分钟出片，可以先去做别的</span>
      </div>
      <span v-if="job.status === 'succeeded'" class="ai-mark" title="本内容由人工智能生成">AI 生成</span>
      <span v-if="job.status === 'succeeded' && job.duration" class="dur">{{ Math.round(job.duration) }}s</span>
      <span v-if="!gallery && job.published" class="pub" :class="{ pending: job.review_status === 'pending' }">
        {{ job.review_status === 'pending' ? '审核中' : '已发布' }}
      </span>
      <span v-else-if="!gallery && job.review_status === 'rejected'" class="pub rejected">未通过</span>
    </div>

    <div class="body">
      <div class="meta">
        <span class="tag">{{ job.mode_label }}</span>
        <span class="tag">{{ job.model_label }}</span>
        <span v-if="job.params?.ratio" class="muted">{{ job.params.ratio === 'adaptive' ? '智能比例' : job.params.ratio }}</span>
        <span v-if="job.params?.resolution" class="muted">{{ job.params.resolution }}</span>
        <span class="time muted">{{ gallery ? job.author : timeAgo(job.created_at) }}</span>
      </div>
      <p class="prompt" :title="job.prompt" @click="job.prompt && copyText(job.prompt)">{{ job.prompt || '（无提示词）' }}</p>
      <p v-if="!gallery && job.review_status === 'rejected' && job.review_note" class="review-note">未通过审核：{{ job.review_note }}</p>

      <div v-if="gallery" class="actions">
        <router-link :to="`/create?from=${job.id}&gallery=1`" class="btn btn-sm btn-primary">做同款</router-link>
      </div>
      <div v-else class="actions">
        <template v-if="job.status === 'succeeded'">
          <a :href="job.video_url" :download="`aiupopc-${job.id}.mp4`" class="btn btn-sm btn-ghost" title="下载">下载</a>
          <button type="button" class="btn btn-sm btn-ghost" :class="{ starred: job.favorite }" @click="toggleFavorite">
            {{ job.favorite ? '★ 已收藏' : '☆ 收藏' }}
          </button>
          <button type="button" class="btn btn-sm btn-ghost" @click="togglePublish">{{ job.published ? '取消发布' : '发布' }}</button>
          <router-link v-if="job.has_last_frame" :to="`/create?extend=${job.id}`" class="btn btn-sm btn-ghost" title="用这段视频的最后一帧作为首帧，接着生成下一段">
            续写
          </router-link>
        </template>
        <button v-if="job.status === 'failed'" type="button" class="btn btn-sm btn-ghost" @click="refresh">刷新状态</button>
        <router-link :to="`/create?from=${job.id}`" class="btn btn-sm btn-ghost">再次生成</router-link>
        <button type="button" class="btn btn-sm btn-ghost btn-danger" @click="remove">删除</button>
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, ref } from 'vue';
import { api } from '@/api';
import { copyText, timeAgo, toast } from '@/store';

const props = defineProps({
  job: { type: Object, required: true },
  gallery: { type: Boolean, default: false }
});
const emit = defineEmits(['open', 'changed', 'removed']);
const videoRef = ref(null);

const progressText = computed(() => (props.job.progress && props.job.progress !== '0%' ? ` ${props.job.progress}` : ''));

const screenStyle = computed(() => {
  const w = props.job.width;
  const h = props.job.height;
  if (w && h) return { aspectRatio: `${w} / ${h}` };
  const ratio = props.job.params?.ratio;
  if (ratio && ratio !== 'adaptive') return { aspectRatio: ratio.replace(':', ' / ') };
  return { aspectRatio: '16 / 9' };
});

const hover = on => {
  const v = videoRef.value;
  if (!v) return;
  if (on) v.play().catch(() => {});
  else {
    v.pause();
  }
};

const toggleFavorite = async () => {
  await api.post(`/api/jobs/${props.job.id}/favorite`, { value: !props.job.favorite });
  emit('changed');
};

const togglePublish = async () => {
  try {
    const res = await api.post(`/api/jobs/${props.job.id}/publish`, { value: !props.job.published });
    if (props.job.published) toast(props.job.review_status === 'pending' ? '已撤回发布申请' : '已从灵感广场撤下', 'success');
    else toast(res.review_status === 'pending' ? '已提交审核，管理员通过后会出现在灵感广场' : '已发布到灵感广场', 'success');
    emit('changed');
  } catch (e) {
    toast(e.message, 'error');
  }
};

const refresh = async () => {
  try {
    await api.post(`/api/jobs/${props.job.id}/refresh`);
    toast('正在重新查询状态');
    emit('changed');
  } catch (e) {
    toast(e.message, 'error');
  }
};

const remove = async () => {
  if (!window.confirm('确定删除这个作品吗？删除后不能恢复。')) return;
  await api.del(`/api/jobs/${props.job.id}`);
  emit('removed', props.job.id);
};
</script>

<style scoped>
.card {
  overflow: hidden;
  border-radius: var(--radius);
  border: 1px solid var(--line);
  background: var(--panel);
  transition: border-color 0.15s, transform 0.15s;
}

.card:hover {
  border-color: var(--line-2);
}

.screen {
  position: relative;
  max-height: 520px;
  background: #07080c;
  cursor: pointer;
  overflow: hidden;
}

.screen video {
  width: 100%;
  height: 100%;
  object-fit: cover;
  display: block;
}

.state {
  position: absolute;
  inset: 0;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 8px;
  padding: 16px;
  text-align: center;
  background:
    radial-gradient(400px 200px at 50% 0%, rgba(79, 140, 255, 0.18), transparent 70%),
    #0a0c12;
}

.state b {
  font-size: 14px;
}

.state span:not(.spinner) {
  font-size: 12px;
  color: var(--text-3);
}

.state-failed b {
  color: var(--danger);
}

.state-failed span {
  max-height: 72px;
  overflow: hidden;
  line-height: 1.5;
}

.dur,
.pub {
  position: absolute;
  bottom: 8px;
  padding: 2px 7px;
  border-radius: 6px;
  font-size: 11px;
  background: rgba(0, 0, 0, 0.6);
}

.dur {
  right: 8px;
}

/* 《人工智能生成合成内容标识办法》：在内容周边添加显著的提示标识 */
.ai-mark {
  position: absolute;
  top: 8px;
  left: 8px;
  padding: 2px 7px;
  border-radius: 6px;
  font-size: 11px;
  color: #fff;
  background: rgba(0, 0, 0, 0.55);
  border: 1px solid rgba(255, 255, 255, 0.25);
  pointer-events: none;
}

.pub {
  left: 8px;
  color: var(--brand-2);
}

.pub.pending {
  color: #f5b544;
}

.pub.rejected {
  color: #ff7a7a;
}

.review-note {
  margin: 4px 0 0;
  font-size: 12px;
  color: #ff7a7a;
}

.body {
  padding: 12px 12px 10px;
}

.meta {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 6px;
  font-size: 12px;
}

.time {
  margin-left: auto;
}

.prompt {
  margin: 8px 0 6px;
  font-size: 13px;
  line-height: 1.6;
  color: var(--text-2);
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
  cursor: copy;
}

.actions {
  display: flex;
  flex-wrap: wrap;
  gap: 2px;
  margin: 0 -6px;
}

.actions .btn-primary {
  margin: 2px 6px;
}

.starred {
  color: var(--warn);
}
</style>
