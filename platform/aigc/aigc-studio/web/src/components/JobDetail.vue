<template>
  <div v-if="job" class="mask" @click.self="$emit('close')">
    <div class="detail panel" role="dialog" aria-modal="true" aria-label="作品详情" @keydown.esc="$emit('close')">
      <div class="player ai-frame">
        <video v-if="job.video_url" :src="job.video_url" :poster="job.poster_url || undefined" controls autoplay playsinline></video>
        <div v-else class="no-video" role="status"><b>{{ job.status === 'failed' ? '生成失败' : job.status === 'succeeded' ? '视频暂不可用' : job.status === 'running' ? '视频正在生成中' : '视频正在排队中' }}</b><span>{{ job.status === 'failed' ? job.error || '请查看作品记录，稍后重试。' : job.status === 'succeeded' ? '已收到完成状态，但暂无可播放视频。' : '完成后可以在作品记录中查看结果。' }}</span></div>
        <span v-if="labelText" class="ai-mark" :title="labelTitle">{{ labelText }}</span>
      </div>
      <div class="info">
        <div class="info-head">
          <b>{{ job.mode_label }} · {{ job.model_label }}</b>
          <button type="button" class="btn btn-ghost btn-sm" @click="$emit('close')">关闭</button>
        </div>
        <div v-if="job.author" class="muted author">作者：{{ job.author }}</div>
        <div class="params">
          <span v-if="labelText" class="tag ai-tag" :title="labelTitle">{{ labelText }}</span>
          <span class="tag">{{ job.params?.ratio === 'adaptive' ? '智能比例' : job.params?.ratio }}</span>
          <span class="tag">{{ job.params?.resolution }}</span>
          <span v-if="job.duration" class="tag">{{ Math.round(job.duration) }} 秒</span>
          <span v-if="job.params?.audio" class="tag">含音效</span>
          <span v-if="job.width" class="tag">{{ job.width }}×{{ job.height }}</span>
        </div>
        <label class="label">提示词</label>
        <p class="prompt">{{ job.prompt || '（无提示词）' }}</p>
        <div v-if="job.inputs?.length" class="inputs">
          <label class="label">使用的素材</label>
          <div class="thumbs">
            <div v-for="(item, i) in job.inputs" :key="i" class="thumb">
              <img v-if="item.kind === 'image'" :src="item.url" alt="" />
              <img v-else-if="item.poster" :src="item.poster" alt="" />
              <span v-else>♪</span>
              <em>{{ roleLabel(item.role) }}</em>
            </div>
          </div>
        </div>
        <div class="acts">
          <button v-if="job.prompt" type="button" class="btn btn-sm" @click="copyText(job.prompt)">复制提示词</button>
          <router-link :to="`/create?from=${job.id}${job.author ? '&gallery=1' : ''}`" class="btn btn-sm btn-primary">
            {{ job.author ? '做同款' : '再次生成' }}
          </router-link>
          <a v-if="job.video_url && !job.author" :href="job.video_url" :download="`aiupopc-${job.id}.mp4`" class="btn btn-sm">下载</a>
          <router-link v-if="job.has_last_frame && !job.author" :to="`/create?extend=${job.id}`" class="btn btn-sm">尾帧续写</router-link>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed } from 'vue';
import { aigcLabel, aigcLabelTitle, copyText } from '@/store';

const props = defineProps({ job: { type: Object, default: null } });
defineEmits(['close']);
const labelText = computed(() => aigcLabel(props.job));
const labelTitle = computed(() => aigcLabelTitle(props.job));

const roleLabel = role =>
  ({
    first_frame: '首帧',
    last_frame: '尾帧',
    reference_image: '参考图',
    reference_video: '参考视频',
    reference_audio: '参考音频'
  })[role] || role;
</script>

<style scoped>
.ai-tag {
  color: var(--brand-2);
  background: var(--teal-soft);
}

.mask {
  position: fixed;
  inset: 0;
  z-index: 150;
  display: grid;
  place-items: center;
  padding: 24px;
  background: rgba(16, 44, 67, 0.55);
}

.detail {
  width: min(1180px, 100%);
  max-height: 90vh;
  display: grid;
  grid-template-columns: minmax(0, 1fr) 340px;
  overflow: hidden;
  box-shadow: var(--shadow);
}

.player {
  display: grid;
  place-items: center;
  min-height: 300px;
  background: var(--media-bg);
}

.player video {
  width: 100%;
  max-height: 90vh;
  display: block;
}

.no-video {
  display: grid;
  gap: 8px;
  padding: 40px;
  text-align: center;
  color: var(--media-text);
}

.no-video b { font-size: 16px; font-weight: 500; }
.no-video span { font-size: 13px; line-height: 1.6; overflow-wrap: anywhere; }

.info {
  display: flex;
  flex-direction: column;
  padding: 18px;
  overflow: auto;
}

.info-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
}

.author {
  margin-top: 6px;
  font-size: 13px;
}

.params {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
  margin: 14px 0 16px;
}

.prompt {
  margin: 0 0 16px;
  font-size: 13px;
  line-height: 1.8;
  white-space: pre-wrap;
  color: var(--text-2);
}

.thumbs {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-bottom: 16px;
}

.thumb {
  position: relative;
  width: 72px;
  height: 72px;
  overflow: hidden;
  border-radius: 8px;
  display: grid;
  place-items: center;
  background: var(--bg-2);
}

.thumb img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.thumb em {
  position: absolute;
  left: 0;
  right: 0;
  bottom: 0;
  font-size: 10px;
  font-style: normal;
  text-align: center;
  background: rgba(0, 0, 0, 0.6);
  color: #fff;
}

.acts {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-top: auto;
}

@media (max-width: 860px) {
  .mask { padding: 16px; }
  .detail {
    grid-template-columns: 1fr;
    overflow: auto;
  }
  .player { min-height: 160px; }
  .player video { max-height: 45vh; }
  .info { overflow: visible; }
}
</style>
