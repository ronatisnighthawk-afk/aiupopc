<template>
  <el-dialog
    :model-value="modelValue"
    title="发布任务"
    width="680px"
    append-to-body
    destroy-on-close
    class="publish-dialog"
    @update:model-value="emit('update:modelValue', $event)"
  >
    <el-alert type="info" :closable="false" show-icon class="publish-tip">
      社区审核通过后，任务会在任务广场上架；联系方式只给社区运营看，用于核实需求。社区只做撮合，报酬由双方直接结算。
    </el-alert>

    <el-form ref="formRef" :model="form" :rules="rules" label-position="top">
      <el-form-item label="任务名称" prop="title">
        <el-input v-model="form.title" maxlength="100" placeholder="一句话说清楚要做什么，例如：社团招新短视频 2 条" />
      </el-form-item>

      <div class="form-grid">
        <el-form-item label="发布方" prop="company">
          <el-input v-model="form.company" maxlength="100" placeholder="企业、学院、社团或个人称呼" />
        </el-form-item>
        <el-form-item label="任务类型" prop="jobType">
          <el-radio-group v-model="form.jobType">
            <el-radio-button value="3">项目任务</el-radio-button>
            <el-radio-button value="2">实习</el-radio-button>
            <el-radio-button value="1">全职</el-radio-button>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="赛道" prop="track">
          <el-select v-model="form.track" placeholder="选一条最接近的" clearable>
            <el-option v-for="item in studentTracks" :key="item.value" :label="item.label" :value="item.value" />
          </el-select>
        </el-form-item>
        <el-form-item label="报酬" prop="salary">
          <el-input v-model="form.salary" maxlength="50" placeholder="例如：800 元/条、按项目结算" />
        </el-form-item>
        <el-form-item label="交付方式" prop="city">
          <el-input v-model="form.city" maxlength="50" placeholder="例如：线上交付、学校所在城市" />
        </el-form-item>
        <el-form-item label="需要人数" prop="headcount">
          <el-input-number v-model="form.headcount" :min="1" :max="99" controls-position="right" />
        </el-form-item>
        <el-form-item label="报名截止（选填）" prop="deadline">
          <el-date-picker
            v-model="form.deadline"
            type="date"
            value-format="YYYY-MM-DD"
            placeholder="不填表示长期有效"
            :disabled-date="beforeToday"
          />
        </el-form-item>
        <el-form-item label="标签（选填）" prop="tags">
          <el-input v-model="form.tags" maxlength="255" placeholder="逗号分隔，例如：剪辑,AIGC" />
        </el-form-item>
      </div>

      <el-form-item label="任务描述" prop="description">
        <el-input
          v-model="form.description"
          type="textarea"
          :rows="7"
          maxlength="3000"
          show-word-limit
          placeholder="写清楚三件事：要做什么、交付什么（格式、数量、时间）、怎么验收。越具体，越容易找到合适的人。"
        />
      </el-form-item>

      <el-form-item label="联系方式" prop="contactInfo">
        <el-input v-model="form.contactInfo" maxlength="100" placeholder="手机号、微信或邮箱，只给社区运营看" />
      </el-form-item>
    </el-form>

    <template #footer>
      <el-button @click="emit('update:modelValue', false)">取消</el-button>
      <el-button type="primary" :loading="submitting" @click="handleSubmit">提交审核</el-button>
    </template>
  </el-dialog>
</template>

<script setup lang="ts">
import { ElMessage, type FormInstance, type FormRules } from 'element-plus';
import { reactive, ref, watch } from 'vue';
import { submitTask, type TaskSubmitForm } from '@/api/portal';
import { studentTracks } from '@/constants/dicts';

const props = defineProps<{ modelValue: boolean }>();
const emit = defineEmits<{ 'update:modelValue': [value: boolean]; submitted: [] }>();

const formRef = ref<FormInstance>();
const submitting = ref(false);

const emptyForm = (): TaskSubmitForm => ({
  title: '',
  company: '',
  jobType: '3',
  track: '',
  salary: '',
  city: '线上交付',
  headcount: 1,
  deadline: undefined,
  tags: '',
  description: '',
  contactInfo: ''
});

const form = reactive<TaskSubmitForm>(emptyForm());

const rules: FormRules = {
  title: [{ required: true, message: '请填写任务名称', trigger: 'blur' }],
  company: [{ required: true, message: '请填写发布方', trigger: 'blur' }],
  jobType: [{ required: true, message: '请选择任务类型', trigger: 'change' }],
  description: [
    { required: true, message: '请填写任务描述', trigger: 'blur' },
    { min: 20, message: '至少写 20 个字，把要做什么、交付什么、怎么验收写清楚', trigger: 'blur' }
  ],
  contactInfo: [{ required: true, message: '请留一个联系方式', trigger: 'blur' }]
};

const beforeToday = (date: Date) => {
  const today = new Date();
  today.setHours(0, 0, 0, 0);
  return date.getTime() < today.getTime();
};

// 每次打开都是一张空表
watch(
  () => props.modelValue,
  visible => {
    if (visible) {
      Object.assign(form, emptyForm());
    }
  }
);

const handleSubmit = async () => {
  const valid = await formRef.value?.validate().catch(() => false);
  if (!valid) {
    return;
  }
  submitting.value = true;
  try {
    const res = await submitTask({ ...form });
    ElMessage.success(res.msg || '已提交，审核通过后上架');
    emit('update:modelValue', false);
    emit('submitted');
  } finally {
    submitting.value = false;
  }
};
</script>

<style scoped>
.publish-tip {
  margin-bottom: 18px;
  line-height: 1.7;
}

.form-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 0 20px;
}

.form-grid :deep(.el-select),
.form-grid :deep(.el-date-editor),
.form-grid :deep(.el-input-number) {
  width: 100%;
}

@media (max-width: 640px) {
  .form-grid {
    grid-template-columns: minmax(0, 1fr);
  }
}
</style>
