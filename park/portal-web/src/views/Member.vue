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
.member-hero {
  color: #fff;
  padding: 48px 0 44px;
  background:
    radial-gradient(640px 300px at 88% -10%, rgba(120, 214, 255, 0.3), transparent 62%),
    linear-gradient(118deg, var(--c-primary-dark) 0%, var(--c-primary-deep) 45%, var(--c-mint) 130%);
}

.member-hero-inner {
  display: flex;
  align-items: flex-start;
  gap: 24px;
  min-height: 96px;
}

.member-avatar {
  width: 88px;
  height: 88px;
  display: grid;
  place-items: center;
  flex-shrink: 0;
  border-radius: 50%;
  font-size: 34px;
  font-weight: 700;
  color: var(--c-primary-deep);
  background: #fff;
}

.member-info {
  flex: 1;
  min-width: 0;
}

.member-info h1 {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 10px;
  margin: 4px 0 10px;
  font-size: 28px;
}

.badge {
  padding: 3px 10px;
  border-radius: 999px;
  font-size: 13px;
  font-weight: 500;
  background: rgba(255, 255, 255, 0.2);
}

.member-bio {
  margin: 0 0 12px;
  line-height: 1.7;
  color: rgba(255, 255, 255, 0.86);
}

.member-tags {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-bottom: 12px;
}

.hero-chip {
  padding: 2px 12px;
  border-radius: 999px;
  font-size: 13px;
  color: var(--c-primary-deep);
  background: #fff;
}

.hero-chip--ghost {
  color: #fff;
  background: rgba(255, 255, 255, 0.14);
  border: 1px solid rgba(255, 255, 255, 0.35);
}

.member-link {
  font-size: 14px;
  color: #fff;
  opacity: 0.9;
  word-break: break-all;
}

.member-stat {
  display: flex;
  flex-direction: column;
  align-items: center;
  flex-shrink: 0;
  padding: 12px 18px;
  border-radius: 14px;
  background: rgba(255, 255, 255, 0.14);
}

.member-stat b {
  font-size: 28px;
}

.member-stat span {
  font-size: 12px;
  opacity: 0.85;
}

.member-missing h1 {
  margin: 0 0 12px;
  font-size: 24px;
}

.member-works {
  padding-top: 28px;
  padding-bottom: 56px;
}

.member-works h2 {
  margin: 0 0 18px;
  font-size: 20px;
}

.works-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(260px, 1fr));
  gap: 20px;
}

@media (max-width: 700px) {
  .member-hero-inner {
    flex-direction: column;
    gap: 16px;
  }

  .member-avatar {
    width: 72px;
    height: 72px;
    font-size: 28px;
  }

  .member-info h1 {
    font-size: 24px;
  }
}
</style>
