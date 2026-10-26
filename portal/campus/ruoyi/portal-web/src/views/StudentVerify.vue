<template>
  <div class="verify-page">
    <PageHero
      kicker="学生认证"
      title="认证学生身份，领取 AI 额度"
      desc="填一个学信网在线验证码就行，不用上传证件照。审核通过后，模型调用和视频生成的额度直接发到你的账号上。"
    />

    <div class="container verify-layout">
      <div class="verify-main">
        <div v-if="!isLoggedIn()" class="card state-card">
          <h2>先登录，再认证</h2>
          <p>认证结果和 AI 额度都跟账号绑定。还没有账号的话，注册只要一分钟。</p>
          <div class="state-actions">
            <el-button type="primary" size="large" @click="goLogin">登录</el-button>
            <el-button size="large" @click="router.push('/register')">免费注册</el-button>
          </div>
        </div>

        <div v-else-if="loading" v-loading="true" class="card state-card state-card--loading"></div>

        <template v-else>
          <div v-if="mine && mine.status !== '3'" class="card state-card" :class="`state-card--${mine.status}`">
            <div class="state-head">
              <el-tag :type="statusOf(mine.status).type" effect="light" size="large">{{ statusOf(mine.status).label }}</el-tag>
              <span class="muted">提交于 {{ formatDate(mine.createTime) }}</span>
            </div>

            <template v-if="mine.status === '0'">
              <h2>正在审核，一般 1—2 个工作日</h2>
              <p>运营人员会用你填的验证码到学信网核验。结果出来后这里会更新，也可以在个人中心查看。</p>
            </template>
            <template v-else-if="mine.status === '1'">
              <h2>认证通过，欢迎你，{{ mine.realName }}</h2>
              <p>{{ quotaText }}</p>
            </template>
            <template v-else-if="mine.status === '2'">
              <h2>这次没有通过</h2>
              <p class="reject-reason">原因：{{ mine.auditRemark || '未注明' }}</p>
              <p>按原因修改后，在下面重新提交就行。</p>
            </template>

            <dl class="state-info">
              <div>
                <dt>学校</dt>
                <dd>{{ mine.school }}</dd>
              </div>
              <div>
                <dt>学历 / 入学</dt>
                <dd>{{ labelOf(studentDegrees, mine.degree) }} · {{ mine.entryYear }} 级</dd>
              </div>
              <div v-if="mine.track">
                <dt>赛道</dt>
                <dd>{{ labelOf(studentTracks, mine.track) }}</dd>
              </div>
            </dl>

            <div class="state-actions">
              <el-button v-if="mine.status === '0'" :loading="canceling" @click="handleCancel">撤回认证</el-button>
              <el-button v-if="mine.status === '1'" type="primary" @click="router.push('/models')">去 AI 工具箱</el-button>
              <el-button v-if="mine.status === '1'" @click="router.push('/jobs')">去任务广场</el-button>
            </div>
          </div>

          <div v-if="canSubmit" class="card form-card">
            <h2>{{ mine ? '重新提交认证' : '填写认证信息' }}</h2>
            <p class="muted form-tip">信息只用于核验在读身份，不会在社区公开展示。</p>
            <el-form ref="formRef" :model="form" :rules="rules" label-position="top" class="verify-form">
              <div class="form-grid">
                <el-form-item label="真实姓名" prop="realName">
                  <el-input v-model="form.realName" maxlength="50" placeholder="和学信网上的姓名一致" />
                </el-form-item>
                <el-form-item label="学校名称" prop="school">
                  <el-input v-model="form.school" maxlength="100" placeholder="例如：河北大学" />
                </el-form-item>
                <el-form-item label="学历层次" prop="degree">
                  <el-select v-model="form.degree" placeholder="请选择">
                    <el-option v-for="item in studentDegrees" :key="item.value" :label="item.label" :value="item.value" />
                  </el-select>
                </el-form-item>
                <el-form-item label="入学年份" prop="entryYear">
                  <el-select v-model="form.entryYear" placeholder="请选择">
                    <el-option v-for="year in entryYears" :key="year" :label="`${year} 年`" :value="year" />
                  </el-select>
                </el-form-item>
                <el-form-item label="院系 / 专业（选填）" prop="college">
                  <el-input v-model="form.college" maxlength="100" placeholder="例如：计算机学院 软件工程" />
                </el-form-item>
                <el-form-item label="联系电话（选填）" prop="contactPhone">
                  <el-input v-model="form.contactPhone" maxlength="20" placeholder="审核有疑问时联系你" />
                </el-form-item>
              </div>

              <el-form-item label="学信网在线验证码" prop="chsiCode">
                <el-input
                  v-model="form.chsiCode"
                  maxlength="40"
                  placeholder="在学信网「教育部学籍在线验证报告」上，一串字母和数字"
                  class="code-input"
                />
              </el-form-item>

              <el-form-item label="最感兴趣的赛道（选填）" prop="track">
                <el-radio-group v-model="form.track" class="track-group">
                  <el-radio-button v-for="item in studentTracks" :key="item.value" :value="item.value">{{ item.label }}</el-radio-button>
                </el-radio-group>
              </el-form-item>

              <p class="verify-consent">
                提交即表示你同意我们按<router-link to="/privacy" target="_blank">《隐私政策》</router-link>使用以上信息，并用学信网在线验证码核验你的学生身份（只用于核验，不保存验证报告）。
              </p>
              <el-button type="primary" size="large" class="submit-btn" :loading="submitting" @click="handleSubmit">
                提交认证
              </el-button>
            </el-form>
          </div>
        </template>
      </div>

      <aside class="verify-side">
        <div class="card side-card">
          <h3>怎么拿到在线验证码</h3>
          <ol class="howto">
            <li>打开学信网（chsi.com.cn），用手机号登录「学信档案」</li>
            <li>进入「在线验证报告」，找到「教育部学籍在线验证报告」，点申请或查看</li>
            <li>有效期建议选一个月以上，审核期间不要过期</li>
            <li>报告上的「在线验证码」复制过来，填到左边</li>
          </ol>
          <p class="muted side-note">各步骤的叫法以学信网页面实际显示为准。验证码过期后重新生成一个即可。</p>
          <a class="more-link" href="https://my.chsi.com.cn/archive/index.jsp" target="_blank" rel="noopener">打开学信档案 →</a>
        </div>

        <div class="card side-card">
          <h3>认证后能得到什么</h3>
          <ul class="gains">
            <li><b>AI 额度</b><span>模型超市、视频创作免费练手</span></li>
            <li><b>接任务资格</b><span>任务广场里的任务都可以报名</span></li>
            <li><b>参赛资格</b><span>社区挑战赛面向认证学生开放</span></li>
            <li><b>认证标识</b><span>作品集主页上显示在读认证</span></li>
          </ul>
        </div>
      </aside>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ElMessage, ElMessageBox, type FormInstance, type FormRules } from 'element-plus';
import { computed, onMounted, reactive, ref } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import { cancelStudentAuth, getMyStudentAuth, type StudentAuthForm, type StudentAuthItem, submitStudentAuth } from '@/api/portal';
import PageHero from '@/components/PageHero.vue';
import { labelOf, studentAuthStatuses, studentDegrees, studentTracks } from '@/constants/dicts';
import { isLoggedIn } from '@/store/user';
import { formatDate } from '@/utils/format';

const router = useRouter();
const route = useRoute();

const loading = ref(false);
const submitting = ref(false);
const canceling = ref(false);
const mine = ref<StudentAuthItem | null>(null);
const formRef = ref<FormInstance>();

const thisYear = new Date().getFullYear();
/** 在读学生的入学年份：博士最长按 8 年算 */
const entryYears = Array.from({ length: 9 }, (_, i) => thisYear - i);

const form = reactive<StudentAuthForm>({
  realName: '',
  school: '',
  college: '',
  degree: '2',
  entryYear: undefined,
  chsiCode: '',
  contactPhone: '',
  track: ''
});

const rules: FormRules = {
  realName: [{ required: true, message: '请填写真实姓名', trigger: 'blur' }],
  school: [{ required: true, message: '请填写学校名称', trigger: 'blur' }],
  degree: [{ required: true, message: '请选择学历层次', trigger: 'change' }],
  entryYear: [{ required: true, message: '请选择入学年份', trigger: 'change' }],
  chsiCode: [
    { required: true, message: '请填写学信网在线验证码', trigger: 'blur' },
    {
      validator: (_rule, value: string, callback) => {
        const code = (value || '').replace(/\s+/g, '');
        callback(/^[A-Za-z0-9]{8,32}$/.test(code) ? undefined : new Error('验证码只包含字母和数字，请对照报告核对'));
      },
      trigger: 'blur'
    }
  ],
  contactPhone: [{ pattern: /^$|^[0-9+\-\s]{6,20}$/, message: '联系电话格式不正确', trigger: 'blur' }]
};

const statusOf = (status: string) => studentAuthStatuses[status] ?? studentAuthStatuses['3'];

/** 没提交过、被驳回、撤回过，都可以（重新）提交 */
const canSubmit = computed(() => !mine.value || mine.value.status === '2' || mine.value.status === '3');

const quotaText = computed(() => {
  switch (mine.value?.quotaStatus) {
    case '1':
      return `AI 额度已经发放（${mine.value?.quotaRemark || '已到账'}），在 AI 平台「钱包与券」可以看到余额和到期日，去 AI 工具箱开始练手吧。`;
    case '2':
      return `额度发放遇到问题：${mine.value?.quotaRemark || '请联系社区运营'}。`;
    default:
      return 'AI 额度发放后会在这里显示，也可以在 AI 平台「钱包与券」查看。现在已经可以去任务广场报名了。';
  }
});

const goLogin = () => router.push({ path: '/login', query: { redirect: route.fullPath } });

const loadMine = async () => {
  loading.value = true;
  try {
    const res = await getMyStudentAuth();
    mine.value = res.data;
    // 被驳回时把上次填的内容带出来，改一改就能再提交
    if (mine.value && canSubmit.value) {
      Object.assign(form, {
        realName: mine.value.realName,
        school: mine.value.school,
        college: mine.value.college || '',
        degree: mine.value.degree,
        entryYear: mine.value.entryYear,
        chsiCode: mine.value.status === '2' ? '' : mine.value.chsiCode,
        contactPhone: mine.value.contactPhone || '',
        track: mine.value.track || ''
      });
    }
  } finally {
    loading.value = false;
  }
};

const handleSubmit = async () => {
  const valid = await formRef.value?.validate().catch(() => false);
  if (!valid) {
    return;
  }
  submitting.value = true;
  try {
    const res = await submitStudentAuth({ ...form, chsiCode: form.chsiCode.replace(/\s+/g, '').toUpperCase() });
    ElMessage.success(res.msg || '认证已提交');
    await loadMine();
  } finally {
    submitting.value = false;
  }
};

const handleCancel = async () => {
  if (!mine.value) {
    return;
  }
  try {
    await ElMessageBox.confirm('撤回后可以修改信息重新提交，确定撤回吗？', '撤回认证', { type: 'warning' });
  } catch {
    return;
  }
  canceling.value = true;
  try {
    await cancelStudentAuth(mine.value.authId);
    ElMessage.success('已撤回');
    await loadMine();
  } finally {
    canceling.value = false;
  }
};

onMounted(() => {
  if (isLoggedIn()) {
    loadMine();
  }
});
</script>

<style scoped>
.verify-layout {
  display: grid;
  grid-template-columns: minmax(0, 1fr) 340px;
  gap: 24px;
  align-items: start;
  margin-top: -24px;
  padding-bottom: 56px;
  position: relative;
  z-index: 2;
}

.verify-main {
  display: grid;
  gap: 20px;
}

.state-card,
.form-card,
.side-card {
  padding: 28px 30px;
}

.state-card--loading {
  min-height: 220px;
}

.state-card h2,
.form-card h2 {
  margin: 14px 0 8px;
  font-size: 22px;
}

.state-card p {
  margin: 0 0 8px;
  line-height: 1.8;
  color: var(--portal-text-2);
}

.state-head {
  display: flex;
  align-items: center;
  gap: 12px;
}

.state-card--1 {
  background: var(--surface-subtle);
}

.state-card .reject-reason {
  font-weight: 600;
  color: var(--danger);
}

.state-info {
  display: flex;
  flex-wrap: wrap;
  gap: 12px 36px;
  margin: 18px 0 0;
  padding-top: 16px;
  border-top: 1px solid var(--portal-border);
}

.state-info dt {
  font-size: 12px;
  color: var(--portal-text-3);
}

.state-info dd {
  margin: 4px 0 0;
  font-weight: 600;
}

.state-actions {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
  margin-top: 20px;
}

.form-tip {
  margin: 0 0 18px;
  font-size: 13px;
}

.form-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 0 20px;
}

.verify-form :deep(.el-select) {
  width: 100%;
}

.code-input :deep(input) {
  font-family: var(--portal-mono);
  letter-spacing: 1px;
  text-transform: uppercase;
}

.track-group {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.track-group :deep(.el-radio-button__inner) {
  border-left: var(--el-border);
  border-radius: 6px;
}

.submit-btn {
  min-width: 160px;
  margin-top: 6px;
}

.verify-consent {
  margin: 0 0 8px;
  font-size: 12px;
  line-height: 1.7;
  color: var(--portal-text-3);
}

.verify-consent a {
  color: var(--el-color-primary);
}

.verify-side {
  display: grid;
  gap: 20px;
}

.side-card h3 {
  margin: 0 0 12px;
  font-size: 16px;
}

.howto {
  margin: 0;
  padding-left: 20px;
  font-size: 14px;
  line-height: 1.9;
  color: var(--portal-text-2);
}

.side-note {
  margin: 10px 0 12px;
  font-size: 12px;
  line-height: 1.7;
}

.gains {
  list-style: none;
  margin: 0;
  padding: 0;
  display: grid;
  gap: 12px;
}

.gains li {
  display: flex;
  flex-direction: column;
  gap: 2px;
  padding-left: 12px;
  border-left: 3px solid var(--c-soft);
}

.gains b {
  font-size: 14px;
}

.gains span {
  font-size: 13px;
  color: var(--portal-text-3);
}

@media (max-width: 960px) {
  .verify-layout {
    grid-template-columns: minmax(0, 1fr);
    margin-top: -24px;
  }
}

@media (max-width: 600px) {
  .form-grid {
    grid-template-columns: minmax(0, 1fr);
  }

  .state-card,
  .form-card,
  .side-card {
    padding: 22px 18px;
  }
}
</style>
