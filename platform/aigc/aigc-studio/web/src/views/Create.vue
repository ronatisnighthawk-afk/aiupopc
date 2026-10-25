<template>
  <div class="create">
    <div class="create-head">
      <span class="create-kicker">创作工作区</span>
      <h1>把想法变成视频</h1>
      <p>描述画面，选好参数，剩下的交给 AI。进度和结果会保存在「我的作品」。</p>
      <a href="#generation-results" class="results-shortcut">查看生成进度与结果 ↓</a>
    </div>
    <section class="form panel">
      <div class="form-scroll">
        <h2 class="section-title"><span>01</span> 选择创作方式</h2>
        <div class="modes">
          <button v-for="m in modes" :key="m.value" type="button" :class="{ on: mode === m.value }" :aria-pressed="mode === m.value" @click="setMode(m.value)">
            <b>{{ m.label }}</b>
            <span>{{ m.desc }}</span>
          </button>
        </div>

        <!-- 素材 -->
        <div v-if="mode === 'i2v'" class="block">
          <label class="label">首帧图片</label>
          <div class="frames">
            <div v-if="extendJob" class="slot filled">
              <img :src="extendJob.last_frame_url" alt="" />
              <em>上一段尾帧</em>
              <button type="button" class="x" @click="extendJob = null">×</button>
            </div>
            <MediaSlot v-else :asset="firstFrame" label="上传首帧" @pick="openPicker('first')" @clear="firstFrame = null" />
          </div>
          <p class="tip">画面会从这张图开始动起来。提示词重点写动作、镜头和氛围的变化。</p>
        </div>

        <div v-else-if="mode === 'flf'" class="block">
          <label class="label">首帧与尾帧</label>
          <div class="frames">
            <MediaSlot :asset="firstFrame" label="首帧" @pick="openPicker('first')" @clear="firstFrame = null" />
            <button type="button" class="swap" title="交换首尾帧" @click="swapFrames">⇄</button>
            <MediaSlot :asset="lastFrame" label="尾帧" @pick="openPicker('last')" @clear="lastFrame = null" />
          </div>
          <p class="tip">从首帧自然过渡到尾帧，适合变装、转场、产品形态变化。</p>
        </div>

        <div v-else-if="mode === 'ref'" class="block">
          <label class="label">参考素材 <span class="muted">（最多 9 张图、3 段视频、3 段音频）</span></label>
          <div class="refs">
            <div v-for="(a, i) in refImages" :key="a.id" class="slot filled small">
              <img :src="a.url" alt="" />
              <em>图{{ i + 1 }}</em>
              <button type="button" class="x" @click="refImages.splice(i, 1)">×</button>
            </div>
            <div v-for="(a, i) in refVideos" :key="a.id" class="slot filled small">
              <img v-if="a.poster_url" :src="a.poster_url" alt="" />
              <em>视频{{ i + 1 }}</em>
              <button type="button" class="x" @click="refVideos.splice(i, 1)">×</button>
            </div>
            <div v-for="(a, i) in refAudios" :key="a.id" class="slot filled small audio">
              <span>♪</span>
              <em>音频{{ i + 1 }}</em>
              <button type="button" class="x" @click="refAudios.splice(i, 1)">×</button>
            </div>
            <button v-if="refImages.length < 9" type="button" class="slot add small" @click="openPicker('refImage')">+ 图片</button>
            <button v-if="refVideos.length < 3" type="button" class="slot add small" @click="openPicker('refVideo')">+ 视频</button>
            <button v-if="refAudios.length < 3" type="button" class="slot add small" @click="openPicker('refAudio')">+ 音频</button>
          </div>
          <p class="tip">在提示词里用「图1」「视频1」「音频1」指代素材，例如：图1 的人物穿着图2 的衣服，按视频1 的动作跳舞，配音参考音频1。</p>
        </div>

        <!-- 提示词 -->
        <div class="block">
          <h2 class="section-title"><span>02</span> 描述画面</h2>
          <div class="label-row">
            <label class="label" for="video-prompt">提示词</label>
            <span class="muted count">{{ prompt.length }}/2000</span>
          </div>
          <textarea
            id="video-prompt"
            v-model="prompt"
            class="textarea"
            rows="6"
            maxlength="2000"
            :placeholder="placeholder"
          ></textarea>
          <div class="prompt-tools">
            <button type="button" class="btn btn-sm magic" :disabled="enhancing" @click="enhance">
              <span v-if="enhancing" class="spinner"></span>AI 帮写
            </button>
            <button v-if="undoPrompt !== null" type="button" class="btn btn-sm btn-ghost" @click="undo">撤销</button>
            <button type="button" class="btn btn-sm btn-ghost" @click="inspire">随机灵感</button>
            <button v-if="prompt" type="button" class="btn btn-sm btn-ghost" @click="prompt = ''">清空</button>
          </div>
          <div class="presets">
            <div class="preset-tabs">
              <button v-for="g in presetGroups" :key="g.key" type="button" :class="{ on: presetTab === g.key }" @click="presetTab = g.key">
                {{ g.label }}
              </button>
            </div>
            <div class="chips">
              <button v-for="item in currentPresets" :key="item.label" type="button" class="chip" :title="item.text" @click="applyPreset(item)">
                {{ item.label }}
              </button>
            </div>
          </div>
        </div>

        <!-- 模型 -->
        <div class="block">
          <h2 class="section-title"><span>03</span> 模型与生成参数</h2>
          <label class="label">模型</label>
          <div class="models">
            <button
              v-for="m in state.models"
              :key="m.id"
              type="button"
              class="model"
              :class="{ on: model === m.id }"
              :aria-pressed="model === m.id"
              :disabled="m.available === false"
              @click="chooseModel(m)"
            >
              <span class="model-top">
                <b>{{ m.label }}</b>
                <span v-if="m.badge" class="badge">{{ m.badge }}</span>
                <span v-if="m.available === false" class="tag">未开通</span>
              </span>
              <span class="model-desc">{{ m.desc }}</span>
            </button>
          </div>
        </div>

        <!-- 参数 -->
        <div class="block">
          <label class="label">画面比例</label>
          <div class="seg">
            <button
              v-for="r in ratioOptions"
              :key="r.value"
              type="button"
              :class="{ on: ratio === r.value }"
              :aria-pressed="ratio === r.value"
              @click="ratio = r.value"
            >
              <i v-if="r.value !== 'adaptive'" class="ratio-icon" :style="ratioIcon(r.value)"></i>{{ r.label }}
            </button>
          </div>
        </div>
        <div class="block two">
          <div>
            <label class="label">分辨率</label>
            <div class="seg">
              <button v-for="res in currentModel?.resolutions || []" :key="res" type="button" :class="{ on: resolution === res }" :aria-pressed="resolution === res" @click="resolution = res">
                {{ res }}
              </button>
            </div>
          </div>
          <div>
            <label class="label">生成数量</label>
            <div class="seg">
              <button v-for="n in 4" :key="n" type="button" :class="{ on: count === n }" :aria-pressed="count === n" @click="count = n">{{ n }}</button>
            </div>
          </div>
        </div>
        <div class="block">
          <label class="label">时长</label>
          <div class="seg">
            <button v-for="d in durations" :key="d.value" type="button" :class="{ on: duration === d.value }" :aria-pressed="duration === d.value" @click="duration = d.value">
              {{ d.label }}
            </button>
          </div>
        </div>
        <div class="block switches">
          <div class="switch-row">
            <span>
              <b>原生音效</b>
              <em>同步生成对白、音效和背景音乐</em>
            </span>
            <button type="button" class="switch" role="switch" :aria-checked="audio" aria-label="原生音效" :class="{ on: audio }" @click="audio = !audio"></button>
          </div>
          <div class="switch-row" title="按《人工智能生成合成内容标识办法》，平台生成的视频都带 AI 生成标识">
            <span>
              <b>AI 生成标识</b>
              <em>按国家规定，视频右下角带「AI 生成」字样，文件内写入隐式标识</em>
            </span>
            <button type="button" class="switch on" disabled aria-label="AI 生成标识（始终开启）"></button>
          </div>
          <button type="button" class="advanced-toggle" :aria-expanded="advanced" @click="advanced = !advanced">{{ advanced ? '收起高级设置 ▲' : '高级设置 ▼' }}</button>
          <template v-if="advanced">
            <div class="seed-row">
              <span>
                <b>随机种子</b>
                <em>相同种子与参数可复现相近结果，留空为随机</em>
              </span>
              <input v-model="seed" class="input" aria-label="随机种子" placeholder="随机" inputmode="numeric" />
            </div>
          </template>
        </div>
      </div>

      <div class="form-foot">
        <div class="summary muted"><span>本次生成</span>{{ summary }}</div>
        <button type="button" class="btn btn-primary btn-lg go" :disabled="submitting" @click="submit">
          <span v-if="submitting" class="spinner"></span>
          {{ submitting ? '提交中…' : '生成视频' }}
        </button>
      </div>
    </section>

    <section id="generation-results" class="results" tabindex="-1" aria-label="生成结果" :aria-busy="loadingJobs">
      <div class="results-head">
        <h2>生成进度与结果</h2>
        <span class="muted" role="status">{{ jobsLoadError ? '生成记录暂未更新' : activeCount ? `${activeCount} 个进行中，完成后自动刷新` : '预览视频、查看详情或复用参数' }}</span>
        <router-link to="/works" class="btn btn-sm btn-ghost">全部作品 →</router-link>
      </div>
      <div v-if="loadingJobs && !jobs.length" class="empty panel" role="status"><span class="spinner" aria-hidden="true"></span><p>正在加载生成记录…</p></div>
      <div v-else-if="jobsLoadError" class="load-feedback" role="alert">
        <div><b>{{ jobs.length ? '生成记录未能刷新，下方为上次载入的作品' : '生成记录暂时没有加载出来' }}</b><p>{{ jobsLoadError }}</p></div>
        <button type="button" class="btn btn-sm" :disabled="loadingJobs" @click="loadJobs">重新加载</button>
      </div>
      <div v-else-if="!jobs.length" class="empty panel">
        <b>你的第一件作品，从这里开始</b>
        完善提示词与参数后，点击「生成视频」。<br />生成进度与完成结果会显示在这里。
      </div>
      <div class="result-grid">
        <JobCard v-for="job in jobs" :key="job.id" :job="job" @open="detail = job" @changed="loadJobs" @removed="onRemoved" />
      </div>
    </section>

    <MediaPicker
      v-model:open="picker.open"
      :kind="picker.kind"
      :max="picker.max"
      :title="picker.title"
      :hint="picker.hint"
      @confirm="onPicked"
    />
    <JobDetail :job="detail" @close="detail = null" />
  </div>
</template>

<script setup>
import { computed, defineComponent, h, onBeforeUnmount, onMounted, reactive, ref, watch } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import { api } from '@/api';
import JobCard from '@/components/JobCard.vue';
import JobDetail from '@/components/JobDetail.vue';
import MediaPicker from '@/components/MediaPicker.vue';
import { loadModels, refreshBalance, state, toast } from '@/store';

// 单个图片槽位
const MediaSlot = defineComponent({
  props: { asset: Object, label: String },
  emits: ['pick', 'clear'],
  setup(props, { emit }) {
    return () =>
      props.asset
        ? h('div', { class: 'slot filled' }, [
            h('img', { src: props.asset.url, alt: '' }),
            h('em', props.label),
            h('button', { type: 'button', class: 'x', onClick: () => emit('clear') }, '×')
          ])
        : h('button', { type: 'button', class: 'slot add', onClick: () => emit('pick') }, ['+', h('span', props.label)]);
  }
});

const route = useRoute();
const router = useRouter();

const modes = [
  { value: 't2v', label: '文生视频', desc: '一句话出片' },
  { value: 'i2v', label: '图生视频', desc: '让图片动起来' },
  { value: 'flf', label: '首尾帧', desc: '指定开头结尾' },
  { value: 'ref', label: '全能参考', desc: '图、视频、音频参考' }
];

const mode = ref('t2v');
const prompt = ref('');
const undoPrompt = ref(null);
const model = ref('');
const ratio = ref('16:9');
const resolution = ref('720p');
const duration = ref(5);
const count = ref(1);
const audio = ref(true);
const seed = ref('');
const advanced = ref(false);

const firstFrame = ref(null);
const lastFrame = ref(null);
const extendJob = ref(null);
const refImages = ref([]);
const refVideos = ref([]);
const refAudios = ref([]);

const enhancing = ref(false);
const submitting = ref(false);
const jobs = ref([]);
const loadingJobs = ref(true);
const jobsLoadError = ref('');
const detail = ref(null);

const durations = [
  { value: -1, label: '智能' },
  ...[4, 5, 6, 8, 10, 12, 15].map(v => ({ value: v, label: `${v}秒` }))
];

const currentModel = computed(() => state.models.find(m => m.id === model.value));
const ratioOptions = computed(() => (mode.value === 't2v' ? state.ratios.filter(r => r.value !== 'adaptive') : state.ratios));
const activeCount = computed(() => jobs.value.filter(j => j.status !== 'succeeded' && j.status !== 'failed').length);

const placeholder = computed(
  () =>
    ({
      t2v: '描述你想要的画面：主体、动作、场景、镜头、光线和风格。例如：清晨的江南古镇，一位穿汉服的少女撑着油纸伞走过石桥，镜头缓缓跟随，薄雾弥漫，电影质感。',
      i2v: '描述画面要怎么动：人物动作、镜头运动、氛围变化。例如：她转身微笑，镜头缓慢推近到面部特写，发丝被微风吹起。',
      flf: '描述从首帧到尾帧的变化过程。例如：衣服从白色 T 恤逐渐变成红色礼服，镜头环绕一周。',
      ref: '说明怎么使用参考素材。例如：图1 的女孩穿着图2 的连衣裙，在海边按视频1 的动作跳舞，背景音乐参考音频1。'
    })[mode.value]
);

const summary = computed(() => {
  const m = currentModel.value;
  const d = duration.value === -1 ? '智能时长' : `${duration.value} 秒`;
  return `${m ? m.label : '请选择模型'} · ${resolution.value} · ${d} · ${count.value} 条${audio.value ? ' · 含音效' : ''}`;
});

// ---------------------------------------------------------------- 预设：运镜、风格、光影、场景模板
const presetGroups = [
  {
    key: 'scene',
    label: '场景模板',
    items: [
      { label: '电商产品展示', text: '纯色渐变背景中，一款精致的产品缓慢旋转展示，柔和的轮廓光勾勒质感，镜头由远及近推到细节特写，背景光斑流动，商业广告质感，干净高级。', replace: true },
      { label: '美食特写', text: '热气腾腾的美食特写，酱汁缓缓淋下，食材在慢动作中翻飞，暖色侧逆光，浅景深，镜头缓慢环绕，令人食欲大开的美食广告风格。', replace: true },
      { label: '文旅风光', text: '清晨的山水古镇，云雾在山间流动，阳光穿过云层洒在青瓦白墙上，航拍镜头从高空缓缓下降掠过河面，水面泛起金色波光，电影级风光片质感。', replace: true },
      { label: '品牌宣传', text: '现代城市的黎明，玻璃幕墙反射出第一缕阳光，年轻的创业者走进明亮的办公空间，团队围坐讨论，镜头穿梭其间，节奏明快，充满希望与活力的品牌片质感。', replace: true },
      { label: '人物口播', text: '一位亲和的年轻主播面对镜头，半身中景，背景是简洁的直播间，她微笑着说：“大家好，今天给大家介绍一款超好用的新品。”语气轻快自然，柔光照明。', replace: true },
      { label: '萌宠日常', text: '一只毛茸茸的橘猫在阳光洒满的窗台上伸懒腰，打了个哈欠后好奇地看向镜头，镜头缓慢推近，暖色调，温馨治愈的生活记录风格。', replace: true },
      { label: '科技未来', text: '充满未来感的数据空间，蓝色光线粒子汇聚成一颗发光的芯片，镜头穿梭在光流之中，最后拉远呈现出完整的城市数字孪生，科幻大片质感。', replace: true },
      { label: '国风动画', text: '水墨风格的山水画卷徐徐展开，一只仙鹤从远山飞来掠过湖面，墨色晕染变化，镜头随仙鹤平移，古琴般的意境，国风动画质感。', replace: true }
    ]
  },
  {
    key: 'camera',
    label: '运镜',
    items: [
      { label: '推镜头', text: '镜头缓慢推近' },
      { label: '拉镜头', text: '镜头缓缓拉远，展现全景' },
      { label: '环绕', text: '镜头围绕主体 360 度环绕' },
      { label: '跟拍', text: '镜头跟随主体移动' },
      { label: '摇镜', text: '镜头从左向右缓慢摇过' },
      { label: '俯拍', text: '高角度俯拍' },
      { label: '航拍', text: '无人机航拍视角，从高空掠过' },
      { label: '手持', text: '手持摄影，轻微晃动，纪实感' },
      { label: '一镜到底', text: '一镜到底的长镜头' },
      { label: '固定机位', text: '固定机位，镜头不动' },
      { label: '希区柯克变焦', text: '希区柯克式变焦，背景拉伸' }
    ]
  },
  {
    key: 'style',
    label: '风格',
    items: [
      { label: '电影质感', text: '电影级画面，宽银幕构图，细腻的胶片颗粒' },
      { label: '广告大片', text: '高端商业广告质感，光影考究' },
      { label: '日系清新', text: '日系清新风格，低饱和、明亮通透' },
      { label: '赛博朋克', text: '赛博朋克风格，霓虹灯光，雨夜都市' },
      { label: '国风水墨', text: '中国水墨画风格，留白意境' },
      { label: '3D 动画', text: '3D 动画风格，皮克斯质感' },
      { label: '二次元', text: '日系二次元动漫风格，线条清晰' },
      { label: '复古胶片', text: '复古胶片风格，暖色调，轻微漏光' },
      { label: '纪录片', text: '纪录片风格，自然真实' },
      { label: '黏土定格', text: '黏土定格动画风格' }
    ]
  },
  {
    key: 'light',
    label: '光影氛围',
    items: [
      { label: '黄金时刻', text: '黄昏金色阳光，温暖逆光' },
      { label: '清晨薄雾', text: '清晨柔和的光线，薄雾弥漫' },
      { label: '霓虹夜景', text: '夜晚霓虹灯光，地面反光' },
      { label: '丁达尔光', text: '光束穿过树林形成丁达尔效应' },
      { label: '柔光棚拍', text: '摄影棚柔光，干净背景' },
      { label: '雨天氛围', text: '细雨绵绵，湿润的氛围' },
      { label: '浅景深', text: '浅景深，背景虚化' },
      { label: '慢动作', text: '慢动作镜头' }
    ]
  }
];
const presetTab = ref('scene');
const currentPresets = computed(() => presetGroups.find(g => g.key === presetTab.value)?.items || []);

const applyPreset = item => {
  if (item.replace || !prompt.value.trim()) {
    if (prompt.value.trim() && item.replace && !window.confirm('用模板替换当前提示词？')) return;
    prompt.value = item.text;
    return;
  }
  const sep = /[。，,.！!；;]$/.test(prompt.value.trim()) ? '' : '，';
  prompt.value = `${prompt.value.trim()}${sep}${item.text}`;
};

const inspirations = {
  t2v: [
    '深夜的城市天台，一位少年弹着吉他，远处霓虹闪烁，镜头从背后缓缓环绕到侧面，风吹动他的衣角，温暖又孤独的氛围。',
    '一颗种子在土壤中发芽，嫩芽破土而出迅速长成一棵开满花的树，花瓣随风飘散，延时摄影效果，生机勃勃。',
    '沙漠中一队骆驼在夕阳下缓缓行进，长长的影子投在沙丘上，航拍镜头缓慢拉远，史诗感。',
    '雨后的竹林小路，水珠从竹叶滑落，一只小狐狸探出头张望，镜头低角度跟随，空灵治愈。'
  ],
  i2v: ['人物缓缓转头看向镜头并微笑，微风吹动头发，镜头轻微推近。', '画面中的场景开始流动，云层移动，水面泛起涟漪，镜头缓慢上摇。'],
  flf: ['从首帧自然过渡到尾帧，镜头环绕主体一周，过程中光线由冷变暖。'],
  ref: ['图1 的角色在图2 的场景中漫步，动作参考视频1，镜头跟随，电影质感。']
};
const inspire = () => {
  const list = inspirations[mode.value];
  prompt.value = list[Math.floor(Math.random() * list.length)];
};

// ---------------------------------------------------------------- 交互
const setMode = value => {
  mode.value = value;
  if (value === 't2v' && ratio.value === 'adaptive') ratio.value = '16:9';
  if (value !== 't2v' && ratio.value === '16:9' && !firstFrame.value) ratio.value = 'adaptive';
};

const chooseModel = m => {
  model.value = m.id;
  if (!m.resolutions.includes(resolution.value)) resolution.value = m.default_resolution;
};

const swapFrames = () => {
  [firstFrame.value, lastFrame.value] = [lastFrame.value, firstFrame.value];
};

const ratioIcon = value => {
  const [w, h] = value.split(':').map(Number);
  const scale = 14 / Math.max(w, h);
  return { width: `${Math.round(w * scale)}px`, height: `${Math.round(h * scale)}px` };
};

const picker = reactive({ open: false, kind: 'image', max: 1, title: '', hint: '', target: '' });
const openPicker = target => {
  const config = {
    first: { kind: 'image', max: 1, title: '选择首帧图片', hint: '视频会从这张图开始' },
    last: { kind: 'image', max: 1, title: '选择尾帧图片', hint: '视频会在这张图结束' },
    refImage: { kind: 'image', max: 9 - refImages.value.length, title: '选择参考图', hint: '人物、服装、场景、风格都可以参考' },
    refVideo: { kind: 'video', max: 3 - refVideos.value.length, title: '选择参考视频', hint: '动作、运镜、特效都可以参考' },
    refAudio: { kind: 'audio', max: 3 - refAudios.value.length, title: '选择参考音频', hint: '音色、节奏、配乐参考；需要同时有参考图或视频' }
  }[target];
  Object.assign(picker, config, { target, open: true });
};
const onPicked = assets => {
  if (!assets.length) return;
  if (picker.target === 'first') {
    firstFrame.value = assets[0];
    extendJob.value = null;
  } else if (picker.target === 'last') lastFrame.value = assets[0];
  else if (picker.target === 'refImage') refImages.value.push(...assets);
  else if (picker.target === 'refVideo') refVideos.value.push(...assets);
  else if (picker.target === 'refAudio') refAudios.value.push(...assets);
};

const enhance = async () => {
  enhancing.value = true;
  try {
    const style = '';
    const res = await api.post('/api/prompt/enhance', { prompt: prompt.value, mode: mode.value, style });
    undoPrompt.value = prompt.value;
    prompt.value = res.prompt;
    toast('已帮你扩写，可以继续修改', 'success');
  } catch (e) {
    toast(e.message, 'error');
  } finally {
    enhancing.value = false;
  }
};
const undo = () => {
  prompt.value = undoPrompt.value || '';
  undoPrompt.value = null;
};

const submit = async () => {
  if (!model.value) return toast('请选择模型', 'error');
  const body = {
    model: model.value,
    mode: mode.value,
    prompt: prompt.value,
    ratio: ratio.value,
    resolution: resolution.value,
    duration: duration.value,
    count: count.value,
    audio: audio.value,
    seed: seed.value.trim() || null
  };
  if (mode.value === 'i2v') {
    if (extendJob.value) body.first_frame_job = extendJob.value.id;
    else body.first_frame = firstFrame.value?.id;
  } else if (mode.value === 'flf') {
    body.first_frame = firstFrame.value?.id;
    body.last_frame = lastFrame.value?.id;
  } else if (mode.value === 'ref') {
    body.reference_images = refImages.value.map(a => a.id);
    body.reference_videos = refVideos.value.map(a => a.id);
    body.reference_audios = refAudios.value.map(a => a.id);
  }
  submitting.value = true;
  try {
    const res = await api.post('/api/generate', body);
    const failed = res.jobs.filter(j => j.status === 'failed');
    toast(failed.length ? `已提交 ${res.jobs.length - failed.length} 条，${failed.length} 条失败：${failed[0].error}` : '已提交，正在生成', failed.length ? 'error' : 'success');
    await loadJobs();
    refreshBalance();
  } catch (e) {
    toast(e.message, 'error');
  } finally {
    submitting.value = false;
  }
};

// ---------------------------------------------------------------- 作品列表
const loadJobs = async () => {
  loadingJobs.value = true;
  jobsLoadError.value = '';
  try {
    jobs.value = (await api.get('/api/jobs?limit=30')).jobs;
  } catch (e) {
    jobsLoadError.value = e.message || '请稍后重试。';
  } finally {
    loadingJobs.value = false;
  }
};
const onRemoved = id => {
  jobs.value = jobs.value.filter(j => j.id !== id);
};

let timer = null;
const schedule = () => {
  clearTimeout(timer);
  timer = setTimeout(async () => {
    if (activeCount.value) {
      const before = activeCount.value;
      await loadJobs();
      if (activeCount.value < before) refreshBalance();
    }
    schedule();
  }, 4000);
};

// ---------------------------------------------------------------- 从作品复用参数 / 续写
const applyJob = (job, withMedia) => {
  prompt.value = job.prompt || '';
  if (state.models.some(m => m.id === job.model && m.available !== false)) model.value = job.model;
  const p = job.params || {};
  if (p.resolution) resolution.value = p.resolution;
  if (p.duration) duration.value = Number(p.duration);
  if (typeof p.audio === 'boolean') audio.value = p.audio;
  if (withMedia) {
    setMode(job.mode || 't2v');
    const byRole = role => (job.inputs || []).filter(i => i.role === role && i.asset_id).map(i => ({ id: i.asset_id, url: i.url, poster_url: i.poster }));
    firstFrame.value = byRole('first_frame')[0] || null;
    lastFrame.value = byRole('last_frame')[0] || null;
    refImages.value = byRole('reference_image');
    refVideos.value = byRole('reference_video');
    refAudios.value = byRole('reference_audio');
  } else {
    setMode('t2v');
  }
  if (p.ratio) ratio.value = mode.value === 't2v' && p.ratio === 'adaptive' ? '16:9' : p.ratio;
};

const initFromRoute = async () => {
  const { from, extend, gallery } = route.query;
  try {
    if (from) {
      const job = await api.get(gallery ? `/api/gallery/${from}` : `/api/jobs/${from}`);
      applyJob(job, !gallery);
      toast(gallery ? '已带入同款的提示词和参数' : '已带入这个作品的参数');
    } else if (extend) {
      const job = await api.get(`/api/jobs/${extend}`);
      applyJob(job, false);
      setMode('i2v');
      extendJob.value = job;
      prompt.value = '';
      ratio.value = 'adaptive';
      toast('已用上一段的尾帧作为首帧，写下接下来的剧情吧');
    }
  } catch (e) {
    toast(e.message, 'error');
  }
  if (from || extend) router.replace({ path: '/create' });
};

watch(
  () => state.models,
  models => {
    if (!model.value && models.length) {
      const preferred = models.find(m => m.id === 'doubao-seedance-2-0-260128' && m.available !== false) || models.find(m => m.available !== false) || models[0];
      chooseModel(preferred);
    }
  },
  { immediate: true }
);

onMounted(async () => {
  if (!state.models.length) await loadModels().catch(() => {});
  await initFromRoute();
  await loadJobs();
  schedule();
});

onBeforeUnmount(() => clearTimeout(timer));
</script>

<style scoped>
.create { display: grid; grid-template-columns: minmax(340px, 420px) minmax(0, 1fr); align-items: start; gap: 24px; padding: 28px 32px 40px; max-width: 1800px; margin-inline: auto; }
.create-head { position: relative; grid-column: 1 / -1; padding-right: 180px; }
.results-shortcut { position: absolute; right: 0; bottom: 0; font-size: 12px; color: var(--brand); }
.results-shortcut:hover { text-decoration: underline; text-underline-offset: 4px; }
.create-kicker { display: block; margin-bottom: 7px; color: var(--brand-2); font-size: 12px; }
.create-head h1 { margin: 0; font-size: 28px; line-height: 1.4; font-weight: 600; letter-spacing: -.6px; }
.create-head p { margin: 8px 0 0; color: var(--text-2); font-size: 14px; }
.form { position: sticky; top: 24px; display: flex; flex-direction: column; height: calc(100vh - 48px); height: calc(100dvh - 48px); max-height: 1100px; overflow: hidden; }
.form-scroll { flex: 1; min-height: 0; overflow: auto; padding: 20px 20px 4px; }
.section-title { display: flex; align-items: center; gap: 8px; margin: 0 0 16px; padding-top: 8px; font-size: 14px; font-weight: 600; }
.section-title span { display: inline-flex; align-items: center; justify-content: center; width: 24px; height: 24px; border-radius: 50%; background: var(--coral-soft); color: #9B4E3A; font-size: 11px; font-variant-numeric: tabular-nums; letter-spacing: .5px; }
.modes { display: grid; grid-template-columns: repeat(4, minmax(0, 1fr)); gap: 6px; margin-bottom: 24px; }
.modes button { display: flex; flex-direction: column; align-items: center; justify-content: center; gap: 4px; min-height: 72px; padding: 10px 4px; border-radius: 6px; border: 1px solid var(--line); background: var(--panel); color: var(--text-2); }
.modes button b { font-size: 12px; font-weight: 500; white-space: nowrap; }
.modes button span { font-size: 10px; color: var(--text-3); line-height: 1.4; }
.modes button.on { border-color: var(--brand); color: var(--brand); background: var(--brand-soft); }
.modes button.on b { font-weight: 600; }
.block { margin-bottom: 24px; }
.block.two { display: grid; grid-template-columns: 1fr 1fr; gap: 16px; }
.label-row { display: flex; justify-content: space-between; }
.count { font-size: 12px; }
.tip { margin: 8px 0 0; font-size: 12px; line-height: 1.6; color: var(--text-3); }
.frames { display: flex; align-items: center; gap: 10px; flex-wrap: wrap; }
.swap { width: 32px; height: 32px; border-radius: 6px; border: 1px solid var(--line); background: var(--panel); color: var(--text-2); }
.refs { display: flex; flex-wrap: wrap; gap: 8px; }
:deep(.slot) { position: relative; width: 116px; height: 116px; display: flex; flex-direction: column; align-items: center; justify-content: center; gap: 4px; overflow: hidden; border-radius: 6px; border: 1.5px dashed var(--line-2); background: var(--bg-2); color: var(--text-2); font-size: 22px; }
:deep(.slot span) { font-size: 12px; }
:deep(.slot.add:hover) { border-color: var(--brand); color: var(--brand); background: var(--brand-soft); }
:deep(.slot.filled) { border-style: solid; border-color: var(--line); }
:deep(.slot.small) { width: 80px; height: 80px; font-size: 12px; }
:deep(.slot img) { position: absolute; inset: 0; width: 100%; height: 100%; object-fit: cover; }
:deep(.slot em) { position: absolute; left: 0; right: 0; bottom: 0; padding: 2px; font-size: 11px; font-style: normal; text-align: center; color: #FFF; background: rgba(16, 44, 67, .8); }
:deep(.slot .x) { position: absolute; top: 4px; right: 4px; width: 24px; height: 24px; border: none; border-radius: 50%; font-size: 14px; line-height: 1; color: #FFF; background: rgba(16, 44, 67, .8); }
:deep(.slot.audio) { font-size: 26px; color: var(--brand-2); }
.prompt-tools { display: flex; flex-wrap: wrap; gap: 6px; margin: 8px 0 12px; }
.magic { border-color: #B9D1EC; background: var(--brand-soft); color: var(--brand); }
.presets { padding: 12px; border-radius: 6px; border: 1px solid var(--line); background: var(--bg-2); }
.preset-tabs { display: flex; flex-wrap: wrap; gap: 14px; margin-bottom: 10px; }
.preset-tabs button { padding: 0 0 6px; border: none; border-bottom: 2px solid transparent; background: none; font-size: 12px; color: var(--text-2); }
.preset-tabs button.on { border-bottom-color: var(--brand); color: var(--brand); font-weight: 600; }
.models { display: grid; gap: 8px; }
.model { display: flex; flex-direction: column; gap: 4px; padding: 12px; border-radius: 6px; border: 1px solid var(--line); background: var(--panel); text-align: left; }
.model.on { border-color: var(--brand); background: var(--brand-soft); }
.model:disabled { opacity: .5; cursor: not-allowed; }
.model-top { display: flex; flex-wrap: wrap; align-items: center; gap: 8px; }
.model-top b { font-size: 13px; font-weight: 500; }
.model.on .model-top b { color: var(--brand); font-weight: 600; }
.model-desc { font-size: 12px; color: var(--text-2); }
.ratio-icon { display: inline-block; margin-right: 5px; vertical-align: -2px; border: 1.5px solid currentColor; border-radius: 2px; }
.switches { padding-top: 4px; border-top: 1px solid var(--line); }
.switch-row, .seed-row { display: flex; align-items: center; justify-content: space-between; gap: 12px; padding: 10px 0; }
.switch-row span, .seed-row span { display: flex; flex-direction: column; gap: 4px; }
.switch-row b, .seed-row b { font-size: 13px; font-weight: 500; }
.switch-row em, .seed-row em { font-size: 12px; line-height: 1.5; font-style: normal; color: var(--text-3); }
.seed-row .input { width: 108px; flex-shrink: 0; }
.advanced-toggle { padding: 10px 0; border: none; background: none; font-size: 12px; color: var(--brand); }
.form-foot { padding: 16px 20px 20px; border-top: 1px solid var(--line); background: var(--panel); }
.summary { margin-bottom: 12px; font-size: 12px; line-height: 1.6; }
.summary span { display: block; margin-bottom: 4px; color: var(--text-2); font-weight: 500; }
.go { width: 100%; }
.results { min-width: 0; scroll-margin-top: 24px; }
.results .load-feedback { margin-bottom: 16px; }
.results-head { display: flex; flex-wrap: wrap; align-items: baseline; gap: 8px 12px; margin-bottom: 16px; }
.results-head h2 { margin: 0; font-size: 18px; font-weight: 600; }
.results-head > .muted { font-size: 12px; }
.results-head .btn { margin-left: auto; }
.result-grid { display: grid; grid-template-columns: repeat(auto-fill, minmax(min(280px, 100%), 1fr)); gap: 16px; align-items: start; }
.results .empty { padding-block: 64px; }
@media (max-width: 1340px) { .create { grid-template-columns: 360px minmax(0, 1fr); padding: 24px; } .block.two { grid-template-columns: 1fr; } }
@media (max-width: 1100px) { .create { grid-template-columns: minmax(0, 1fr); } .form { position: static; height: auto; max-height: none; } .form-scroll { overflow: visible; } .block.two { grid-template-columns: 1fr 1fr; } .form-foot { position: sticky; bottom: 0; z-index: 10; } }
@media (max-width: 760px) { .create { padding: 24px 16px 36px; gap: 20px; } .create-head { padding-right: 0; } .create-head h1 { font-size: 22px; } .results-shortcut { position: static; display: inline-block; padding: 10px 0 0; } .form-scroll { padding: 16px 16px 0; } .form-foot { padding: 16px; } .block.two { grid-template-columns: 1fr; } .modes { grid-template-columns: repeat(2, minmax(0, 1fr)); } .modes button { min-height: 64px; } .modes button b { font-size: 13px; } .modes button span { font-size: 12px; } .preset-tabs button { min-height: 36px; } .results-head .btn { margin-left: 0; } }
</style>

