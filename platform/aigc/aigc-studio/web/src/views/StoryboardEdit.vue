<template>
  <div class="page sb" v-if="project">
    <div class="sb-head">
      <router-link to="/storyboard" class="btn btn-ghost btn-sm">← 返回</router-link>
      <input v-model="project.title" class="input title" aria-label="分镜项目名称" maxlength="40" @change="save" />
      <span class="muted saved">{{ savedText }}</span>
    </div>

    <div class="sb-body">
      <!-- 左：故事与设置 -->
      <section class="panel side">
        <label class="label">故事梗概</label>
        <textarea
          aria-label="故事梗概"
          v-model="project.story"
          class="textarea"
          rows="9"
          maxlength="4000"
          placeholder="例如：一位在城市打拼的年轻设计师，深夜加班后在便利店遇到一只流浪猫。她把猫带回家，猫陪她度过了最难的创业期。最后她的工作室开业，橱窗里挂着那只猫的画像。"
        ></textarea>
        <div class="two">
          <div>
            <label class="label">镜头数</label>
            <select v-model.number="shotCount" class="select" aria-label="镜头数">
              <option v-for="n in [3, 4, 5, 6, 8, 10, 12]" :key="n" :value="n">{{ n }} 个</option>
            </select>
          </div>
          <div>
            <label class="label">画面风格</label>
            <select v-model="project.style" class="select" aria-label="画面风格">
              <option value="">不限</option>
              <option v-for="s in styles" :key="s" :value="s">{{ s }}</option>
            </select>
          </div>
        </div>
        <button type="button" class="btn btn-primary full" :disabled="splitting" @click="split">
          <span v-if="splitting" class="spinner"></span>AI 拆分镜
        </button>

        <div class="divider"></div>

        <label class="label">生成设置</label>
        <div class="setting">
          <span>模型</span>
          <select v-model="project.settings.model" class="select" aria-label="生成模型" @change="onModelChange">
            <option v-for="m in state.models" :key="m.id" :value="m.id" :disabled="m.available === false">{{ m.label }}</option>
          </select>
        </div>
        <div class="setting">
          <span>比例</span>
          <div class="seg">
            <button v-for="r in ratios" :key="r" type="button" :class="{ on: project.settings.ratio === r }" @click="setSetting('ratio', r)">{{ r }}</button>
          </div>
        </div>
        <div class="setting">
          <span>分辨率</span>
          <div class="seg">
            <button v-for="res in currentModel?.resolutions || []" :key="res" type="button" :class="{ on: project.settings.resolution === res }" @click="setSetting('resolution', res)">
              {{ res }}
            </button>
          </div>
        </div>
        <div class="setting">
          <span>
            尾帧衔接
            <em>下一镜从上一镜的最后一帧开始，人物场景更连贯</em>
          </span>
          <button type="button" class="switch" role="switch" aria-label="尾帧衔接" :aria-checked="project.settings.chain" :class="{ on: project.settings.chain }" @click="setSetting('chain', !project.settings.chain)"></button>
        </div>
        <div class="setting">
          <span>
            原生音效
            <em>同步生成对白、音效和配乐</em>
          </span>
          <button type="button" class="switch" role="switch" aria-label="原生音效" :aria-checked="project.settings.audio" :class="{ on: project.settings.audio }" @click="setSetting('audio', !project.settings.audio)"></button>
        </div>
      </section>

      <!-- 右：分镜与成片 -->
      <section class="main-col">
        <div class="bar">
          <b>分镜（{{ project.shots.length }}）</b>
          <span class="muted">{{ progressText }}</span>
          <div class="bar-acts">
            <button type="button" class="btn btn-sm" @click="addShot">+ 加一个镜头</button>
            <button v-if="project.settings.running" type="button" class="btn btn-sm" @click="stop">停止</button>
            <button type="button" class="btn btn-sm btn-primary" :disabled="!project.shots.length || project.settings.running" @click="generateAll">
              {{ project.settings.chain ? '一键生成（逐镜衔接）' : '一键生成全部' }}
            </button>
            <button type="button" class="btn btn-sm btn-primary" :disabled="!canMerge || project.merge_status === 'merging'" @click="merge">
              {{ project.merge_status === 'merging' ? '合成中…' : '合成成片' }}
            </button>
          </div>
        </div>

        <div v-if="project.merged_url || project.merge_status === 'failed'" class="merged panel">
          <div v-if="project.merged_url" class="ai-frame">
            <video :src="project.merged_url" controls playsinline></video>
            <span class="ai-mark" :title="project.aigc_label_title || '本内容由人工智能生成'">{{ project.aigc_label || 'AI 生成' }}</span>
          </div>
          <div class="merged-info">
            <b>成片</b>
            <span v-if="project.merge_status === 'failed'" class="err">合成失败：{{ project.merge_error }}</span>
            <a v-if="project.merged_url" :href="project.merged_url" :download="`${project.title || 'aiupopc'}.mp4`" class="btn btn-sm">下载成片</a>
          </div>
        </div>

        <div v-if="!project.shots.length" class="empty panel">
          <b>还没有分镜</b>
          在左侧写好故事，点击「AI 拆分镜」，或者手动「加一个镜头」。
        </div>

        <div class="shots">
          <div v-for="(shot, i) in project.shots" :key="i" class="shot panel">
            <div class="shot-no">{{ i + 1 }}</div>
            <div class="shot-edit">
              <div class="shot-top">
                <input v-model="shot.title" class="input shot-title" :aria-label="`第 ${i + 1} 镜名称`" maxlength="16" @change="save" />
                <select v-model.number="shot.duration" class="select dur" :aria-label="`第 ${i + 1} 镜时长`" @change="save">
                  <option v-for="d in [4, 5, 6, 8, 10, 12, 15]" :key="d" :value="d">{{ d }} 秒</option>
                </select>
                <button type="button" class="btn btn-sm btn-ghost" aria-label="上移镜头" :disabled="i === 0" @click="move(i, -1)">↑</button>
                <button type="button" class="btn btn-sm btn-ghost" aria-label="下移镜头" :disabled="i === project.shots.length - 1" @click="move(i, 1)">↓</button>
                <button type="button" class="btn btn-sm btn-ghost btn-danger" @click="removeShot(i)">删除</button>
              </div>
              <textarea v-model="shot.prompt" class="textarea" :aria-label="`第 ${i + 1} 镜画面描述`" rows="3" maxlength="600" placeholder="这个镜头的画面描述" @change="save"></textarea>
              <div class="shot-foot">
                <span class="muted">{{ shotStatus(shot) }}</span>
                <button type="button" class="btn btn-sm" :disabled="busyShot(shot)" @click="generateShot(i)">
                  {{ shot.job ? '重新生成' : '生成本镜' }}
                </button>
              </div>
            </div>
            <div class="shot-preview">
              <template v-if="shot.job?.status === 'succeeded'">
                <video :src="shot.job.video_url" :poster="shot.job.poster_url || undefined" controls preload="none"></video>
                <span v-if="aigcLabel(shot.job)" class="ai-mark" :title="aigcLabelTitle(shot.job)">{{ aigcLabel(shot.job) }}</span>
              </template>
              <div v-else-if="shot.job && shot.job.status !== 'failed'" class="pv-state"><span class="spinner"></span>{{ shot.job.status === 'running' ? '生成中' : '排队中' }}</div>
              <div v-else-if="shot.job?.status === 'failed'" class="pv-state err">{{ shot.job.error || '生成失败' }}</div>
              <div v-else class="pv-state muted">未生成</div>
            </div>
          </div>
        </div>
      </section>
    </div>
  </div>
  <div v-else class="page empty"><span class="spinner"></span></div>
</template>

<script setup>
import { computed, onBeforeUnmount, onMounted, ref } from 'vue';
import { useRoute } from 'vue-router';
import { api } from '@/api';
import { aigcLabel, aigcLabelTitle, loadModels, refreshBalance, state, toast } from '@/store';

const route = useRoute();
const project = ref(null);
const shotCount = ref(6);
const splitting = ref(false);
const savedAt = ref(0);
const ratios = ['16:9', '9:16', '1:1', '4:3', '3:4', '21:9'];
const styles = ['电影质感', '日系动画', '3D 动画', '国风水墨', '赛博朋克', '写实纪录', '复古胶片', '黏土定格'];

const currentModel = computed(() => state.models.find(m => m.id === project.value?.settings.model));
const savedText = computed(() => (savedAt.value ? '已自动保存' : ''));
const canMerge = computed(() => project.value?.shots.length > 1 && project.value.shots.every(s => s.job?.status === 'succeeded'));
const progressText = computed(() => {
  const shots = project.value?.shots || [];
  const done = shots.filter(s => s.job?.status === 'succeeded').length;
  const total = shots.reduce((sum, s) => sum + (s.duration || 0), 0);
  return shots.length ? `已完成 ${done}/${shots.length} · 预计总时长约 ${total} 秒` : '';
});

const shotStatus = shot => {
  if (!shot.job) return '';
  const map = { succeeded: '已生成', failed: '失败', running: '生成中', queued: '排队中', pending: '提交中' };
  return map[shot.job.status] || shot.job.status;
};
const busyShot = shot => shot.job && !['succeeded', 'failed'].includes(shot.job.status);

const body = () => ({
  title: project.value.title,
  story: project.value.story,
  style: project.value.style,
  settings: project.value.settings,
  shots: project.value.shots.map(s => ({ title: s.title, prompt: s.prompt, duration: s.duration, job_id: s.job_id }))
});

const apply = data => {
  project.value = data;
};

const load = async () => {
  try {
    apply(await api.get(`/api/projects/${route.params.id}`));
  } catch (e) {
    toast(e.message, 'error');
  }
};

const save = async () => {
  try {
    apply(await api.put(`/api/projects/${route.params.id}`, body()));
    savedAt.value = Date.now();
  } catch (e) {
    toast(e.message, 'error');
  }
};

const setSetting = (key, value) => {
  project.value.settings[key] = value;
  save();
};

const onModelChange = () => {
  const m = currentModel.value;
  if (m && !m.resolutions.includes(project.value.settings.resolution)) project.value.settings.resolution = m.default_resolution;
  save();
};

const split = async () => {
  if ((project.value.story || '').trim().length < 10) return toast('先写一段故事（至少 10 个字）', 'error');
  if (project.value.shots.length && !window.confirm('重新拆分会替换现有的分镜，确定吗？')) return;
  splitting.value = true;
  try {
    apply(await api.post(`/api/projects/${route.params.id}/storyboard`, { story: project.value.story, shots: shotCount.value, style: project.value.style }));
    toast('分镜已生成，可以逐条修改', 'success');
    refreshBalance();
  } catch (e) {
    toast(e.message, 'error');
  } finally {
    splitting.value = false;
  }
};

const addShot = () => {
  project.value.shots.push({ title: `镜头 ${project.value.shots.length + 1}`, prompt: '', duration: 5, job_id: null, job: null });
  save();
};

const removeShot = i => {
  if (!window.confirm('删除这个镜头？')) return;
  project.value.shots.splice(i, 1);
  save();
};

const move = (i, d) => {
  const list = project.value.shots;
  [list[i], list[i + d]] = [list[i + d], list[i]];
  save();
};

const generateShot = async i => {
  await save();
  try {
    const res = await api.post(`/api/projects/${route.params.id}/shots/${i}/generate`);
    apply(res.project);
    toast(`第 ${i + 1} 镜已提交`, 'success');
  } catch (e) {
    toast(e.message, 'error');
  }
};

const generateAll = async () => {
  await save();
  try {
    apply(await api.post(`/api/projects/${route.params.id}/generate-all`));
    toast(project.value.settings.chain ? '已开始逐镜生成，每镜完成后自动接下一镜' : '已全部提交', 'success');
  } catch (e) {
    toast(e.message, 'error');
  }
};

const stop = async () => {
  apply(await api.post(`/api/projects/${route.params.id}/stop`));
  toast('已停止自动接续，进行中的镜头会继续完成');
};

const merge = async () => {
  try {
    apply(await api.post(`/api/projects/${route.params.id}/merge`));
    toast('开始合成，通常几十秒完成');
  } catch (e) {
    toast(e.message, 'error');
  }
};

let timer = null;
onMounted(async () => {
  if (!state.models.length) await loadModels().catch(() => {});
  await load();
  timer = setInterval(async () => {
    if (!project.value) return;
    // 正在编辑时不刷新，免得覆盖没保存的输入
    if (['TEXTAREA', 'INPUT', 'SELECT'].includes(document.activeElement?.tagName)) return;
    const busy = project.value.shots.some(busyShot) || project.value.settings.running || project.value.merge_status === 'merging';
    if (busy) {
      const before = project.value.shots.filter(s => s.job?.status === 'succeeded').length;
      await load();
      if (project.value.shots.filter(s => s.job?.status === 'succeeded').length > before) refreshBalance();
    }
  }, 4000);
});
onBeforeUnmount(() => clearInterval(timer));
</script>

<style scoped>
.sb-head {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 12px;
  margin-bottom: 18px;
}

.title {
  flex: 1 1 180px;
  max-width: 360px;
  font-size: 16px;
  font-weight: 600;
  background: transparent;
  border-color: transparent;
}

.title:hover,
.title:focus {
  border-color: var(--line);
  background: var(--bg-2);
}

.saved {
  font-size: 12px;
}

.sb-body {
  display: grid;
  grid-template-columns: 340px minmax(0, 1fr);
  gap: 18px;
  align-items: start;
}

.side {
  position: sticky;
  top: 20px;
  padding: 20px;
}

.two {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 10px;
  margin: 12px 0;
}

.full {
  width: 100%;
}

.divider {
  height: 1px;
  margin: 18px 0;
  background: var(--line);
}

.setting {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
  margin-bottom: 12px;
  font-size: 13px;
}

.setting > span {
  display: flex;
  flex-direction: column;
  gap: 2px;
  min-width: 0;
}

.setting em {
  max-width: 200px;
  font-size: 11px;
  font-style: normal;
  color: var(--text-3);
}

.setting .select {
  width: 60%;
  max-width: 190px;
}

.setting .seg {
  justify-content: flex-end;
}

.bar {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 12px;
  margin-bottom: 14px;
}

.bar-acts {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-left: auto;
}

.merged {
  display: grid;
  grid-template-columns: minmax(0, 1fr) 200px;
  gap: 14px;
  margin-bottom: 16px;
  padding: 12px;
}

.merged video {
  width: 100%;
  max-height: 420px;
  border-radius: 10px;
  background: #000;
}

.merged-info {
  display: flex;
  flex-direction: column;
  gap: 10px;
  align-items: flex-start;
}

.err {
  font-size: 12px;
  color: var(--danger);
}

.shots {
  display: grid;
  gap: 12px;
}

.shot {
  display: grid;
  grid-template-columns: 36px minmax(0, 1fr) 260px;
  gap: 12px;
  padding: 12px;
}

.shot-no {
  width: 30px;
  height: 30px;
  display: grid;
  place-items: center;
  border-radius: 8px;
  font-weight: 700;
  background: var(--panel-2);
}

.shot-edit {
  display: flex;
  flex-direction: column;
  gap: 8px;
  min-width: 0;
}

.shot-top {
  display: flex;
  gap: 6px;
}

.shot-title {
  flex: 1;
}

.dur {
  width: 90px;
}

.shot-foot {
  display: flex;
  align-items: center;
  justify-content: space-between;
  font-size: 12px;
}

.shot-preview {
  position: relative;
  display: grid;
  place-items: center;
  aspect-ratio: 16 / 9;
  overflow: hidden;
  border-radius: 10px;
  background: var(--bg-2);
}

.shot-preview video {
  width: 100%;
  height: 100%;
  object-fit: contain;
}

.pv-state {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 10px;
  font-size: 12px;
  text-align: center;
}

.pv-state.err {
  color: var(--danger);
}

@media (max-width: 1100px) {
  .sb-body {
    grid-template-columns: 1fr;
  }

  .side {
    position: static;
  }

  .shot {
    grid-template-columns: 1fr;
  }
}

@media (max-width: 760px) {
  .side { padding: 16px; }
  .sb-head { gap: 8px; }
  .saved { width: 100%; padding-left: 10px; }
  .shot-top { flex-wrap: wrap; }
  .shot-title { flex: 1 1 100%; }
  .merged { grid-template-columns: minmax(0, 1fr); }
  .bar-acts { margin-left: 0; }
  .bar-acts .btn { white-space: normal; text-align: center; }
  .shot { padding: 16px; }
}
</style>
