<template>
  <el-dialog
    :model-value="modelValue"
    :title="isRecruit ? `投递：${job?.title || '岗位'}` : `报名承接：${job?.title || '需求'}`"
    width="640px"
    append-to-body
    destroy-on-close
    @update:model-value="(value: boolean) => emit('update:modelValue', value)"
  >
    <div v-if="job" class="apply-target">
      <div class="apply-name">{{ job.title }}</div>
      <div class="muted">{{ job.company }}<template v-if="job.city"> · {{ job.city }}</template></div>
    </div>

    <el-form ref="formRef" :model="form" :rules="rules" label-width="88px">
      <el-row :gutter="16">
        <el-col :sm="12" :xs="24">
          <el-form-item :label="isRecruit ? '姓名' : '承接人'" prop="name">
            <el-input v-model="form.name" maxlength="50" />
          </el-form-item>
        </el-col>
        <el-col :sm="12" :xs="24">
          <el-form-item label="手机号" prop="phone">
            <el-input v-model="form.phone" maxlength="20" />
          </el-form-item>
        </el-col>
        <el-col :sm="12" :xs="24">
          <el-form-item label="电子邮箱" prop="email">
            <el-input v-model="form.email" maxlength="100" placeholder="选填" />
          </el-form-item>
        </el-col>
        <el-col v-if="isRecruit" :sm="12" :xs="24">
          <el-form-item label="学历" prop="education">
            <el-select v-model="form.education" placeholder="请选择">
              <el-option v-for="item in educationOptions" :key="item" :label="item" :value="item" />
            </el-select>
          </el-form-item>
        </el-col>
        <el-col v-if="isRecruit" :sm="12" :xs="24">
          <el-form-item label="毕业院校" prop="school">
            <el-input v-model="form.school" maxlength="100" />
          </el-form-item>
        </el-col>
        <el-col v-if="isRecruit" :sm="12" :xs="24">
          <el-form-item label="专业" prop="major">
            <el-input v-model="form.major" maxlength="100" />
          </el-form-item>
        </el-col>
        <el-col v-if="isRecruit" :sm="12" :xs="24">
          <el-form-item label="毕业年份" prop="graduationYear">
            <el-input v-model="form.graduationYear" maxlength="10" placeholder="如：2026" />
          </el-form-item>
        </el-col>
        <el-col :span="24">
          <el-form-item :label="isRecruit ? '个人简介' : '承接方案'" prop="selfIntro">
            <el-input
              v-model="form.selfIntro"
              type="textarea"
              :rows="4"
              maxlength="1000"
              show-word-limit
              :placeholder="isRecruit ? '技能特长、项目经历、工作经历等' : '团队情况、相关案例、交付计划与报价思路'"
            />
          </el-form-item>
        </el-col>
        <el-col :span="24">
          <el-form-item :label="isRecruit ? '简历链接' : '案例链接'" prop="resumeUrl">
            <el-input v-model="form.resumeUrl" maxlength="500" placeholder="选填：作品集、案例、网盘或在线简历链接" />
          </el-form-item>
        </el-col>
      </el-row>
    </el-form>
    <p class="apply-consent">提交即表示你同意将以上信息提供给该{{ isRecruit ? '岗位' : '需求' }}的发布方，用于对方评估和联系你。详见<router-link to="/privacy" target="_blank">《隐私政策》</router-link>。</p>

    <template #footer>
      <el-button @click="emit('update:modelValue', false)">取消</el-button>
      <el-button type="primary" :loading="submitting" @click="submit">提交</el-button>
    </template>
  </el-dialog>
</template>

<script setup lang="ts">
import { ElMessage, type FormInstance, type FormRules } from 'element-plus';
import { computed, reactive, ref } from 'vue';
import { type JobItem, submitJobApply } from '@/api/portal';
import { educationOptions } from '@/constants/dicts';

const props = defineProps<{ modelValue: boolean; job: JobItem | null }>();
const emit = defineEmits<{
  (e: 'update:modelValue', value: boolean): void;
  (e: 'submitted'): void;
}>();

const formRef = ref<FormInstance>();
const submitting = ref(false);
const isRecruit = computed(() => props.job?.jobType === '6');
const form = reactive({
  name: '',
  phone: '',
  email: '',
  education: '本科',
  school: '',
  major: '',
  graduationYear: '',
  selfIntro: '',
  resumeUrl: ''
});

const rules: FormRules = {
  name: [{ required: true, message: '请输入姓名', trigger: 'blur' }],
  phone: [
    { required: true, message: '请输入手机号', trigger: 'blur' },
    { pattern: /^[0-9+\-\s]{6,20}$/, message: '手机号格式不正确', trigger: 'blur' }
  ],
  email: [{ type: 'email', message: '邮箱格式不正确', trigger: 'blur' }],
  selfIntro: [{ required: true, message: '请填写这一项', trigger: 'blur' }],
  resumeUrl: [{ pattern: /^$|^https?:\/\//, message: '请填写以 http 开头的链接', trigger: 'blur' }]
};

const submit = async () => {
  if (!props.job) {
    return;
  }
  const valid = await formRef.value?.validate().catch(() => false);
  if (!valid) {
    return;
  }
  submitting.value = true;
  try {
    const payload = { jobId: props.job.jobId, ...form };
    if (!isRecruit.value) {
      Object.assign(payload, { education: '', school: '', major: '', graduationYear: '' });
    }
    const res = await submitJobApply(payload);
    ElMessage.success(res.msg || '已提交，请留意处理结果');
    emit('update:modelValue', false);
    emit('submitted');
  } catch {
    // 错误信息已由请求工具提示
  } finally {
    submitting.value = false;
  }
};
</script>

<style scoped>
.apply-target {
  margin-bottom: 20px;
  padding: 14px 16px;
  border-radius: 10px;
  background: var(--surface-subtle);
  border: 1px solid var(--portal-border);
}

.apply-name {
  margin-bottom: 4px;
  font-weight: 600;
}

.apply-consent {
  margin: 4px 0 0;
  font-size: 12px;
  line-height: 1.7;
  color: var(--portal-text-3);
}

.apply-consent a {
  color: var(--el-color-primary);
}
</style>
