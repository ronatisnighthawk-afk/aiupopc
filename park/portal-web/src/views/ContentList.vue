<template>
  <div>
    <PageHero :kicker="config.kicker" :title="channel === 'cases' ? '社区案例' : config.title" :desc="channel === 'cases' ? (site.demoNotice ? '以下案例为示例数据，用于了解平台内容，不代表实际交付成果。' : '浏览社区发布的案例与作品，了解项目与成长方向。') : config.desc">
      <div v-if="config.action" class="hero-actions">
        <el-button size="large" class="hero-btn" @click="openApply()">{{ config.action.label }}</el-button>
      </div>
    </PageHero>

    <div class="container channel-page">
      <div class="filter-bar">
        <div class="filter-row">
          <span class="filter-label">分类</span>
          <span
            v-for="tab in config.tabs"
            :key="tab.value"
            class="chip"
            :class="{ active: category === tab.value }"
            @click="changeCategory(tab.value)"
          >
            {{ tab.label }}
          </span>
          <span class="muted result-count">共 {{ total }} 条</span>
        </div>
      </div>

      <section v-if="channel === 'activities'" class="camp">
        <h2>OPC 成长训练营</h2>
        <p class="muted">三个阶段，从看懂 OPC 到接到第一单；园区可按期开班，线上线下结合。</p>
        <div class="grid grid-3">
          <div v-for="stage in campStages" :key="stage.no" class="card stage-card">
            <span class="stage-no">{{ stage.no }}</span>
            <h3>{{ stage.title }}</h3>
            <p>{{ stage.desc }}</p>
            <ul>
              <li v-for="point in stage.points" :key="point">{{ point }}</li>
            </ul>
          </div>
        </div>
      </section>

      <div class="channel-body" :class="{ 'channel-body--aside': !!config.aside }">
        <div v-loading="loading" class="list-area">
          <router-link v-for="item in list" :key="item.newsId" :to="`/news/${item.newsId}`" class="card news-row">
            <img v-if="item.cover" :src="item.cover" class="news-cover" alt="" />
            <div class="news-main">
              <div class="news-row-head">
                <span v-if="item.isTop === 'Y'" class="top-flag">置顶</span>
                <span class="tag">{{ labelOf(newsCategories, item.category) || '资讯' }}</span>
                <h3>{{ item.title }}</h3>
              </div>
              <p>{{ item.summary }}</p>
              <div class="muted news-foot">
                <span v-if="site.demoNotice && channel === 'cases'" class="case-sample">示例案例</span>
                <span>{{ formatDate(item.publishTime) }}</span>
                <span v-if="item.source">{{ item.source }}</span>
                <span>{{ item.viewCount || 0 }} 次浏览</span>
              </div>
            </div>
          </router-link>
          <el-empty v-if="!loading && !list.length" description="暂无内容" />
          <div v-if="total > pageSize" class="pager">
            <el-pagination
              v-model:current-page="pageNum"
              :page-size="pageSize"
              :total="total"
              layout="prev, pager, next"
              background
              @current-change="load"
            />
          </div>
        </div>

        <aside v-if="config.aside" class="channel-aside">
          <div class="card aside-card">
            <h3>{{ config.aside.title }}</h3>
            <p>{{ config.aside.desc }}</p>
            <ul v-if="config.aside.points">
              <li v-for="point in config.aside.points" :key="point">{{ point }}</li>
            </ul>
            <el-button type="primary" @click="config.aside.to ? router.push(config.aside.to) : openApply()">
              {{ config.aside.button }}
            </el-button>
          </div>
        </aside>
      </div>

      <section v-if="channel === 'cases' && works.length" class="works-block">
        <div class="works-head">
          <h2>OPC 作品展厅</h2>
          <router-link to="/works" class="more-link">更多作品 →</router-link>
        </div>
        <div class="works-grid">
          <WorkCard v-for="item in works" :key="item.workId" :work="item" />
        </div>
      </section>
    </div>

    <ServiceApplyDialog
      v-if="config.action"
      v-model="applyVisible"
      :coop-type="config.action.coopType"
      :title="config.action.label"
      :tip="config.action.tip"
      :placeholder="config.action.placeholder"
    />
  </div>
</template>

<script setup lang="ts">
import { computed, ref, watch } from 'vue';
import { useRouter } from 'vue-router';
import { listNews, listWorks, type NewsItem, type WorkItem } from '@/api/portal';
import PageHero from '@/components/PageHero.vue';
import ServiceApplyDialog from '@/components/ServiceApplyDialog.vue';
import WorkCard from '@/components/WorkCard.vue';
import { useLoginGate } from '@/composables/useLoginGate';
import { site } from '@/config/site';
import { labelOf, newsCategories } from '@/constants/dicts';
import { formatDate } from '@/utils/format';

type Channel = 'policy' | 'activities' | 'cases' | 'notices';

interface ChannelConfig {
  kicker: string;
  title: string;
  desc: string;
  tabs: { value: string; label: string }[];
  /** 页头按钮：打开申请弹窗 */
  action?: { label: string; coopType: string; tip: string; placeholder: string };
  aside?: { title: string; desc: string; points?: string[]; button: string; to?: string };
}

const props = defineProps<{ channel: Channel }>();
const router = useRouter();
const requireLogin = useLoginGate();

const channels: Record<Channel, ChannelConfig> = {
  policy: {
    kicker: '政策找人 · 申报有人帮',
    title: '政策服务',
    desc: 'OPC 与小微创业扶持政策解读、申报指南与平台通知。看不懂、不会报，交给社区的申报辅导。',
    tabs: [
      { value: '2', label: '政策解读' },
      { value: '6', label: '通知公告' }
    ],
    action: {
      label: '申请政策申报辅导',
      coopType: '19',
      tip: '说明你想申报的政策或想了解的扶持方向，运营人员会帮你判断是否符合条件，并指导材料准备。',
      placeholder: '例如：想申报创业补贴 / 算力券，主体是一人有限公司，成立 8 个月'
    },
    aside: {
      title: '常见扶持方向',
      desc: '各地政策口径不同，以主管部门正式文件为准；平台帮你逐条对照。',
      points: ['算力券、模型券补贴', '房租与工位减免', '一次性创业补贴', '创业担保贷款贴息', '人才引进与安居政策', '知识产权资助'],
      button: '申请申报辅导'
    }
  },
  activities: {
    kicker: '实训 · 对接 · 赛事',
    title: '活动培训',
    desc: 'AI 工具实训、产业对接会、创业沙龙与 AI 创作大赛常态化开展。活动详情页可直接报名。',
    tabs: [{ value: '4', label: '活动培训' }],
    aside: {
      title: '想联合办活动？',
      desc: '企业出题办赛、机构开课、园区办对接会，都可以和社区一起做。',
      button: '联系社区共建',
      to: '/cooperation?type=8'
    }
  },
  cases: {
    kicker: '真实交付 · 看得见的成效',
    title: '成果案例',
    desc: '入驻 OPC 的交付案例与成长故事，也是社区运营成效的最好证明。',
    tabs: [{ value: '5', label: '成果案例' }]
  },
  notices: {
    kicker: '平台通知 · 社区动态',
    title: '通知公告',
    desc: '平台通知、入驻公示与社区动态。',
    tabs: [
      { value: '6', label: '通知公告' },
      { value: '1', label: '社区动态' }
    ]
  }
};

const campStages = [
  {
    no: '01',
    title: '认知：看懂 OPC',
    desc: '什么是 AI 时代的超级个体，哪些方向适合起步。',
    points: ['OPC 形态与典型路径', '赛道选择与定位', '标杆案例拆解']
  },
  {
    no: '02',
    title: '工具：AI 一人成军',
    desc: '大模型、AIGC、智能体用到能稳定交付。',
    points: ['提示词与工作流', '图文与短视频生成', '智能体搭建与上架']
  },
  {
    no: '03',
    title: '经营：接到第一单',
    desc: '报价、交付、开票、复购，一套完整跑通。',
    points: ['需求理解与报价', '交付与验收规范', '财税合规与开票']
  }
];

const config = computed(() => channels[props.channel] || channels.policy);

const loading = ref(true);
const list = ref<NewsItem[]>([]);
const total = ref(0);
const pageNum = ref(1);
const pageSize = 10;
const category = ref('');
const works = ref<WorkItem[]>([]);
const applyVisible = ref(false);

const load = async () => {
  loading.value = true;
  try {
    const res = await listNews({ category: category.value, pageNum: pageNum.value, pageSize });
    list.value = res.data.rows || [];
    total.value = res.data.total || 0;
  } catch {
    // 错误信息已由请求工具提示
  } finally {
    loading.value = false;
  }
};

const changeCategory = (value: string) => {
  category.value = value;
  pageNum.value = 1;
  load();
};

const openApply = () => {
  if (requireLogin('请先登录后再提交申请')) {
    applyVisible.value = true;
  }
};

watch(
  () => props.channel,
  async channel => {
    category.value = config.value.tabs[0].value;
    pageNum.value = 1;
    load();
    if (channel === 'cases') {
      const res = await listWorks({ pageNum: 1, pageSize: 8 }).catch(() => null);
      works.value = res?.data.rows || [];
    }
  },
  { immediate: true }
);
</script>

<style scoped>
.hero-actions {
  margin-top: 24px;
}

.hero-btn { color: #fff; border: 1px solid var(--primary); background: var(--primary); font-weight: 500; }

.camp {
  padding-top: 32px;
}

.camp h2 {
  margin: 0 0 6px;
  font-size: 22px;
}

.camp > p {
  margin: 0 0 18px;
}

.stage-card {
  display: flex;
  flex-direction: column;
  gap: 8px;
  padding: 22px;
}

.stage-no {
  font-family: var(--portal-display);
  font-size: 24px;
  font-weight: 600;
  color: var(--c-primary);
  opacity: 0.4;
}

.stage-card h3 {
  margin: 0;
  font-size: 17px;
}

.stage-card p {
  margin: 0;
  font-size: 14px;
  color: var(--portal-text-2);
}

.stage-card ul {
  margin: 4px 0 0;
  padding-left: 18px;
  font-size: 13px;
  line-height: 1.9;
  color: var(--portal-text-2);
}

.channel-body--aside {
  display: grid;
  grid-template-columns: minmax(0, 1fr) 300px;
  gap: 20px;
  align-items: start;
}

.channel-aside {
  padding-top: 28px;
}

.aside-card {
  display: flex;
  flex-direction: column;
  gap: 12px;
  padding: 22px;
  background: var(--surface-subtle);
}

.aside-card h3 {
  margin: 0;
  font-size: 17px;
}

.aside-card p {
  margin: 0;
  font-size: 13px;
  line-height: 1.7;
  color: var(--portal-text-2);
}

.aside-card ul {
  margin: 0;
  padding-left: 18px;
  font-size: 14px;
  line-height: 2;
}

.news-row {
  display: flex;
  gap: 20px;
  padding: 20px 24px;
  margin-bottom: 14px;
}

.news-cover {
  width: 200px;
  height: 120px;
  border-radius: 10px;
  object-fit: cover;
  flex-shrink: 0;
}

.news-main {
  flex: 1;
  min-width: 0;
}

.news-row-head {
  display: flex;
  align-items: center;
  gap: 8px;
}

.news-row-head h3 {
  margin: 0;
  font-size: 18px;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.news-row:hover h3 {
  color: var(--el-color-primary);
}

.top-flag {
  padding: 1px 6px;
  border-radius: 4px;
  font-size: 12px;
  color: #fff;
  background: var(--danger);
  flex-shrink: 0;
}

.news-main p {
  margin: 10px 0;
  font-size: 14px;
  line-height: 1.7;
  color: var(--portal-text-2);
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

.news-foot {
  display: flex;
  gap: 16px;
  font-size: 13px;
}

.works-block {
  padding-bottom: 56px;
}

.works-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 16px;
}

.works-head h2 {
  margin: 0;
  font-size: 22px;
}

.works-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(260px, 1fr));
  gap: 20px;
}

@media (max-width: 960px) {
  .channel-body--aside {
    grid-template-columns: minmax(0, 1fr);
  }

  .channel-aside {
    padding-top: 0;
    padding-bottom: 32px;
  }
}

@media (max-width: 640px) {
  .news-row {
    flex-direction: column;
  }

  .news-cover {
    width: 100%;
    height: 160px;
  }
}
</style>
