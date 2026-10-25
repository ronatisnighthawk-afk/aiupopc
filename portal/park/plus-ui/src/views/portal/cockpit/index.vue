<template>
  <div class="cockpit">
    <header class="ck-header">
      <div class="ck-brand">
        <img src="@/assets/logo/logo.svg" alt="logo" />
        <span>AIupOPC 社区</span>
      </div>
      <h1>运营监测驾驶舱</h1>
      <div class="ck-tools">
        <span class="ck-clock">{{ clock }}</span>
        <span class="ck-live"><i></i>{{ updatedText }}</span>
        <button type="button" @click="load">刷新</button>
        <button type="button" @click="toggleFullscreen">{{ fullscreen ? '退出全屏' : '全屏' }}</button>
        <button type="button" @click="router.push('/index')">返回后台</button>
      </div>
    </header>

    <main class="ck-body">
      <!-- 左列：入驻主体 -->
      <section class="ck-col">
        <div class="ck-panel">
          <h3>入驻主体</h3>
          <div class="ck-pair">
            <div>
              <b>{{ fmt(totals.settledCount) }}</b>
              <span>已入驻 OPC</span>
            </div>
            <div>
              <b class="warn">{{ fmt(totals.pendingOpcApply) }}</b>
              <span>待审核申请</span>
            </div>
          </div>
          <div ref="industryRef" class="ck-chart"></div>
        </div>
        <div class="ck-panel">
          <h3>入驻增长（近 12 周累计）</h3>
          <div ref="trendRef" class="ck-chart"></div>
        </div>
        <div class="ck-panel">
          <h3>主体结构</h3>
          <div class="ck-split">
            <div ref="entityRef" class="ck-chart"></div>
            <div ref="settleTypeRef" class="ck-chart"></div>
          </div>
        </div>
      </section>

      <!-- 中列：核心指标、运营闭环、供需 -->
      <section class="ck-col ck-col--center">
        <div class="ck-kpis">
          <div v-for="item in kpis" :key="item.label" class="ck-kpi">
            <span>{{ item.label }}</span>
            <b>{{ fmt(item.value) }}</b>
            <em>{{ item.note }}</em>
          </div>
        </div>

        <div class="ck-panel ck-loop-panel">
          <h3>运营闭环</h3>
          <div class="ck-loop">
            <template v-for="(node, index) in loopNodes" :key="node.name">
              <div class="ck-node" :class="{ 'ck-node--soon': node.soon }">
                <span class="ck-node-ring">
                  <b>{{ node.soon ? '—' : fmt(node.value) }}</b>
                </span>
                <strong>{{ node.name }}</strong>
                <small>{{ node.note }}</small>
              </div>
              <div v-if="index < loopNodes.length - 1" class="ck-link"><i></i></div>
            </template>
          </div>
        </div>

        <div class="ck-panel ck-grow">
          <h3>供需对接</h3>
          <div class="ck-split ck-split--wide">
            <div ref="demandTypeRef" class="ck-chart"></div>
            <div ref="demandTrackRef" class="ck-chart"></div>
          </div>
          <div class="ck-match">
            <span v-for="item in matchItems" :key="item.label">
              {{ item.label }} <b>{{ fmt(item.value) }}</b>
            </span>
          </div>
        </div>
      </section>

      <!-- 右列：AI 资源、服务大厅、最新动态 -->
      <section class="ck-col">
        <div class="ck-panel">
          <h3>AI 资源使用（近 30 天）</h3>
          <template v-if="token.connected">
            <div class="ck-triple">
              <div>
                <b>{{ fmt(token.calls) }}</b>
                <span>调用次数</span>
              </div>
              <div>
                <b>{{ fmtBig(token.tokens) }}</b>
                <span>Token 用量</span>
              </div>
              <div>
                <b>{{ token.amount ?? 0 }}</b>
                <span>消耗（元）</span>
              </div>
            </div>
            <div v-if="(token.calls || 0) > 0" ref="usageRef" class="ck-chart"></div>
            <p v-else class="ck-empty">暂无调用记录，使用 Token 超市或 AIGC 平台后自动统计</p>
          </template>
          <p v-else class="ck-empty">{{ token.message || '尚未接入 Token 平台' }}</p>
        </div>
        <div class="ck-panel">
          <h3>服务大厅</h3>
          <div class="ck-split">
            <div ref="serviceRef" class="ck-chart"></div>
            <div ref="gaugeRef" class="ck-chart"></div>
          </div>
        </div>
        <div class="ck-panel ck-grow">
          <h3>最新动态</h3>
          <div class="ck-ticker">
            <ul :class="{ scrolling: events.length > 6 }" :style="{ animationDuration: `${events.length * 3}s` }">
              <li v-for="(item, index) in tickerItems" :key="index">
                <span class="ck-tag" :class="`ck-tag--${tagClass(item.type)}`">{{ item.type }}</span>
                <span class="ck-text">{{ item.text }}{{ eventSuffix(item) }}</span>
                <time>{{ shortTime(item.time) }}</time>
              </li>
            </ul>
          </div>
        </div>
      </section>
    </main>
  </div>
</template>

<script setup name="Cockpit" lang="ts">
import * as echarts from 'echarts';
import { getCockpit } from '@/api/portal/stats';
import type { CockpitEvent, NameValue, PortalCockpitVO } from '@/api/portal/stats/types';
import { useDict } from '@/utils/dict';

const router = useRouter();
const dicts = toRefs<any>(
  useDict(
    'portal_opc_industry',
    'portal_opc_entity_type',
    'portal_opc_settle_type',
    'portal_job_type',
    'portal_student_track',
    'portal_coop_type',
    'portal_coop_status',
    'portal_job_apply_status'
  )
);

const data = ref<PortalCockpitVO | null>(null);
const clock = ref('');
const fullscreen = ref(false);

const industryRef = ref<HTMLElement>();
const trendRef = ref<HTMLElement>();
const entityRef = ref<HTMLElement>();
const settleTypeRef = ref<HTMLElement>();
const demandTypeRef = ref<HTMLElement>();
const demandTrackRef = ref<HTMLElement>();
const usageRef = ref<HTMLElement>();
const serviceRef = ref<HTMLElement>();
const gaugeRef = ref<HTMLElement>();

const charts = new Map<string, echarts.ECharts>();

const PALETTE = ['#4f8cff', '#1fd1b2', '#ffb547', '#ff7a45', '#a78bfa', '#5ad8a6', '#f7d26a', '#ff6b9a'];
const AXIS = { color: 'rgba(200, 220, 255, 0.65)', fontSize: 11 };
const GRID_LINE = { lineStyle: { color: 'rgba(120, 160, 255, 0.12)' } };

const totals = computed(() => data.value?.totals || ({} as any));
const token = computed(() => data.value?.token || { connected: false });
const events = computed<CockpitEvent[]>(() => data.value?.events || []);
/** 动态超过一屏时复制一份，实现无缝滚动 */
const tickerItems = computed(() => (events.value.length > 6 ? [...events.value, ...events.value] : events.value));

const updatedText = computed(() => (data.value ? `更新于 ${data.value.generatedAt?.slice(11, 19) || ''}` : '加载中'));

const kpis = computed(() => [
  { label: '入驻 OPC', value: totals.value.settledCount, note: '审核通过的主体' },
  { label: '注册会员', value: totals.value.memberCount, note: '门户注册账号' },
  { label: '在架需求', value: totals.value.jobCount, note: '供需大厅' },
  { label: '承接报名', value: totals.value.matchCount, note: '累计报名' },
  { label: '服务申请', value: totals.value.serviceCount, note: '服务 / 政策 / 活动' },
  { label: 'AI 能力', value: (totals.value.modelCount || 0) + (totals.value.agentCount || 0), note: '模型 + 智能体' }
]);

const selectedCount = computed(() => dist(data.value?.matchStatusDist).find(item => item.name === '1')?.value || 0);

const loopNodes = computed(() => [
  { name: '入驻', value: totals.value.settledCount, note: '已入驻 OPC' },
  { name: '领券', value: 0, note: '算力券 / 模型券', soon: true },
  { name: '用 AI', value: token.value.calls || 0, note: '近 30 天调用' },
  { name: '接订单', value: selectedCount.value, note: '选定承接' },
  { name: '出成果', value: totals.value.workCount, note: '公开作品' }
]);

const matchItems = computed(() => {
  const items = dist(data.value?.matchStatusDist);
  const count = (status: string) => items.find(item => item.name === status)?.value || 0;
  return [
    { label: '在架需求', value: totals.value.jobCount },
    { label: '报名待处理', value: count('0') },
    { label: '已选定承接', value: count('1') },
    { label: '需求待审核', value: totals.value.pendingTask }
  ];
});

function dist(list?: NameValue[]) {
  return list || [];
}

function labelOf(dictName: string, value: string) {
  const options = dicts[dictName]?.value || [];
  return options.find((item: any) => item.value === value)?.label || value || '未分类';
}

function named(list: NameValue[] | undefined, dictName: string) {
  return dist(list).map(item => ({ name: labelOf(dictName, item.name), value: item.value }));
}

function fmt(value?: number) {
  return (value ?? 0).toLocaleString();
}

function fmtBig(value?: number) {
  const n = value ?? 0;
  if (n >= 100000000) return `${(n / 100000000).toFixed(2)}亿`;
  if (n >= 10000) return `${(n / 10000).toFixed(1)}万`;
  return n.toLocaleString();
}

function shortTime(time: string) {
  return time ? time.slice(5, 16) : '';
}

function tagClass(type: string) {
  return { 入驻申请: 'blue', 承接报名: 'mint', 服务申请: 'amber', 需求发布: 'violet' }[type] || 'blue';
}

function eventSuffix(item: CockpitEvent) {
  if (item.type === '服务申请') return ` · ${labelOf('portal_coop_type', item.tag)}`;
  if (item.type === '需求发布') return ` · ${labelOf('portal_job_type', item.tag)}`;
  return '';
}

/* ---------------- 图表 ---------------- */

function chartOf(key: string, el?: HTMLElement) {
  if (!el) return undefined;
  let chart = charts.get(key);
  if (chart && chart.getDom() !== el) {
    chart.dispose();
    chart = undefined;
  }
  if (!chart) {
    chart = echarts.init(el);
    charts.set(key, chart);
  }
  return chart;
}

function donut(list: { name: string; value: number }[], title = '') {
  return {
    color: PALETTE,
    tooltip: { trigger: 'item', formatter: '{b}：{c}（{d}%）' },
    title: title ? { text: title, left: 'center', top: 0, textStyle: { color: '#cfe0ff', fontSize: 12, fontWeight: 'normal' } } : undefined,
    legend: { show: false },
    series: [
      {
        type: 'pie',
        radius: title ? ['38%', '62%'] : ['45%', '70%'],
        center: ['50%', title ? '58%' : '52%'],
        itemStyle: { borderColor: '#0a1633', borderWidth: 2 },
        label: { color: '#cfe0ff', fontSize: 11, formatter: '{b}\n{c}' },
        labelLine: { lineStyle: { color: 'rgba(200,220,255,0.4)' } },
        data: list
      }
    ]
  };
}

function hbar(list: { name: string; value: number }[], title = '') {
  const rows = [...list].reverse();
  return {
    title: title ? { text: title, left: 'center', top: 0, textStyle: { color: '#cfe0ff', fontSize: 12, fontWeight: 'normal' } } : undefined,
    grid: { left: 8, right: 36, top: title ? 26 : 8, bottom: 6, containLabel: true },
    tooltip: { trigger: 'axis', axisPointer: { type: 'shadow' } },
    xAxis: { type: 'value', axisLabel: { show: false }, splitLine: GRID_LINE },
    yAxis: { type: 'category', data: rows.map(r => r.name), axisLabel: AXIS, axisLine: { show: false }, axisTick: { show: false } },
    series: [
      {
        type: 'bar',
        barWidth: 10,
        data: rows.map(r => r.value),
        label: { show: true, position: 'right', color: '#e6f0ff', fontSize: 11 },
        itemStyle: {
          borderRadius: 5,
          color: new echarts.graphic.LinearGradient(0, 0, 1, 0, [
            { offset: 0, color: '#1b4fd0' },
            { offset: 1, color: '#1fd1b2' }
          ])
        }
      }
    ]
  };
}

function render() {
  const d = data.value;
  if (!d) return;

  chartOf('industry', industryRef.value)?.setOption(donut(named(d.industryDist, 'portal_opc_industry')), true);

  chartOf('trend', trendRef.value)?.setOption(
    {
      grid: { left: 8, right: 16, top: 16, bottom: 4, containLabel: true },
      tooltip: { trigger: 'axis' },
      xAxis: { type: 'category', boundaryGap: false, data: dist(d.settleTrend).map(i => i.name), axisLabel: AXIS, axisLine: GRID_LINE },
      yAxis: { type: 'value', minInterval: 1, axisLabel: AXIS, splitLine: GRID_LINE },
      series: [
        {
          name: '累计入驻',
          type: 'line',
          smooth: true,
          symbolSize: 6,
          data: dist(d.settleTrend).map(i => i.value),
          lineStyle: { width: 3, color: '#1fd1b2' },
          itemStyle: { color: '#1fd1b2' },
          areaStyle: {
            color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
              { offset: 0, color: 'rgba(31, 209, 178, 0.45)' },
              { offset: 1, color: 'rgba(31, 209, 178, 0)' }
            ])
          }
        }
      ]
    },
    true
  );

  chartOf('entity', entityRef.value)?.setOption(donut(named(d.entityDist, 'portal_opc_entity_type'), '主体类型'), true);
  chartOf('settleType', settleTypeRef.value)?.setOption(donut(named(d.settleTypeDist, 'portal_opc_settle_type'), '入驻形式'), true);
  chartOf('demandType', demandTypeRef.value)?.setOption(hbar(named(d.demandTypeDist, 'portal_job_type'), '需求类型'), true);
  chartOf('demandTrack', demandTrackRef.value)?.setOption(donut(named(d.demandTrackDist, 'portal_student_track'), '产业方向'), true);

  const services = named(
    dist(d.serviceTypeDist).filter(item => Number(item.name) >= 11),
    'portal_coop_type'
  ).slice(0, 6);
  chartOf('service', serviceRef.value)?.setOption(hbar(services, '服务类型'), true);

  const status = dist(d.serviceStatusDist);
  const total = status.reduce((sum, item) => sum + item.value, 0);
  const done = status.filter(item => item.name === '1' || item.name === '2').reduce((sum, item) => sum + item.value, 0);
  const rate = total ? Math.round((done / total) * 100) : 0;
  chartOf('gauge', gaugeRef.value)?.setOption(
    {
      title: { text: '办结率', left: 'center', top: 0, textStyle: { color: '#cfe0ff', fontSize: 12, fontWeight: 'normal' } },
      series: [
        {
          type: 'gauge',
          center: ['50%', '62%'],
          radius: '82%',
          startAngle: 210,
          endAngle: -30,
          progress: { show: true, width: 10, itemStyle: { color: '#1fd1b2' } },
          axisLine: { lineStyle: { width: 10, color: [[1, 'rgba(120,160,255,0.15)']] } },
          axisTick: { show: false },
          splitLine: { show: false },
          axisLabel: { show: false },
          pointer: { show: false },
          detail: { valueAnimation: true, formatter: '{value}%', color: '#e6f0ff', fontSize: 20, offsetCenter: [0, '6%'] },
          data: [{ value: rate }]
        }
      ]
    },
    true
  );

  const t = d.token;
  if (t?.connected && (t.calls || 0) > 0) {
    nextTick(() => {
      chartOf('usage', usageRef.value)?.setOption(
        {
          grid: { left: 8, right: 16, top: 16, bottom: 4, containLabel: true },
          tooltip: { trigger: 'axis' },
          xAxis: { type: 'category', data: (t.byDay || []).map(i => i.day), axisLabel: AXIS, axisLine: GRID_LINE },
          yAxis: { type: 'value', minInterval: 1, axisLabel: AXIS, splitLine: GRID_LINE },
          series: [
            {
              name: '调用次数',
              type: 'bar',
              barWidth: 8,
              data: (t.byDay || []).map(i => i.calls),
              itemStyle: { borderRadius: 4, color: '#4f8cff' }
            }
          ]
        },
        true
      );
    });
  }
}

const resizeAll = () => charts.forEach(chart => chart.resize());

/* ---------------- 数据与时钟 ---------------- */

const load = async () => {
  try {
    const res = await getCockpit();
    data.value = res.data;
    await nextTick();
    render();
  } catch {
    // 错误信息已由请求工具提示
  }
};

const tick = () => {
  const now = new Date();
  const pad = (n: number) => String(n).padStart(2, '0');
  const week = '日一二三四五六'[now.getDay()];
  clock.value = `${now.getFullYear()}-${pad(now.getMonth() + 1)}-${pad(now.getDate())} 星期${week} ${pad(now.getHours())}:${pad(now.getMinutes())}:${pad(now.getSeconds())}`;
};

const toggleFullscreen = async () => {
  try {
    if (document.fullscreenElement) {
      await document.exitFullscreen();
    } else {
      await document.documentElement.requestFullscreen();
    }
  } catch {
    // 浏览器不允许时忽略
  }
};

const onFullscreenChange = () => {
  fullscreen.value = !!document.fullscreenElement;
  setTimeout(resizeAll, 200);
};

// 字典加载完成后刷新图表上的文字
watch(
  () => Object.values(dicts).map((item: any) => item.value?.length),
  () => render(),
  { deep: true }
);

let clockTimer: number | undefined;
let refreshTimer: number | undefined;

onMounted(() => {
  tick();
  load();
  clockTimer = window.setInterval(tick, 1000);
  refreshTimer = window.setInterval(load, 60000);
  window.addEventListener('resize', resizeAll);
  document.addEventListener('fullscreenchange', onFullscreenChange);
});

onBeforeUnmount(() => {
  window.clearInterval(clockTimer);
  window.clearInterval(refreshTimer);
  window.removeEventListener('resize', resizeAll);
  document.removeEventListener('fullscreenchange', onFullscreenChange);
  charts.forEach(chart => chart.dispose());
  charts.clear();
});
</script>

<style lang="scss" scoped>
.cockpit {
  position: fixed;
  inset: 0;
  z-index: 2100;
  display: flex;
  flex-direction: column;
  overflow: hidden;
  color: #e6f0ff;
  font-family: 'HarmonyOS Sans SC', 'PingFang SC', 'Microsoft YaHei', sans-serif;
  background:
    radial-gradient(1200px 600px at 50% -10%, rgba(27, 79, 208, 0.45), transparent 60%),
    radial-gradient(800px 500px at 100% 100%, rgba(16, 168, 143, 0.18), transparent 60%),
    linear-gradient(180deg, #050b1f 0%, #071331 100%);

  &::before {
    content: '';
    position: absolute;
    inset: 0;
    pointer-events: none;
    background-image:
      linear-gradient(rgba(79, 140, 255, 0.05) 1px, transparent 1px),
      linear-gradient(90deg, rgba(79, 140, 255, 0.05) 1px, transparent 1px);
    background-size: 40px 40px;
  }
}

.ck-header {
  position: relative;
  display: grid;
  grid-template-columns: 1fr auto 1fr;
  align-items: center;
  height: 64px;
  padding: 0 24px;
  background: linear-gradient(180deg, rgba(27, 79, 208, 0.25), transparent);
  border-bottom: 1px solid rgba(79, 140, 255, 0.25);

  h1 {
    margin: 0;
    padding: 0 48px;
    font-size: clamp(20px, 1.8vw, 32px);
    letter-spacing: 6px;
    background: linear-gradient(90deg, #8fb6ff, #ffffff, #8fe3d1);
    -webkit-background-clip: text;
    background-clip: text;
    color: transparent;
    text-shadow: 0 0 24px rgba(79, 140, 255, 0.35);
  }
}

.ck-brand {
  display: flex;
  align-items: center;
  gap: 10px;
  font-size: 15px;
  color: #cfe0ff;

  img {
    width: 32px;
    height: 32px;
    border-radius: 9px;
  }
}

.ck-tools {
  display: flex;
  align-items: center;
  justify-content: flex-end;
  gap: 10px;
  font-size: 13px;

  button {
    height: 28px;
    padding: 0 12px;
    border-radius: 6px;
    font-size: 12px;
    color: #cfe0ff;
    cursor: pointer;
    background: rgba(79, 140, 255, 0.12);
    border: 1px solid rgba(79, 140, 255, 0.35);

    &:hover {
      color: #fff;
      background: rgba(79, 140, 255, 0.28);
    }
  }
}

.ck-clock {
  font-family: ui-monospace, Menlo, Consolas, monospace;
  color: #8fb6ff;
}

.ck-live {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  color: #8fe3d1;

  i {
    width: 7px;
    height: 7px;
    border-radius: 50%;
    background: #1fd1b2;
    animation: ck-pulse 1.8s infinite;
  }
}

@keyframes ck-pulse {
  0% {
    box-shadow: 0 0 0 0 rgba(31, 209, 178, 0.6);
  }
  100% {
    box-shadow: 0 0 0 8px rgba(31, 209, 178, 0);
  }
}

.ck-body {
  position: relative;
  flex: 1;
  min-height: 0;
  display: grid;
  grid-template-columns: 1fr 1.55fr 1fr;
  gap: 14px;
  padding: 14px 18px 18px;
}

.ck-col {
  min-height: 0;
  display: grid;
  grid-template-rows: 1.2fr 1fr 1fr;
  gap: 14px;
}

.ck-col--center {
  grid-template-rows: auto 0.9fr 1.3fr;
}

.ck-panel {
  position: relative;
  min-height: 0;
  display: flex;
  flex-direction: column;
  padding: 12px 14px;
  border-radius: 10px;
  background: linear-gradient(180deg, rgba(16, 36, 84, 0.72), rgba(9, 22, 54, 0.72));
  border: 1px solid rgba(79, 140, 255, 0.22);
  box-shadow: inset 0 0 24px rgba(79, 140, 255, 0.08);

  &::after {
    content: '';
    position: absolute;
    top: -1px;
    left: 14px;
    width: 60px;
    height: 2px;
    background: linear-gradient(90deg, #1fd1b2, transparent);
  }

  h3 {
    margin: 0 0 8px;
    padding-left: 10px;
    font-size: 14px;
    font-weight: 600;
    letter-spacing: 1px;
    color: #e6f0ff;
    border-left: 3px solid #4f8cff;
  }
}

.ck-chart {
  flex: 1;
  min-height: 0;
  width: 100%;
}

.ck-split {
  flex: 1;
  min-height: 0;
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 8px;

  .ck-chart {
    height: 100%;
  }
}

.ck-split--wide {
  grid-template-columns: 1.2fr 1fr;
}

.ck-pair,
.ck-triple {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 10px;
  margin-bottom: 4px;

  div {
    display: flex;
    flex-direction: column;
    gap: 2px;
    padding: 8px 10px;
    border-radius: 8px;
    background: rgba(79, 140, 255, 0.08);
  }

  b {
    font-size: clamp(20px, 1.6vw, 28px);
    color: #8fe3d1;

    &.warn {
      color: #ffb547;
    }
  }

  span {
    font-size: 12px;
    color: rgba(200, 220, 255, 0.65);
  }
}

.ck-triple {
  grid-template-columns: repeat(3, 1fr);

  b {
    font-size: clamp(16px, 1.3vw, 22px);
    color: #8fb6ff;
  }
}

.ck-empty {
  flex: 1;
  display: grid;
  place-items: center;
  margin: 0;
  padding: 0 12px;
  text-align: center;
  font-size: 13px;
  color: rgba(200, 220, 255, 0.55);
}

.ck-kpis {
  display: grid;
  grid-template-columns: repeat(6, 1fr);
  gap: 10px;
}

.ck-kpi {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 2px;
  padding: 12px 6px;
  border-radius: 10px;
  text-align: center;
  background: linear-gradient(180deg, rgba(27, 79, 208, 0.35), rgba(9, 22, 54, 0.6));
  border: 1px solid rgba(79, 140, 255, 0.3);

  span {
    font-size: 12px;
    color: rgba(200, 220, 255, 0.75);
  }

  b {
    font-family: 'DIN Alternate', 'Bahnschrift', ui-monospace, monospace;
    font-size: clamp(22px, 2vw, 36px);
    line-height: 1.2;
    color: #ffffff;
    text-shadow: 0 0 16px rgba(79, 140, 255, 0.6);
  }

  em {
    font-style: normal;
    font-size: 11px;
    color: rgba(200, 220, 255, 0.5);
  }
}

.ck-loop {
  flex: 1;
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0 6px;
}

.ck-node {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 6px;
  min-width: 0;
  text-align: center;

  strong {
    font-size: 15px;
    letter-spacing: 2px;
  }

  small {
    font-size: 11px;
    color: rgba(200, 220, 255, 0.55);
  }
}

.ck-node-ring {
  width: clamp(64px, 5.6vw, 96px);
  height: clamp(64px, 5.6vw, 96px);
  display: grid;
  place-items: center;
  border-radius: 50%;
  background: radial-gradient(circle, rgba(31, 209, 178, 0.25), rgba(27, 79, 208, 0.15) 70%);
  border: 2px solid rgba(31, 209, 178, 0.7);
  box-shadow:
    0 0 18px rgba(31, 209, 178, 0.35),
    inset 0 0 18px rgba(31, 209, 178, 0.25);

  b {
    font-family: 'DIN Alternate', 'Bahnschrift', ui-monospace, monospace;
    font-size: clamp(16px, 1.4vw, 24px);
  }
}

.ck-node--soon .ck-node-ring {
  border-style: dashed;
  border-color: rgba(255, 181, 71, 0.7);
  box-shadow: 0 0 14px rgba(255, 181, 71, 0.25);
  background: radial-gradient(circle, rgba(255, 181, 71, 0.15), transparent 70%);
}

.ck-link {
  position: relative;
  flex: 1;
  height: 2px;
  margin: 0 6px 34px;
  overflow: hidden;
  background: rgba(79, 140, 255, 0.25);

  i {
    position: absolute;
    top: 0;
    left: -40%;
    width: 40%;
    height: 100%;
    background: linear-gradient(90deg, transparent, #8fe3d1, transparent);
    animation: ck-flow 2.2s linear infinite;
  }
}

@keyframes ck-flow {
  to {
    left: 100%;
  }
}

.ck-grow {
  min-height: 0;
}

.ck-match {
  display: flex;
  justify-content: space-around;
  padding-top: 6px;
  font-size: 12px;
  color: rgba(200, 220, 255, 0.7);
  border-top: 1px dashed rgba(79, 140, 255, 0.2);

  b {
    margin-left: 4px;
    font-size: 16px;
    color: #8fe3d1;
  }
}

.ck-ticker {
  flex: 1;
  min-height: 0;
  overflow: hidden;
  mask-image: linear-gradient(180deg, transparent, #000 10%, #000 90%, transparent);

  ul {
    margin: 0;
    padding: 0;
    list-style: none;

    &.scrolling {
      animation: ck-scroll linear infinite;
    }
  }

  li {
    display: flex;
    align-items: center;
    gap: 8px;
    padding: 7px 2px;
    font-size: 12px;
    border-bottom: 1px dashed rgba(79, 140, 255, 0.15);
  }

  time {
    flex-shrink: 0;
    color: rgba(200, 220, 255, 0.5);
    font-family: ui-monospace, Menlo, Consolas, monospace;
  }
}

.ck-ticker:hover ul {
  animation-play-state: paused;
}

@keyframes ck-scroll {
  from {
    transform: translateY(0);
  }
  to {
    transform: translateY(-50%);
  }
}

.ck-text {
  flex: 1;
  min-width: 0;
  overflow: hidden;
  white-space: nowrap;
  text-overflow: ellipsis;
  color: #dbe7ff;
}

.ck-tag {
  flex-shrink: 0;
  padding: 1px 6px;
  border-radius: 4px;
  font-size: 11px;
}

.ck-tag--blue {
  color: #8fb6ff;
  background: rgba(79, 140, 255, 0.18);
}

.ck-tag--mint {
  color: #8fe3d1;
  background: rgba(31, 209, 178, 0.18);
}

.ck-tag--amber {
  color: #ffd08a;
  background: rgba(255, 181, 71, 0.18);
}

.ck-tag--violet {
  color: #c9b6ff;
  background: rgba(167, 139, 250, 0.18);
}

@media (max-width: 1100px) {
  .cockpit {
    overflow: auto;
  }

  .ck-body {
    grid-template-columns: 1fr;
  }

  .ck-col,
  .ck-col--center {
    grid-template-rows: none;
  }

  .ck-panel {
    min-height: 260px;
  }

  .ck-kpis {
    grid-template-columns: repeat(3, 1fr);
  }
}
</style>
