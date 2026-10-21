<template>
  <div class="about-page">
    <PageHero :kicker="site.slogan" title="关于社区" :desc="site.description" />

    <section class="section">
      <div class="container about-intro">
        <div class="about-card">
          <img :src="logo" :alt="site.name" />
          <b>{{ site.name }}</b>
          <span>大学生 AI 创业社区</span>
        </div>
        <div class="about-text">
          <SectionTitle seal="社" title="我们在做一件什么事" />
          <p>
            AI 把很多原本需要一个团队才能干的活，变成了一个人就能干。写文案、做设计、剪视频、写小程序，
            现在都有趁手的工具。真正难的不是工具，而是没人带、没地方练、没有真实的活可接。
          </p>
          <p>
            AIupOPC 校园社区就是为这件事建的：把学习路径、AI 工具额度、真实任务和比赛放在一起，
            让在校学生能一步步走完「学 → 练 → 赛 → 接 → 创」，最后成为能独立接活、甚至注册一人公司的超级个体。
          </p>
          <p class="muted">OPC 是 One Person Company 的缩写，也就是一人公司。</p>
        </div>
      </div>
    </section>

    <section class="section section--white">
      <div class="container">
        <SectionTitle seal="得" title="加入社区能得到什么" desc="不画饼，先把这四件事做扎实" center />
        <div class="grid grid-4">
          <div v-for="item in gains" :key="item.title" class="card card--lift gain-card">
            <span class="gain-icon"><XaIcon :name="item.icon" /></span>
            <h3>{{ item.title }}</h3>
            <p>{{ item.desc }}</p>
          </div>
        </div>
      </div>
    </section>

    <section class="section">
      <div class="container">
        <SectionTitle seal="道" title="四条赛道" desc="课程、任务和比赛都按赛道归类，也方便找到同路的人" center />
        <div class="grid grid-4">
          <div v-for="track in site.tracks" :key="track.key" class="card track-card">
            <span class="track-icon"><XaIcon :name="track.icon" /></span>
            <h3>{{ track.name }}</h3>
            <p>{{ track.desc }}</p>
          </div>
        </div>
      </div>
    </section>

    <section class="section section--white">
      <div class="container">
        <SectionTitle seal="问" title="常见问题" center />
        <el-collapse class="faq">
          <el-collapse-item v-for="item in faqs" :key="item.q" :title="item.q">
            <p>{{ item.a }}</p>
          </el-collapse-item>
        </el-collapse>
      </div>
    </section>

    <section class="section section--white">
      <div class="container partner-band card">
        <p class="partner-kicker">生态合作</p>
        <h2>天猫校园 OPC 创业实践基地</h2>
        <div class="partner-band-logos"><img src="/partners/v2/partner-alibaba.png" alt="Alibaba" /><img src="/partners/v2/partner-qingcheng.png" alt="阿里巴巴青橙计划" /><img src="/partners/v2/partner-tmall-campus.png" alt="天猫校园" /><img src="/partners/v2/partner-qwen-office.png" alt="千问办公" /></div>
        <p>
          AIupOPC 校园社区参与阿里巴巴·青橙计划「天猫校园 OPC 创业实践基地」建设，合作协议于 2026 年 10 月签署，合作期三年。
          基地由校方、天猫校园与社区共建：校方提供场地与组织，天猫校园提供 AI 导师、每学年集中培训、1000+ 高校真实业务场景、AI 工具与算力链接，以及实践认定与证明；
          校园社区作为基地的数字化创业环境，承担学生认证、AI 额度、任务与作品、AIGC 创作等线上环节。通过基地项目，社区还接入阿里云的 AI 资源（含千问办公）。
        </p>
      </div>
    </section>

    <section class="section">
      <div class="container contact-band card">
        <div>
          <h2>企业、老师想合作？</h2>
          <p>发布任务、出赛题、开课程、提供实习岗位都可以，社区来对接同学。</p>
        </div>
        <div class="contact-actions">
          <el-button type="primary" size="large" @click="router.push('/cooperation')">提交合作意向</el-button>
          <el-button size="large" @click="router.push('/jobs')">看看现有任务</el-button>
        </div>
      </div>
      <div v-if="hasContact" class="container contact-lines">
        <p v-if="site.contact.email"><XaIcon name="mail" />{{ site.contact.email }}</p>
        <p v-if="site.contact.phone"><XaIcon name="phone" />{{ site.contact.phone }}</p>
        <p v-if="site.contact.address"><XaIcon name="location" />{{ site.contact.address }}</p>
      </div>
    </section>
  </div>
</template>

<script setup lang="ts">
import { computed } from 'vue';
import { useRouter } from 'vue-router';
import PageHero from '@/components/PageHero.vue';
import SectionTitle from '@/components/SectionTitle.vue';
import XaIcon from '@/components/XaIcon.vue';
import { site } from '@/config/site';

const logo = '/brand-symbol.svg';

const router = useRouter();

const gains = [
  { icon: 'bulb', title: '学习地图', desc: '从认知到变现分三段，每段都有具体要做的事，不用自己摸索顺序。' },
  { icon: 'model', title: 'AI 额度', desc: '学生认证后领取模型调用与视频生成额度，练手不花自己的钱。' },
  { icon: 'job', title: '真实任务', desc: '企业和老师发布的任务，接单既攒作品也有收入，按约验收结算。' },
  { icon: 'flag', title: '作品与比赛', desc: '作品集沉淀你的实力，挑战赛让作品被更多人看到，找工作也用得上。' }
];

const faqs = [
  { q: '只有部分学校的学生能参加吗？', a: '不是。全国高校的在校学生都可以加入，学习、接任务和参赛都在线上进行。' },
  { q: '需要交钱吗？', a: '在校学生加入和使用社区的基础功能都免费。AI 额度按认证情况发放，用完可以在个人中心申请追加。' },
  { q: '我什么都不会，能来吗？', a: '可以。学习地图第一阶段就是从零讲起，先弄清楚 OPC 是什么、自己适合哪条赛道，再动手用工具。' },
  { q: '一定要注册公司吗？', a: '不需要。大部分同学从个人成员开始，先练手、先接任务；等确实有稳定的活，再考虑注册一人公司。' },
  { q: '接任务的钱怎么结？', a: '现阶段由发布方和承接的同学直接结算，社区负责对接和跟进，不经手资金。' }
];

const hasContact = computed(() => !!(site.contact.email || site.contact.phone || site.contact.address));
</script>

<style scoped>
.about-intro {
  display: grid;
  grid-template-columns: 300px 1fr;
  gap: 40px;
  align-items: start;
}

.about-card {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 10px;
  padding: 32px 24px;
  text-align: center;
  background: var(--portal-card);
  border: 1px solid var(--portal-border);
  border-radius: var(--portal-radius);
  box-shadow: none;
}

.about-card img {
  width: 76px;
  height: 76px;
}

.about-card b {
  font-size: 17px;
}

.about-card span {
  font-size: 13px;
  color: var(--portal-text-3);
}

.about-text p {
  margin: 0 0 14px;
  line-height: 1.9;
  color: var(--portal-text-2);
}

.gain-card,
.track-card {
  padding: 24px 20px;
  text-align: center;
}

.gain-icon,
.track-icon {
  width: 48px;
  height: 48px;
  margin: 0 auto 12px;
  display: grid;
  place-items: center;
  border-radius: 8px;
  font-size: 24px;
  color: var(--c-primary);
  background: var(--c-soft);
}

.gain-card h3,
.track-card h3 {
  margin: 0 0 6px;
  font-size: 16px;
}

.gain-card p,
.track-card p {
  margin: 0;
  font-size: 13px;
  line-height: 1.8;
  color: var(--portal-text-3);
}

.faq {
  margin-top: 8px;
  border-top: none;
}

.faq :deep(.el-collapse-item__header) {
  font-size: 15px;
  font-weight: 600;
}

.faq p {
  margin: 0;
  line-height: 1.9;
  color: var(--portal-text-2);
}

.contact-band {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 28px;
  padding: 30px 34px;
  background: var(--surface-subtle);
}

.contact-band h2 {
  margin: 0 0 8px;
  font-size: 22px;
}

.contact-band p {
  margin: 0;
  color: var(--portal-text-2);
}

.contact-actions {
  display: flex;
  gap: 10px;
  flex-shrink: 0;
}

.contact-lines {
  display: flex;
  flex-wrap: wrap;
  gap: 10px 28px;
  margin-top: 18px;
  font-size: 14px;
  color: var(--portal-text-2);
}

.contact-lines p {
  display: flex;
  align-items: center;
  gap: 8px;
  margin: 0;
}

@media (max-width: 900px) {
  .about-intro {
    grid-template-columns: minmax(0, 1fr);
    gap: 24px;
  }

  .contact-band {
    flex-direction: column;
    align-items: flex-start;
    padding: 24px 22px;
  }

  .contact-actions {
    width: 100%;
  }
}
.partner-band { padding: 32px 36px; }
.partner-band .partner-kicker { margin: 0 0 6px; font-size: 12px; letter-spacing: 1px; color: var(--primary); }
.partner-band h2 { margin: 0 0 12px; font-size: 24px; }
.partner-band-logos { display: flex; align-items: center; flex-wrap: wrap; gap: 26px; margin: 0 0 18px; }
.partner-band-logos img { display: block; height: 28px; width: auto; }
.partner-band > p { margin: 0; max-width: 880px; font-size: 14px; line-height: 1.95; color: var(--text-secondary); }
@media (max-width: 640px) { .partner-band { padding: 22px 18px; } }
</style>
