<template>
  <el-dialog
    :model-value="modelValue"
    title="OPC 入驻申请"
    width="760px"
    append-to-body
    destroy-on-close
    @update:model-value="(value: boolean) => emit('update:modelValue', value)"
  >
    <div class="form-tip">
      运营方收到完整信息后 1—3 个工作日内完成审核；审核通过即开通入驻权益（算力券 / 模型券、承接需求资格），结果可在「个人中心 → 我的入驻」查看。
    </div>

    <el-form ref="formRef" :model="form" :rules="rules" label-width="96px">
      <el-row :gutter="16">
        <el-col :sm="12" :xs="24">
          <el-form-item label="申请人" prop="applicantName">
            <el-input v-model="form.applicantName" maxlength="50" placeholder="负责人姓名" />
          </el-form-item>
        </el-col>
        <el-col :sm="12" :xs="24">
          <el-form-item label="联系电话" prop="contactPhone">
            <el-input v-model="form.contactPhone" maxlength="20" placeholder="手机号" />
          </el-form-item>
        </el-col>
        <el-col :sm="12" :xs="24">
          <el-form-item label="电子邮箱" prop="email">
            <el-input v-model="form.email" maxlength="100" placeholder="选填" />
          </el-form-item>
        </el-col>
        <el-col :sm="12" :xs="24">
          <el-form-item label="主体类型" prop="entityType">
            <el-select v-model="form.entityType" placeholder="请选择">
              <el-option v-for="item in opcEntityTypes" :key="item.value" :label="item.label" :value="item.value" />
            </el-select>
          </el-form-item>
        </el-col>
        <el-col :sm="12" :xs="24">
          <el-form-item label="企业名称" prop="companyName">
            <el-input
              v-model="form.companyName"
              maxlength="100"
              :placeholder="form.entityType === '1' ? '拟注册名称，可不填' : '营业执照上的名称'"
            />
          </el-form-item>
        </el-col>
        <el-col :sm="12" :xs="24">
          <el-form-item label="信用代码" prop="creditCode">
            <el-input v-model="form.creditCode" maxlength="30" placeholder="已登记主体填写" />
          </el-form-item>
        </el-col>
        <el-col :sm="12" :xs="24">
          <el-form-item label="产业方向" prop="industry">
            <el-select v-model="form.industry" placeholder="请选择">
              <el-option v-for="item in opcIndustries" :key="item.value" :label="item.label" :value="item.value" />
            </el-select>
          </el-form-item>
        </el-col>
        <el-col :sm="12" :xs="24">
          <el-form-item label="团队人数" prop="teamSize">
            <el-input-number v-model="form.teamSize" :min="1" :max="10" />
            <span class="unit">人</span>
          </el-form-item>
        </el-col>
        <el-col :span="24">
          <el-form-item label="入驻形式" prop="settleType">
            <el-radio-group v-model="form.settleType">
              <el-radio v-for="item in opcSettleTypes" :key="item.value" :value="item.value">{{ item.label }}</el-radio>
            </el-radio-group>
          </el-form-item>
        </el-col>
        <el-col :span="24">
          <el-form-item label="项目名称" prop="projectName">
            <el-input v-model="form.projectName" maxlength="100" placeholder="创业项目或产品名称" />
          </el-form-item>
        </el-col>
        <el-col :span="24">
          <el-form-item label="项目简介" prop="projectIntro">
            <el-input
              v-model="form.projectIntro"
              type="textarea"
              :rows="4"
              maxlength="2000"
              show-word-limit
              placeholder="创业方向、技术背景、发展规划等"
            />
          </el-form-item>
        </el-col>
        <el-col :span="24">
          <el-form-item label="需要的服务">
            <el-checkbox-group v-model="needs">
              <el-checkbox v-for="item in opcServiceNeeds" :key="item" :value="item">{{ item }}</el-checkbox>
            </el-checkbox-group>
          </el-form-item>
        </el-col>
      </el-row>
    </el-form>

    <template #footer>
      <el-button @click="emit('update:modelValue', false)">取消</el-button>
      <el-button type="primary" :loading="submitting" @click="submit">提交申请</el-button>
    </template>
  </el-dialog>
</template>

<script setup lang="ts">
import { ElMessage, type FormInstance, type FormRules } from 'element-plus';
import { reactive, ref } from 'vue';
import { submitOpcApply } from '@/api/portal';
import { opcEntityTypes, opcIndustries, opcServiceNeeds, opcSettleTypes } from '@/constants/dicts';

defineProps<{ modelValue: boolean }>();
const emit = defineEmits<{
  (e: 'update:modelValue', value: boolean): void;
  (e: 'submitted'): void;
}>();

const formRef = ref<FormInstance>();
const submitting = ref(false);
const needs = ref<string[]>([]);
const form = reactive({
  applicantName: '',
  contactPhone: '',
  email: '',
  entityType: '1',
  companyName: '',
  creditCode: '',
  industry: '1',
  settleType: '1',
  teamSize: 1,
  projectName: '',
  projectIntro: ''
});

const rules: FormRules = {
  applicantName: [{ required: true, message: '请输入申请人姓名', trigger: 'blur' }],
  contactPhone: [
    { required: true, message: '请输入联系电话', trigger: 'blur' },
    { pattern: /^[0-9+\-\s]{6,20}$/, message: '联系电话格式不正确', trigger: 'blur' }
  ],
  email: [{ type: 'email', message: '邮箱格式不正确', trigger: 'blur' }],
  entityType: [{ required: true, message: '请选择主体类型', trigger: 'change' }],
  companyName: [
    {
      validator: (_rule, value, callback) => {
        if (form.entityType !== '1' && !value) {
          callback(new Error('请输入企业名称'));
        } else {
          callback();
        }
      },
      trigger: 'blur'
    }
  ],
  industry: [{ required: true, message: '请选择产业方向', trigger: 'change' }],
  settleType: [{ required: true, message: '请选择参与方式', trigger: 'change' }],
  projectName: [{ required: true, message: '请输入项目名称', trigger: 'blur' }],
  projectIntro: [
    { required: true, message: '请填写项目简介', trigger: 'blur' },
    { min: 10, message: '项目简介至少 10 个字', trigger: 'blur' }
  ]
};

const submit = async () => {
  const valid = await formRef.value?.validate().catch(() => false);
  if (!valid) {
    return;
  }
  submitting.value = true;
  try {
    const res = await submitOpcApply({ ...form, serviceNeeds: needs.value.join(',') });
    ElMessage.success(res.msg || '申请已提交，请等待审核');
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
.unit {
  margin-left: 8px;
  color: var(--portal-text-2);
}

:deep(.el-checkbox) {
  margin-right: 18px;
}
</style>
