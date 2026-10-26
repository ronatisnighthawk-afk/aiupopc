<template>
  <div class="card" :class="`is-${job.status}`">
    <div class="screen" :style="screenStyle" role="button" tabindex="0" aria-label="查看作品详情" @click="$emit('open', job)" @keydown.enter="$emit('open', job)" @keydown.space.prevent="$emit('open', job)" @mouseenter="hover(true)" @mouseleave="hover(false)">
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
      <div v-else-if="job.status === 'succeeded'" class="state">
        <b>生成已完成</b>
        <span>视频暂不可用，请打开详情查看</span>
      </div>
      <div v-else class="state">
        <span class="spinner"></span>
        <b>{{ job.status === 'running' ? '生成中' : '排队中' }}{{ progressText }}</b>
        <span>状态会自动更新，可以稍后回来查看</span>
      </div>
      <span v-if="job.status === 'succeeded'" class="ai-mark" title="本内容由人工智能生成">AI 生成</span>
      <span v-if="job.status === 'succeeded' && job.duration" class="dur">{{ Math.round(job.duration) }}s</span>
      <span v-if="!gallery && job.published" class="pub" :class="{ pending: job.review_status === 'pending' }">
        {{ showroomName ? `${showroomName} · ` : '' }}{{ job.review_status === 'pending' ? '审核中' : '已公开' }}
      </span>
      <span v-else-if="!gallery && job.review_status === 'rejected'" class="pub rejected">未通过</span>
    </div>

    <div class="body">
      <div class="meta">
        <span v-if="!gallery" class="job-status" :class="`status-${job.status}`">{{ job.status === 'succeeded' ? '已完成' : job.status === 'failed' ? '生成失败' : job.status === 'running' ? '生成中' : '排队中' }}</span>
        <span class="tag">{{ job.mode_label }}</span>
        <span class="tag">{{ job.model_label }}</span>
        <span v-if="job.params?.ratio" class="muted">{{ job.params.ratio === 'adaptive' ? '智能比例' : job.params.ratio }}</span>
        <span v-if="job.params?.resolution" class="muted">{{ job.params.resolution }}</span>
        <span class="time muted">{{ gallery ? job.author : timeAgo(job.created_at) }}</span>
      </div>
      <p class="prompt" :title="job.prompt" role="button" tabindex="0" aria-label="复制作品提示词" @click="job.prompt && copyText(job.prompt)" @keydown.enter="job.prompt && copyText(job.prompt)" @keydown.space.prevent="job.prompt && copyText(job.prompt)">{{ job.prompt || '（无提示词）' }}</p>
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
          <button type="button" class="btn btn-sm btn-ghost" @click="togglePublish">{{ job.published ? '取消发布' : '发布到作品展厅' }}</button>
          <router-link v-if="job.has_last_frame" :to="`/create?extend=${job.id}`" class="btn btn-sm btn-ghost" title="用这段视频的最后一帧作为首帧，接着生成下一段">
            续写
          </router-link>
        </template>
        <button v-if="job.status === 'failed'" type="button" class="btn btn-sm btn-ghost" @click="refresh">刷新状态</button>
        <router-link :to="`/create?from=${job.id}`" class="btn btn-sm btn-ghost">再次生成</router-link>
        <button type="button" class="btn btn-sm btn-ghost btn-danger" @click="remove">删除</button>
      </div>
      <!-- AI 平台的用户：选发布到哪个门户的作品展厅 -->
      <div v-if="choosing" class="pub-choose" role="group" aria-label="选择发布到哪个作品展厅">
        <span>发布到：</span>
        <button v-for="(name, key) in SHOWROOMS" :key="key" type="button" class="btn btn-sm" @click="publishTo(key)">{{ name }}</button>
        <button type="button" class="btn btn-sm btn-ghost" @click="choosing = false">取消</button>
        <p class="pub-hint">审核通过后公开，同时出现在灵感广场。需要先用同一个账号登录过对应的社区门户。</p>
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, ref } from 'vue';
import { api } from '@/api';
import { copyText, SHOWROOMS, state, timeAgo, toast } from '@/store';

const props = defineProps({
  job: { type: Object, required: true },
  gallery: { type: Boolean, default: false }
});
const emit = defineEmits(['open', 'changed', 'removed']);
const videoRef = ref(null);
const choosing = ref(false);
const showroomName = computed(() => SHOWROOMS[props.job.publish_target] || '');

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

/** 作品默认私有。发布到所在门户的作品展厅：park-studio → 园区作品展厅，edu-studio → 校园作品广场，AI 平台的用户自己选 */
const togglePublish = async () => {
  if (props.job.published) {
    try {
      await api.post(`/api/jobs/${props.job.id}/publish`, { value: false });
      toast(props.job.review_status === 'pending' ? '已撤回发布申请' : '已撤回发布，作品展厅里也会下架', 'success');
      emit('changed');
    } catch (e) {
      toast(e.message, 'error');
    }
    return;
  }
  if (state.edition === 'ai') {
    choosing.value = true;
    return;
  }
  await publishTo(state.edition);
};

const publishTo = async target => {
  choosing.value = false;
  try {
    const res = await api.post(`/api/jobs/${props.job.id}/publish`, { value: true, target });
    const name = SHOWROOMS[res.publish_target] || '作品展厅';
    toast(res.review_status === 'pending' ? `已提交审核，通过后会出现在${name}和灵感广场` : `已发布到${name}`, 'success');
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
  transition: border-color 0.15s;
}

.card:hover {
  border-color: var(--line-2);
}

.screen {
  position: relative;
  max-height: 520px;
  background: var(--media-bg);
  cursor: pointer;
  overflow: hidden;
}

.screen video {
  width: 100%;
  height: 100%;
  object-fit: cover;
  display: block;
}

.screen:focus-visible { outline-offset: -3px; }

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
  background: var(--bg-2);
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
  color: #fff;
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
  background: var(--teal-soft);
}

.pub.pending {
  color: var(--warn);
  background: #FFF3DE;
}

.pub.rejected {
  color: var(--danger);
  background: #FCECEE;
}

.pub-choose {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 6px;
  margin-top: 10px;
  padding: 10px;
  border-radius: 8px;
  font-size: 12px;
  background: var(--bg-2);
}

.pub-hint {
  flex-basis: 100%;
  margin: 2px 0 0;
  color: var(--text-3);
  line-height: 1.6;
}

.review-note {
  margin: 4px 0 0;
  font-size: 12px;
  color: var(--danger);
}

.body {
  padding: 16px 18px 14px;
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

.job-status { font-size: 12px; font-weight: 500; color: var(--brand); }
.status-succeeded { color: var(--brand-2); }
.status-failed { color: var(--danger); }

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
  margin: 8px -6px 0;
}

.actions .btn-primary {
  margin: 2px 6px;
}

.starred {
  color: var(--warn);
}
</style>
