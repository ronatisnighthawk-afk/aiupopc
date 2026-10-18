<template>
  <div class="legal-page">
    <PageHero :kicker="site.name" :title="doc.title" :desc="`版本 ${VERSION} · 生效日期 ${EFFECTIVE_DATE} · 运营者 ${OPERATOR}`" />

    <section class="section">
      <div class="container">
        <nav class="legal-tabs">
          <router-link to="/agreement" :class="{ on: kind === 'agreement' }">用户服务协议</router-link>
          <router-link to="/privacy" :class="{ on: kind === 'privacy' }">隐私政策</router-link>
        </nav>

        <article class="legal-doc">
          <template v-for="(row, i) in intro" :key="`intro-${i}`">
            <LegalRow :row="row" />
          </template>
          <section v-for="(sec, si) in sections" :key="`${kind}-${si}`" class="legal-section">
            <h2>{{ NUMS[si] }}、{{ sec.title }}</h2>
            <template v-for="(row, ri) in sec.rows" :key="ri">
              <LegalRow :row="row" />
            </template>
          </section>
        </article>
      </div>
    </section>
  </div>
</template>

<script setup lang="ts">
import { computed, defineComponent, h } from 'vue';
import { RouterLink } from 'vue-router';
import PageHero from '@/components/PageHero.vue';
import { agreement, contactItems, EFFECTIVE_DATE, type LegalBlock, OPERATOR, privacy, VERSION } from '@/config/legal';
import { site } from '@/config/site';

const props = defineProps<{ kind: 'agreement' | 'privacy' }>();

const NUMS = ['一', '二', '三', '四', '五', '六', '七', '八', '九', '十', '十一', '十二', '十三', '十四', '十五'];

interface Row {
  kind: 'p' | 'strong' | 'list' | 'lead' | 'contact';
  text?: string;
  lead?: string;
  items?: string[];
}

const toRow = (block: LegalBlock): Row => {
  if (Array.isArray(block)) return { kind: 'list', items: block };
  if (typeof block === 'string') return block.startsWith('!') ? { kind: 'strong', text: block.slice(1) } : { kind: 'p', text: block };
  if ('lead' in block) return { kind: 'lead', lead: block.lead, text: block.text };
  return { kind: 'contact' };
};

const doc = computed(() => (props.kind === 'privacy' ? privacy : agreement));
const intro = computed(() => doc.value.intro.map(toRow));
const sections = computed(() => doc.value.sections.map(sec => ({ title: sec.title, rows: sec.blocks.map(toRow) })));

/** 一段协议内容：段落、加粗提示、列表、带小标题的段落、联系方式 */
const LegalRow = defineComponent({
  props: { row: { type: Object as () => Row, required: true } },
  setup(p) {
    return () => {
      const row = p.row;
      if (row.kind === 'list') return h('ul', row.items!.map(item => h('li', item)));
      if (row.kind === 'strong') return h('p', { class: 'strong' }, row.text);
      if (row.kind === 'lead') return h('p', [h('b', row.lead), row.text]);
      if (row.kind === 'contact') {
        return h('div', { class: 'legal-contact' }, [
          ...contactItems.map(item => h('p', item)),
          h('p', [
            '在线留言：',
            h(RouterLink, { to: '/cooperation?type=7' }, () => '在「需求与帮助」中提交'),
            '（请在内容中注明“个人信息”或“投诉举报”）'
          ])
        ]);
      }
      return h('p', row.text);
    };
  }
});
</script>

<style scoped>
.legal-tabs {
  display: flex;
  justify-content: center;
  gap: 10px;
  margin-bottom: 22px;
}

.legal-tabs a {
  padding: 8px 20px;
  border-radius: 999px;
  font-size: 15px;
  color: var(--portal-text-2);
  background: #fff;
  border: 1px solid var(--portal-border);
}

.legal-tabs a.on {
  color: #fff;
  background: var(--c-primary);
  border-color: var(--c-primary);
}

.legal-doc {
  max-width: 880px;
  margin: 0 auto;
  padding: 36px 44px;
  border-radius: var(--portal-radius);
  background: var(--portal-card);
  box-shadow: var(--portal-shadow);
  color: var(--portal-text-2);
  font-size: 15px;
  line-height: 1.9;
  overflow-wrap: anywhere;
}

.legal-doc :deep(p) {
  margin: 0 0 12px;
}

.legal-doc :deep(p.strong),
.legal-doc :deep(b) {
  color: var(--portal-text);
  font-weight: 600;
}

.legal-doc :deep(ul) {
  margin: 0 0 12px;
  padding-left: 1.4em;
}

.legal-doc :deep(.legal-contact) {
  margin: 0 0 12px;
  padding: 12px 16px;
  border-radius: 10px;
  background: var(--c-soft);
}

.legal-doc :deep(.legal-contact p) {
  margin: 0;
}

.legal-doc :deep(.legal-contact a) {
  color: var(--el-color-primary);
}

.legal-section h2 {
  margin: 28px 0 12px;
  font-size: 18px;
  color: var(--portal-text);
}

@media (max-width: 640px) {
  .legal-doc {
    padding: 22px 16px;
    font-size: 14px;
  }
}
</style>
