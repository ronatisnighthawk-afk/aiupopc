<template>
  <div>
    <section class="member-hero">
      <div class="container member-hero-inner">
        <template v-if="member">
          <span class="member-avatar">{{ initialOf(member.displayName) }}</span>
          <div class="member-info">
            <h1>
              {{ member.displayName }}
              <span v-if="member.verified" class="badge">✓ 已入驻 OPC{{ member.school ? ` · ${member.school}` : '' }}</span>
            </h1>
            <p v-if="member.bio" class="member-bio">{{ member.bio }}</p>
            <div class="member-tags">
              <span v-if="member.track" class="hero-chip">{{ labelOf(trackOptions, member.track) }}</span>
              <span v-for="skill in splitTags(member.skills || '')" :key="skill" class="hero-chip hero-chip--ghost">{{ skill }}</span>
            </div>
            <a v-if="member.homepageUrl" :href="member.homepageUrl" target="_blank" rel="noopener noreferrer nofollow" class="member-link">
              {{ member.homepageUrl }} ↗
            </a>
          </div>
          <div class="member-stat">
            <b>{{ member.workCount }}</b>
            <span>件公开作品</span>
          </div>
        </template>
        <div v-else-if="!loading" class="member-missing">
          <h1>这个主页不存在或已隐藏</h1>
          <router-link to="/works" class="member-link">去作品展厅看看 →</router-link>
        </div>
      </div>
    </section>

    <div v-if="member" class="container member-works">
      <h2>作品</h2>
      <div v-loading="worksLoading" class="list-area">
        <div v-if="works.length" class="works-grid">
          <WorkCard v-for="item in works" :key="item.workId" :work="item" />
        </div>
        <el-empty v-else-if="!worksLoading" description="还没有公开的作品" />
        <div v-if="worksTotal > pageSize" class="pager">
          <el-pagination
            v-model:current-page="pageNum"
            :page-size="pageSize"
            :total="worksTotal"
            layout="prev, pager, next"
            background
            @current-change="loadWorks"
          />
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, watch } from 'vue';
import { useRoute } from 'vue-router';
import { getMember, listWorks, type MemberProfile, type WorkItem } from '@/api/portal';
import WorkCard from '@/components/WorkCard.vue';
import { labelOf, splitTags, trackOptions } from '@/constants/dicts';
import { site } from '@/config/site';
import { initialOf } from '@/utils/format';

const route = useRoute();
const loading = ref(true);
const member = ref<MemberProfile | null>(null);
const works = ref<WorkItem[]>([]);
const worksTotal = ref(0);
const worksLoading = ref(false);
const pageNum = ref(1);
const pageSize = 12;

const loadWorks = async () => {
  if (!member.value) {
    return;
  }
  worksLoading.value = true;
  try {
    const res = await listWorks({ userId: member.value.userId, pageNum: pageNum.value, pageSize });
    works.value = res.data.rows || [];
    worksTotal.value = res.data.total || 0;
  } catch {
    // 错误信息已由请求工具提示
  } finally {
    worksLoading.value = false;
  }
};

const load = async (id: string) => {
  loading.value = true;
  member.value = null;
  works.value = [];
  pageNum.value = 1;
  try {
    const res = await getMember(id);
    member.value = res.data;
    document.title = `${res.data.displayName} 的主页 - ${site.name}`;
    await loadWorks();
  } catch {
    // 主页不存在或已隐藏
  } finally {
    loading.value = false;
  }
};

watch(
  () => route.params.id as string,
  id => id && load(id),
  { immediate: true }
);
</script>

<style scoped>
.member-hero { color: var(--portal-text); padding: 40px 0; background: #fff; border-bottom: 1px solid var(--portal-border); }
.member-hero-inner { display: flex; align-items: flex-start; gap: 24px; min-height: 96px; }
.member-avatar { width: 80px; height: 80px; display: grid; place-items: center; flex-shrink: 0; border-radius: 50%; font-size: 30px; font-weight: 600; color: var(--primary); background: var(--primary-soft); }
.member-info { flex: 1; min-width: 0; }
.member-info h1 { display: flex; flex-wrap: wrap; align-items: center; gap: 12px; margin: 0 0 12px; font-size: 28px; line-height: 1.4; }
.badge { padding: 3px 8px; border-radius: 4px; font-size: 12px; font-weight: 500; color: var(--brand-teal); background: var(--teal-soft); }
.member-bio { margin: 0 0 16px; line-height: 1.8; color: var(--portal-text-2); }
.member-tags { display: flex; flex-wrap: wrap; gap: 8px; margin-bottom: 16px; }
.hero-chip { padding: 3px 8px; border-radius: 4px; font-size: 12px; color: var(--primary); background: var(--primary-soft); }
.hero-chip--ghost { color: var(--portal-text-2); background: var(--surface-subtle); border: 1px solid var(--portal-border); }
.member-link { font-size: 14px; color: var(--primary); text-decoration: underline; text-underline-offset: 3px; word-break: break-all; }
.member-stat { display: flex; flex-direction: column; align-items: center; flex-shrink: 0; padding: 12px 32px; border-left: 1px solid var(--portal-border); }
.member-stat b { font-size: 28px; font-variant-numeric: tabular-nums; }
.member-stat span { font-size: 12px; color: var(--portal-text-3); }
.member-missing h1 { margin: 0 0 12px; font-size: 24px; }
.member-works { padding-top: 32px; padding-bottom: 56px; }
.member-works h2 { margin: 0 0 24px; font-size: 20px; }
.works-grid { display: grid; grid-template-columns: repeat(auto-fill, minmax(min(260px, 100%), 1fr)); gap: 20px; }
@media (max-width: 700px) {
  .member-hero { padding: 28px 0; }
  .member-hero-inner { flex-direction: column; gap: 20px; }
  .member-avatar { width: 64px; height: 64px; font-size: 26px; }
  .member-info h1 { font-size: 24px; }
  .member-stat { padding: 0; border: 0; align-items: baseline; flex-direction: row; gap: 12px; }
}
</style>
