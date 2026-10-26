<template>
  <div>
    <PageHero kicker="能力主页与作品" title="把你的能力和交付摆出来" desc="主页和作品会展示在社区里，企业发需求时会按方向和作品找承接方。作品先审后发，一般 1 个工作日内审核完。" />

    <div class="container portfolio-page">
      <div v-loading="profileLoading" class="card section-card">
        <div class="section-head">
          <h2>主页资料</h2>
          <router-link v-if="profile?.userId && saved" :to="`/u/${profile.userId}`" class="more-link">查看我的公开主页 →</router-link>
        </div>
        <el-form ref="profileFormRef" :model="profileForm" :rules="profileRules" label-position="top">
          <div class="form-grid">
            <el-form-item label="昵称" prop="displayName">
              <el-input v-model="profileForm.displayName" maxlength="30" placeholder="展示在主页和作品上的名字" />
            </el-form-item>
            <el-form-item label="主攻方向" prop="track">
              <el-select v-model="profileForm.track" placeholder="选一条" clearable>
                <el-option v-for="item in trackOptions" :key="item.value" :label="item.label" :value="item.value" />
              </el-select>
            </el-form-item>
          </div>
          <el-form-item label="一句话介绍" prop="bio">
            <el-input v-model="profileForm.bio" maxlength="120" show-word-limit placeholder="例如：用 AI 做电商短视频，服务过 20+ 品牌店铺" />
          </el-form-item>
          <div class="form-grid">
            <el-form-item label="技能标签" prop="skills">
              <el-input v-model="profileForm.skills" maxlength="120" placeholder="逗号分隔，例如：剪辑,AIGC,小程序" />
            </el-form-item>
            <el-form-item label="个人链接" prop="homepageUrl">
              <el-input v-model="profileForm.homepageUrl" maxlength="255" placeholder="个人网站、作品集或 GitHub，https:// 开头" />
            </el-form-item>
          </div>
          <el-form-item label="入驻主体">
            <div class="school-row">
              <el-switch
                v-model="profileForm.showSchool"
                active-value="Y"
                inactive-value="N"
                :disabled="!profile?.verified"
              />
              <span v-if="profile?.verified" class="muted">
                在主页上公开「{{ profile.school }}」{{ profileForm.showSchool === 'Y' ? '' : '（当前不公开，只显示已入驻）' }}
              </span>
              <span v-else class="muted">
                <router-link to="/settle" class="inline-link">入驻社区</router-link>后，可以选择是否在主页公开入驻主体名称
              </span>
            </div>
          </el-form-item>
          <el-button type="primary" :loading="profileSaving" @click="handleSaveProfile">保存主页</el-button>
        </el-form>
      </div>

      <div class="card section-card">
        <div class="section-head">
          <h2>我的作品 <small class="muted">{{ worksTotal }} 件</small></h2>
          <el-button type="primary" @click="openCreate">提交作品</el-button>
        </div>

        <div v-loading="worksLoading">
          <div v-if="works.length" class="my-works">
            <div v-for="item in works" :key="item.workId" class="my-work">
              <WorkCover :title="item.title" :work-type="item.workType" :track="item.track" :cover="item.coverUrl" :ai="item.source === 'aigc'" class="my-work-cover" />
              <div class="my-work-body">
                <div class="my-work-head">
                  <b>{{ item.title }}</b>
                  <el-tag :type="statusOf(item.auditStatus).type" effect="light" size="small">{{ statusOf(item.auditStatus).label }}</el-tag>
                </div>
                <p v-if="item.auditStatus === '2' || item.auditStatus === '3'" class="reject">原因：{{ item.auditRemark || '未注明' }}</p>
                <p class="muted small">{{ labelOf(workTypes, item.workType) }} · {{ formatDate(item.createTime) }} 提交</p>
                <div class="my-work-actions">
                  <router-link v-if="item.auditStatus === '1'" :to="`/works/${item.workId}`" class="inline-link">查看</router-link>
                  <!-- AIGC 同步来的作品在 AIGC 里管理：那边撤回发布，这里跟着下架 -->
                  <span v-if="item.source === 'aigc'" class="muted small">来自 AIGC 创作平台，在 AIGC「我的作品」里管理</span>
                  <template v-else>
                    <el-button v-if="item.auditStatus !== '3'" link type="primary" @click="openEdit(item)">编辑</el-button>
                    <el-button link type="danger" @click="handleDelete(item)">删除</el-button>
                  </template>
                </div>
              </div>
            </div>
          </div>
          <el-empty v-else-if="!worksLoading" description="还没有作品，先提交一件吧：做过的视频、设计、小程序、智能体都可以" />
          <div v-if="worksTotal > pageSize" class="pager">
            <el-pagination
              v-model:current-page="pageNum"
              :page-size="pageSize"
              :total="worksTotal"
              layout="prev, pager, next"
              @current-change="loadWorks"
            />
          </div>
        </div>
      </div>
    </div>

    <el-dialog v-model="workDialog" :title="workForm.workId ? '编辑作品' : '提交作品'" width="620px" append-to-body destroy-on-close>
      <el-alert v-if="workForm.workId" type="warning" :closable="false" show-icon class="dialog-tip">
        修改后需要重新审核，审核通过前这件作品不会公开展示。
      </el-alert>
      <el-form ref="workFormRef" :model="workForm" :rules="workRules" label-position="top">
        <el-form-item label="作品名称" prop="title">
          <el-input v-model="workForm.title" maxlength="60" placeholder="例如：用 AI 做的社团招新短视频" />
        </el-form-item>
        <div class="form-grid">
          <el-form-item label="类型" prop="workType">
            <el-select v-model="workForm.workType" placeholder="请选择">
              <el-option v-for="item in workTypes" :key="item.value" :label="item.label" :value="item.value" />
            </el-select>
          </el-form-item>
          <el-form-item label="赛道" prop="track">
            <el-select v-model="workForm.track" placeholder="选一条最接近的" clearable>
              <el-option v-for="item in trackOptions" :key="item.value" :label="item.label" :value="item.value" />
            </el-select>
          </el-form-item>
        </div>
        <el-form-item label="作品链接" prop="linkUrl">
          <el-input v-model="workForm.linkUrl" maxlength="500" placeholder="B站、抖音、GitHub、在线演示或网盘链接，https:// 开头" />
        </el-form-item>
        <el-form-item label="作品说明" prop="description">
          <el-input
            v-model="workForm.description"
            type="textarea"
            :rows="5"
            maxlength="2000"
            show-word-limit
            placeholder="它解决了什么问题？你负责了哪部分？用了哪些 AI 工具？"
          />
        </el-form-item>
        <el-form-item label="标签（选填）" prop="tags">
          <el-input v-model="workForm.tags" maxlength="120" placeholder="逗号分隔，例如：剪辑,AIGC" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="workDialog = false">取消</el-button>
        <el-button type="primary" :loading="workSaving" @click="handleSaveWork">提交审核</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ElMessage, ElMessageBox, type FormInstance, type FormRules } from 'element-plus';
import { onMounted, reactive, ref } from 'vue';
import {
  deleteWork,
  getMyProfile,
  listMyWorks,
  type MemberProfile,
  type MemberProfileForm,
  saveMyProfile,
  submitWork,
  updateWork,
  type WorkForm,
  type WorkItem
} from '@/api/portal';
import PageHero from '@/components/PageHero.vue';
import WorkCover from '@/components/WorkCover.vue';
import { labelOf, trackOptions, workStatuses, workTypes } from '@/constants/dicts';
import { formatDate } from '@/utils/format';

const URL_RULE = { pattern: /^https?:\/\/\S+$/i, message: '链接要以 http:// 或 https:// 开头', trigger: 'blur' };

// ---------- 主页资料
const profileLoading = ref(true);
const profileSaving = ref(false);
const profile = ref<MemberProfile | null>(null);
/** 已经保存过主页，公开主页才打得开 */
const saved = ref(false);
const profileFormRef = ref<FormInstance>();
const profileForm = reactive<MemberProfileForm>({
  displayName: '',
  bio: '',
  skills: '',
  track: '',
  homepageUrl: '',
  showSchool: 'N'
});
const profileRules: FormRules = {
  displayName: [{ required: true, message: '请填写昵称', trigger: 'blur' }],
  homepageUrl: [URL_RULE]
};

const loadProfile = async () => {
  profileLoading.value = true;
  try {
    const res = await getMyProfile();
    profile.value = res.data;
    saved.value = res.data.displayName !== '社区成员' || res.data.workCount > 0;
    Object.assign(profileForm, {
      displayName: res.data.displayName === '社区成员' ? '' : res.data.displayName,
      bio: res.data.bio || '',
      skills: res.data.skills || '',
      track: res.data.track || '',
      homepageUrl: res.data.homepageUrl || '',
      showSchool: res.data.showSchool || 'N'
    });
  } finally {
    profileLoading.value = false;
  }
};

const handleSaveProfile = async () => {
  const valid = await profileFormRef.value?.validate().catch(() => false);
  if (!valid) {
    return;
  }
  profileSaving.value = true;
  try {
    const res = await saveMyProfile({ ...profileForm });
    ElMessage.success(res.msg || '主页已保存');
    saved.value = true;
  } finally {
    profileSaving.value = false;
  }
};

// ---------- 作品
const worksLoading = ref(true);
const works = ref<WorkItem[]>([]);
const worksTotal = ref(0);
const pageNum = ref(1);
const pageSize = 10;

const statusOf = (status?: string) => workStatuses[status || '0'] ?? workStatuses['0'];

const loadWorks = async () => {
  worksLoading.value = true;
  try {
    const res = await listMyWorks({ pageNum: pageNum.value, pageSize });
    works.value = res.data.rows || [];
    worksTotal.value = res.data.total || 0;
  } finally {
    worksLoading.value = false;
  }
};

const workDialog = ref(false);
const workSaving = ref(false);
const workFormRef = ref<FormInstance>();
const emptyWork = (): WorkForm => ({ workId: undefined, title: '', workType: '1', track: '', linkUrl: '', description: '', tags: '' });
const workForm = reactive<WorkForm>(emptyWork());
const workRules: FormRules = {
  title: [{ required: true, message: '请填写作品名称', trigger: 'blur' }],
  workType: [{ required: true, message: '请选择类型', trigger: 'change' }],
  linkUrl: [{ required: true, message: '请填写作品链接', trigger: 'blur' }, URL_RULE],
  description: [
    { required: true, message: '请填写作品说明', trigger: 'blur' },
    { min: 10, message: '至少写 10 个字', trigger: 'blur' }
  ]
};

const openCreate = () => {
  Object.assign(workForm, emptyWork());
  workDialog.value = true;
};

const openEdit = (item: WorkItem) => {
  Object.assign(workForm, {
    workId: item.workId,
    title: item.title,
    workType: item.workType,
    track: item.track || '',
    linkUrl: item.linkUrl,
    description: item.description || '',
    tags: item.tags || ''
  });
  workDialog.value = true;
};

const handleSaveWork = async () => {
  const valid = await workFormRef.value?.validate().catch(() => false);
  if (!valid) {
    return;
  }
  workSaving.value = true;
  try {
    const res = workForm.workId ? await updateWork({ ...workForm }) : await submitWork({ ...workForm });
    ElMessage.success(res.msg || '已提交审核');
    workDialog.value = false;
    await loadWorks();
  } finally {
    workSaving.value = false;
  }
};

const handleDelete = async (item: WorkItem) => {
  try {
    await ElMessageBox.confirm(`确定删除「${item.title}」吗？删除后不能恢复。`, '删除作品', { type: 'warning' });
  } catch {
    return;
  }
  await deleteWork(item.workId);
  ElMessage.success('已删除');
  await loadWorks();
};

onMounted(() => {
  loadProfile();
  loadWorks();
});
</script>

<style scoped>
.portfolio-page {
  display: grid;
  gap: 20px;
  margin-top: -24px;
  padding-bottom: 56px;
  position: relative;
  z-index: 2;
}

.section-card {
  padding: 24px 28px;
}

.section-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  margin-bottom: 16px;
}

.section-head h2 {
  margin: 0;
  font-size: 20px;
}

.section-head small {
  font-size: 13px;
  font-weight: 400;
}

.form-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 0 20px;
}

.form-grid :deep(.el-select) {
  width: 100%;
}

.school-row {
  display: flex;
  align-items: center;
  gap: 12px;
  font-size: 13px;
}

.inline-link {
  color: var(--c-primary);
}

.my-works {
  display: grid;
  gap: 14px;
}

.my-work {
  display: flex;
  gap: 16px;
  padding: 12px;
  border: 1px solid var(--portal-border);
  border-radius: 8px;
}

.my-work-cover {
  width: 180px;
  flex-shrink: 0;
  border-radius: 10px;
}

.my-work-cover :deep(.work-cover-title) {
  font-size: 14px;
}

.my-work-body {
  flex: 1;
  min-width: 0;
}

.my-work-head {
  display: flex;
  align-items: center;
  gap: 10px;
}

.my-work-head b {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  font-size: 16px;
}

.reject {
  margin: 8px 0 0;
  font-size: 13px;
  color: var(--danger);
}

.small {
  margin: 8px 0;
  font-size: 13px;
}

.my-work-actions {
  display: flex;
  align-items: center;
  gap: 14px;
  font-size: 14px;
}

.dialog-tip {
  margin-bottom: 16px;
}

@media (max-width: 640px) {
  .form-grid {
    grid-template-columns: minmax(0, 1fr);
  }

  .section-card {
    padding: 20px 18px;
  }

  .my-work {
    flex-direction: column;
  }

  .my-work-cover {
    width: 100%;
  }
}

.profile-layout { min-width: 0; } .section-card { min-width: 0; } .section-card .el-form { max-width: 760px; } .my-work-head, .my-work-actions { flex-wrap: wrap; }
</style>
