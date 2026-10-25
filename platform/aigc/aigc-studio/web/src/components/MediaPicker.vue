<template>
  <div v-if="open" class="mask" @click.self="close">
    <div class="dialog panel" role="dialog" aria-modal="true" :aria-label="title" @keydown.esc="close">
      <div class="dlg-head">
        <b>{{ title }}</b>
        <span class="muted">{{ hint }}</span>
        <button type="button" class="btn btn-ghost btn-sm" @click="close">关闭</button>
      </div>

      <label class="drop" :class="{ busy: uploading }" @dragover.prevent @drop.prevent="onDrop">
        <input type="file" class="upload-input" :aria-label="title + '：上传素材'" :accept="accept" :multiple="max > 1" @change="onPick" />
        <span v-if="uploading" class="spinner"></span>
        <b>{{ uploading ? '上传中…' : '点击或拖拽上传' }}</b>
        <span class="muted">{{ rule }}</span>
      </label>

      <div class="lib-head">
        <span>从素材库选择</span>
        <span class="muted">已选 {{ picked.length }} / {{ max }}</span>
      </div>
      <div v-if="loading" class="empty"><span class="spinner"></span></div>
      <div v-else-if="!assets.length" class="empty">素材库里还没有{{ kindLabel }}，先上传一个吧</div>
      <div v-else class="lib">
        <button
          v-for="a in assets"
          :key="a.id"
          type="button"
          class="item"
          :class="{ on: picked.includes(a.id) }"
          :aria-pressed="picked.includes(a.id)"
          :aria-label="a.name || kindLabel"
          @click="toggle(a)"
        >
          <img v-if="a.kind === 'image'" :src="a.url" alt="" loading="lazy" />
          <img v-else-if="a.kind === 'video' && a.poster_url" :src="a.poster_url" alt="" loading="lazy" />
          <span v-else class="audio">♪ {{ a.name || '音频' }}</span>
          <em v-if="a.duration">{{ a.duration.toFixed(1) }}s</em>
          <i v-if="picked.includes(a.id)">{{ picked.indexOf(a.id) + 1 }}</i>
        </button>
      </div>

      <div class="dlg-foot">
        <button type="button" class="btn" @click="close">取消</button>
        <button type="button" class="btn btn-primary" :disabled="!picked.length" @click="confirm">确定</button>
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, ref, watch } from 'vue';
import { api } from '@/api';
import { toast } from '@/store';

const props = defineProps({
  open: Boolean,
  kind: { type: String, default: 'image' },
  max: { type: Number, default: 1 },
  selected: { type: Array, default: () => [] },
  title: { type: String, default: '选择素材' },
  hint: { type: String, default: '' }
});
const emit = defineEmits(['update:open', 'confirm']);

const assets = ref([]);
const picked = ref([]);
const loading = ref(false);
const uploading = ref(false);

const kindLabel = computed(() => ({ image: '图片', video: '视频', audio: '音频' })[props.kind]);
const accept = computed(
  () => ({ image: 'image/png,image/jpeg,image/webp,image/bmp', video: 'video/mp4,video/quicktime,video/webm', audio: 'audio/*' })[props.kind]
);
const rule = computed(
  () =>
    ({
      image: 'JPG / PNG / WEBP，边长 300–6000 像素，宽高比 2:5 到 5:2，30MB 以内',
      video: 'MP4 / MOV，时长 2–15 秒，50MB 以内',
      audio: 'MP3 / WAV / M4A，时长 15 秒以内，15MB 以内'
    })[props.kind]
);

const load = async () => {
  loading.value = true;
  try {
    assets.value = (await api.get(`/api/assets?kind=${props.kind}`)).assets;
  } catch (e) {
    toast(e.message, 'error');
  } finally {
    loading.value = false;
  }
};

watch(
  () => props.open,
  open => {
    if (open) {
      picked.value = [...props.selected];
      load();
    }
  }
);

const toggle = a => {
  const i = picked.value.indexOf(a.id);
  if (i >= 0) picked.value.splice(i, 1);
  else if (props.max === 1) picked.value = [a.id];
  else if (picked.value.length < props.max) picked.value.push(a.id);
  else toast(`最多选择 ${props.max} 个`, 'error');
};

const upload = async files => {
  uploading.value = true;
  try {
    for (const file of files) {
      try {
        const asset = await api.upload('/api/assets', file);
        if (asset.kind !== props.kind) {
          toast(`「${file.name}」不是${kindLabel.value}，已存到素材库`, 'error');
          continue;
        }
        assets.value.unshift(asset);
        if (props.max === 1) picked.value = [asset.id];
        else if (picked.value.length < props.max) picked.value.push(asset.id);
      } catch (e) {
        toast(`${file.name}：${e.message}`, 'error');
      }
    }
  } finally {
    uploading.value = false;
  }
};

const onPick = e => {
  const files = [...(e.target.files || [])];
  e.target.value = '';
  if (files.length) upload(files);
};

const onDrop = e => {
  const files = [...(e.dataTransfer?.files || [])];
  if (files.length) upload(files);
};

const close = () => emit('update:open', false);

const confirm = () => {
  const chosen = picked.value.map(id => assets.value.find(a => a.id === id)).filter(Boolean);
  emit('confirm', chosen);
  close();
};
</script>

<style scoped>
.mask {
  position: fixed;
  inset: 0;
  z-index: 200;
  display: grid;
  place-items: center;
  padding: 20px;
  background: rgba(16, 44, 67, 0.55);
}

.dialog {
  width: min(760px, 100%);
  max-height: 86vh;
  display: flex;
  flex-direction: column;
  padding: 18px;
  box-shadow: var(--shadow);
}

.dlg-head {
  display: flex;
  align-items: baseline;
  gap: 10px;
  margin-bottom: 14px;
}

.dlg-head b {
  font-size: 16px;
}

.dlg-head .btn {
  margin-left: auto;
}

.drop {
  position: relative;
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 6px;
  padding: 22px;
  border-radius: 6px;
  border: 1.5px dashed var(--line-2);
  background: var(--bg-2);
  cursor: pointer;
  text-align: center;
}

.drop:hover {
  border-color: var(--brand);
}

.drop:focus-within { outline: 2px solid var(--brand); outline-offset: 3px; }
.upload-input { position: absolute; width: 1px; height: 1px; opacity: 0; }

.drop.busy {
  pointer-events: none;
  opacity: 0.7;
}

.drop span.muted {
  font-size: 12px;
}

.lib-head {
  display: flex;
  justify-content: space-between;
  margin: 16px 0 10px;
  font-size: 13px;
}

.lib {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(110px, 1fr));
  gap: 10px;
  overflow: auto;
  min-height: 120px;
}

.item {
  position: relative;
  aspect-ratio: 1;
  padding: 0;
  overflow: hidden;
  border-radius: 10px;
  border: 2px solid transparent;
  background: var(--bg-2);
}

.item.on {
  border-color: var(--brand);
}

.item img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.audio {
  display: grid;
  place-items: center;
  height: 100%;
  padding: 8px;
  font-size: 12px;
  color: var(--text-2);
  word-break: break-all;
}

.item em {
  position: absolute;
  right: 4px;
  bottom: 4px;
  padding: 1px 5px;
  border-radius: 4px;
  font-size: 10px;
  font-style: normal;
  background: rgba(0, 0, 0, 0.6);
  color: #fff;
}

.item i {
  position: absolute;
  top: 4px;
  right: 4px;
  width: 20px;
  height: 20px;
  display: grid;
  place-items: center;
  border-radius: 50%;
  font-size: 11px;
  font-style: normal;
  font-weight: 700;
  background: var(--brand);
  color: #fff;
}

.dlg-foot {
  display: flex;
  justify-content: flex-end;
  gap: 10px;
  margin-top: 16px;
}

@media (max-width: 760px) { .mask { padding: 16px; } .dialog { padding: 16px; } .dlg-head { flex-wrap: wrap; gap: 8px; } .dlg-head > .muted { order: 3; width: 100%; font-size: 12px; } }
</style>
