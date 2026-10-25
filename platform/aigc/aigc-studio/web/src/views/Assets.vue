<template>
  <div class="page">
    <div class="page-head">
      <div>
        <h1>素材库</h1>
        <p>上传的参考图、参考视频和音频都在这里，生成时可以直接选用。</p>
      </div>
      <label class="btn btn-primary upload-control">
        <input type="file" class="upload-input" aria-label="上传素材" multiple accept="image/*,video/mp4,video/quicktime,video/webm,audio/*" @change="onPick" />
        {{ uploading ? '上传中…' : '上传素材' }}
      </label>
    </div>

    <div class="seg tabs">
      <button v-for="t in tabs" :key="t.value" type="button" :class="{ on: kind === t.value }" :aria-pressed="kind === t.value" @click="kind = t.value">{{ t.label }}</button>
    </div>

    <div v-if="loading && !assets.length" class="empty panel" role="status"><span class="spinner" aria-hidden="true"></span><p>正在加载素材…</p></div>
    <div v-else-if="loadError" class="load-feedback" role="alert"><div><b>{{ assets.length ? '素材列表未能更新，下方为已载入的素材' : '素材暂时没有加载出来' }}</b><p>{{ loadError }}</p></div><button type="button" class="btn btn-sm" :disabled="loading" @click="load">重新加载</button></div>
    <div v-else-if="!filtered.length" class="empty panel">
      <b>还没有{{ tabs.find(t => t.value === kind)?.label || '素材' }}</b>
      图片：JPG/PNG，边长 300–6000 像素；视频：2–15 秒、50MB 以内；音频：15 秒、15MB 以内。
    </div>
    <div class="grid">
      <div v-for="a in filtered" :key="a.id" class="asset panel">
        <div class="thumb">
          <img v-if="a.kind === 'image'" :src="a.url" alt="" loading="lazy" />
          <video v-else-if="a.kind === 'video'" :src="a.url" :poster="a.poster_url || undefined" muted preload="none" controls></video>
          <audio v-else :src="a.url" controls preload="none"></audio>
        </div>
        <div class="meta">
          <span class="name" :title="a.name">{{ a.name || '未命名' }}</span>
          <span class="muted">{{ a.width ? `${a.width}×${a.height}` : '' }}{{ a.duration ? ` · ${a.duration.toFixed(1)}s` : '' }}</span>
          <button type="button" class="btn btn-sm btn-ghost btn-danger" @click="remove(a)">删除</button>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue';
import { api } from '@/api';
import { toast } from '@/store';

const tabs = [
  { value: '', label: '全部' },
  { value: 'image', label: '图片' },
  { value: 'video', label: '视频' },
  { value: 'audio', label: '音频' }
];
const kind = ref('');
const assets = ref([]);
const loading = ref(true);
const loadError = ref('');
const uploading = ref(false);

const filtered = computed(() => (kind.value ? assets.value.filter(a => a.kind === kind.value) : assets.value));

const load = async () => {
  loading.value = true;
  loadError.value = '';
  try {
    assets.value = (await api.get('/api/assets')).assets;
  } catch (e) {
    loadError.value = e.message || '请稍后重试。';
  } finally {
    loading.value = false;
  }
};

const onPick = async e => {
  const files = [...(e.target.files || [])];
  e.target.value = '';
  uploading.value = true;
  for (const file of files) {
    try {
      assets.value.unshift(await api.upload('/api/assets', file));
    } catch (err) {
      toast(`${file.name}：${err.message}`, 'error');
    }
  }
  uploading.value = false;
};

const remove = async a => {
  if (!window.confirm('删除这个素材？已经生成的作品不受影响。')) return;
  await api.del(`/api/assets/${a.id}`);
  assets.value = assets.value.filter(x => x.id !== a.id);
};

onMounted(load);
</script>

<style scoped>
.tabs {
  margin-bottom: 18px;
}

.grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(min(200px, 100%), 1fr));
  gap: 14px;
}

.asset {
  overflow: hidden;
}

.thumb {
  display: grid;
  place-items: center;
  aspect-ratio: 1;
  background: var(--media-bg);
}

.thumb img,
.thumb video {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.thumb audio {
  width: 90%;
}

.meta {
  display: flex;
  flex-direction: column;
  gap: 4px;
  padding: 10px;
  font-size: 12px;
}

.name {
  overflow: hidden;
  white-space: nowrap;
  text-overflow: ellipsis;
}

.meta .btn {
  align-self: flex-start;
  margin-left: -10px;
}

.upload-control { position: relative; cursor: pointer; }
.upload-control:focus-within { outline: 2px solid var(--brand); outline-offset: 3px; }
.upload-input { position: absolute; width: 1px; height: 1px; opacity: 0; }
</style>
