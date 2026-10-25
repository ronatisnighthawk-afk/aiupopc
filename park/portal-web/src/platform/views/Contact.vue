<template>
  <div>
    <PageHero
      kicker="企业采购与合作"
      title="告诉我们你的需求"
      desc="Token 对公采购与充值、AI 办公批量开通与培训、渠道推广合作，提交后 1—2 个工作日内与你联系。"
    />

    <div class="container contact-page">
      <div class="contact-grid">
        <div class="card form-card">
          <el-form ref="formRef" :model="form" :rules="rules" label-position="top">
            <el-form-item label="需求类型" prop="coopType">
              <el-radio-group v-model="form.coopType" class="type-group">
                <el-radio-button v-for="item in platformCoopTypes" :key="item.value" :value="item.value">
                  {{ item.label }}
                </el-radio-button>
              </el-radio-group>
            </el-form-item>
            <el-form-item label="单位名称" prop="orgName">
              <el-input v-model="form.orgName" maxlength="100" placeholder="企业、学校或团队名称" />
            </el-form-item>
            <div class="form-row">
              <el-form-item label="联系人" prop="contactName">
                <el-input v-model="form.contactName" maxlength="50" />
              </el-form-item>
              <el-form-item label="联系电话" prop="contactPhone">
                <el-input v-model="form.contactPhone" maxlength="20" />
              </el-form-item>
            </div>
            <el-form-item label="邮箱（选填）" prop="email">
              <el-input v-model="form.email" maxlength="100" />
            </el-form-item>
            <el-form-item label="需求说明" prop="content">
              <el-input v-model="form.content" type="textarea" :rows="5" maxlength="1500" show-word-limit :placeholder="placeholder" />
            </el-form-item>
            <el-button type="primary" size="large" :loading="submitting" class="submit" @click="submit">
              {{ isLoggedIn() ? '提交需求' : '登录后提交' }}
            </el-button>
            <p class="muted form-tip">提交即表示同意我们就该需求与你联系，详见<router-link to="/privacy">《隐私政策》</router-link>。</p>
          </el-form>
        </div>

        <aside class="side">
          <div class="card side-card">
            <b>想了解具体产品？</b>
            <p>在 AI 办公页面选择产品，直接申请试用或提交采购咨询，顾问会针对该产品联系你。</p>
            <router-link to="/office" class="more-link">去 AI 办公 →</router-link>
          </div>
          <div class="card side-card">
            <b>开发者自助接入</b>
            <p>注册后在个人中心获取 API 令牌，按 OpenAI 规范即可调用。</p>
            <router-link to="/developer" class="more-link">查看接入方式 →</router-link>
          </div>
          <div class="card side-card">
            <b>园区与学校</b>
            <p>需要部署 AI 社区平台、发放算力券与模型券，可以了解我们的行业方案。</p>
            <a v-for="item in site.solutions" :key="item.url" :href="item.url" target="_blank" rel="noopener" class="more-link">
              {{ item.title }} ↗
            </a>
          </div>
        </aside>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ElMessage, type FormInstance, type FormRules } from 'element-plus';
import { computed, reactive, ref } from 'vue';
import { useRouter } from 'vue-router';
import { submitCooperationApply } from '@/api/portal';
import PageHero from '@/components/PageHero.vue';
import { useLoginGate } from '@/composables/useLoginGate';
import { site } from '@/config/site';
import { isLoggedIn, userState } from '@/store/user';
import { PLATFORM_TAG, platformCoopTypes } from '../constants';

const router = useRouter();
const requireLogin = useLoginGate();
const formRef = ref<FormInstance>();
const submitting = ref(false);
const form = reactive({
  coopType: '17',
  orgName: '',
  contactName: userState.nickName,
  contactPhone: userState.phoneNumber,
  email: '',
  content: ''
});

const placeholder = computed(() => platformCoopTypes.find(item => item.value === form.coopType)?.placeholder || '');

const rules: FormRules = {
  coopType: [{ required: true, message: '请选择需求类型', trigger: 'change' }],
  orgName: [{ required: true, message: '请输入单位名称', trigger: 'blur' }],
  contactName: [{ required: true, message: '请输入联系人', trigger: 'blur' }],
  contactPhone: [
    { required: true, message: '请输入联系电话', trigger: 'blur' },
    { pattern: /^[0-9+\-\s]{6,20}$/, message: '联系电话格式不正确', trigger: 'blur' }
  ],
  email: [{ type: 'email', message: '邮箱格式不正确', trigger: 'blur' }],
  content: [{ required: true, message: '请描述你的需求', trigger: 'blur' }]
};

const submit = async () => {
  if (!requireLogin('请先登录后再提交需求') || !formRef.value) {
    return;
  }
  const valid = await formRef.value.validate().catch(() => false);
  if (!valid) {
    return;
  }
  submitting.value = true;
  try {
    const typeLabel = platformCoopTypes.find(item => item.value === form.coopType)?.label || '';
    await submitCooperationApply({ ...form, content: `${PLATFORM_TAG}${typeLabel}：${form.content}` });
    ElMessage.success('提交成功，我们会尽快与你联系');
    router.push({ path: '/user', query: { tab: 'coop' } });
  } catch {
    // 错误信息已由请求工具提示
  } finally {
    submitting.value = false;
  }
};
</script>

<style scoped>
.contact-page {
  padding-top: 28px;
}

.contact-grid {
  display: grid;
  grid-template-columns: minmax(0, 1fr) 340px;
  gap: 20px;
  align-items: start;
}

.form-card {
  padding: 28px;
}

.type-group {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.type-group :deep(.el-radio-button__inner) {
  border-left: var(--el-border);
  border-radius: 8px !important;
}

.form-row {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 16px;
}

.submit {
  width: 100%;
}

.form-tip {
  margin: 12px 0 0;
  font-size: 13px;
}

.form-tip a {
  color: var(--primary);
}

.side {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.side-card {
  padding: 20px;
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.side-card p {
  margin: 0;
  font-size: 14px;
  color: var(--portal-text-2);
  line-height: 1.7;
}

@media (max-width: 900px) {
  .contact-grid,
  .form-row {
    grid-template-columns: minmax(0, 1fr);
  }

  .form-row {
    gap: 0;
  }

  .form-card {
    padding: 20px;
  }
}
</style>
