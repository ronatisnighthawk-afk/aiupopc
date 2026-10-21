<template>
  <div>
    <PageHero
      kicker="共建 AI+OPC 产业生态"
      title="社区共建"
      desc="面向园区与地方政府、算力与模型厂商、产业企业、服务机构、高校院所与投资机构开放合作；预约平台演示也在这里提交。"
    >
      <div class="hero-actions">
        <el-button size="large" class="hero-btn" @click="scrollToForm()">提交合作意向</el-button>
      </div>
    </PageHero>

    <section class="section">
      <div class="container">
        <SectionTitle seal="合" title="合作方向" desc="选择合适的合作方式，平台专人对接" />
        <div class="card demo-card" @click="scrollToForm('8')">
          <span class="coop-icon"><XaIcon name="building" /></span>
          <div>
            <h3>园区 / 政府：预约平台演示</h3>
            <p>想在本地建设或升级 OPC 社区？预约一次演示，按你的园区情况讲清楚建设路径、运营方式与投入产出。</p>
          </div>
          <span class="coop-link">预约演示 →</span>
        </div>
        <div class="grid grid-4">
          <button
            v-for="item in coopCards"
            :key="item.value"
            type="button"
            class="card card--lift coop-card"
            @click="scrollToForm(item.value)"
          >
            <span class="coop-icon"><XaIcon :name="item.icon" /></span>
            <h3>{{ item.title }}</h3>
            <p>{{ item.desc }}</p>
            <span class="coop-link">提交意向 →</span>
          </button>
        </div>
      </div>
    </section>

    <section class="section section--white">
      <div class="container">
        <SectionTitle seal="伴" title="生态伙伴招募" desc="携手政企校各方，为 OPC 超级个体提供全要素支持" />
        <div class="partners">
          <div v-for="group in partners" :key="group.title" class="partner-group">
            <h4>{{ group.title }}</h4>
            <div class="partner-chips">
              <span v-for="name in group.items" :key="name" class="partner-chip">{{ name }}</span>
              <span class="partner-chip partner-chip--open" @click="scrollToForm(group.type)">申请加入 →</span>
            </div>
          </div>
        </div>
      </div>
    </section>

    <section ref="formSection" class="section form-section">
      <div class="container coop-form-wrap">
        <div>
          <SectionTitle seal="洽" title="提交合作意向 / 预约演示" desc="提交后运营人员会尽快与你联系，进度可在个人中心查看" />
          <ol class="coop-steps">
            <li v-for="(step, index) in steps" :key="step.title">
              <span>{{ index + 1 }}</span>
              <div>
                <b>{{ step.title }}</b>
                <p>{{ step.desc }}</p>
              </div>
            </li>
          </ol>
          <div class="coop-contact">
            <p v-if="site.contact.address"><XaIcon name="location" />{{ site.contact.address }}</p>
            <p v-if="site.contact.email"><XaIcon name="mail" />{{ site.contact.email }}</p>
            <p v-if="site.contact.phone"><XaIcon name="phone" />{{ site.contact.phone }}</p>
          </div>
        </div>

        <div class="card coop-form-card">
          <el-form ref="formRef" :model="form" :rules="rules" label-position="top">
            <el-form-item label="合作类型" prop="coopType">
              <el-select v-model="form.coopType" placeholder="请选择">
                <el-option v-for="item in cooperationTypes" :key="item.value" :label="item.label" :value="item.value" />
              </el-select>
            </el-form-item>
            <el-form-item label="单位名称" prop="orgName">
              <el-input v-model="form.orgName" maxlength="100" placeholder="园区、企业、高校或机构名称；个人可填写姓名" />
            </el-form-item>
            <el-row :gutter="12">
              <el-col :sm="12" :xs="24">
                <el-form-item label="联系人" prop="contactName">
                  <el-input v-model="form.contactName" maxlength="50" />
                </el-form-item>
              </el-col>
              <el-col :sm="12" :xs="24">
                <el-form-item label="联系电话" prop="contactPhone">
                  <el-input v-model="form.contactPhone" maxlength="20" />
                </el-form-item>
              </el-col>
            </el-row>
            <el-form-item label="电子邮箱" prop="email">
              <el-input v-model="form.email" maxlength="100" placeholder="选填" />
            </el-form-item>
            <el-form-item label="合作内容 / 需求描述" prop="content">
              <el-input
                v-model="form.content"
                type="textarea"
                :rows="5"
                maxlength="2000"
                show-word-limit
                placeholder="请简要说明合作方向、资源情况或具体需求"
              />
            </el-form-item>
            <el-button type="primary" size="large" class="coop-submit" :loading="submitting" @click="submit">提交</el-button>
          </el-form>
        </div>
      </div>
    </section>
  </div>
</template>

<script setup lang="ts">
import { ElMessage, type FormInstance, type FormRules } from 'element-plus';
import { onMounted, reactive, ref, watch } from 'vue';
import { useRoute } from 'vue-router';
import { submitCooperationApply } from '@/api/portal';
import PageHero from '@/components/PageHero.vue';
import SectionTitle from '@/components/SectionTitle.vue';
import XaIcon from '@/components/XaIcon.vue';
import { useLoginGate } from '@/composables/useLoginGate';
import { site } from '@/config/site';
import { cooperationTypes } from '@/constants/dicts';

const route = useRoute();
const requireLogin = useLoginGate();
const formSection = ref<HTMLElement>();
const formRef = ref<FormInstance>();
const submitting = ref(false);
const form = reactive({ coopType: '8', orgName: '', contactName: '', contactPhone: '', email: '', content: '' });

const rules: FormRules = {
  coopType: [{ required: true, message: '请选择合作类型', trigger: 'change' }],
  orgName: [{ required: true, message: '请输入单位名称', trigger: 'blur' }],
  contactName: [{ required: true, message: '请输入联系人', trigger: 'blur' }],
  contactPhone: [
    { required: true, message: '请输入联系电话', trigger: 'blur' },
    { pattern: /^[0-9+\-\s]{6,20}$/, message: '联系电话格式不正确', trigger: 'blur' }
  ],
  email: [{ type: 'email', message: '邮箱格式不正确', trigger: 'blur' }],
  content: [{ required: true, message: '请填写合作内容或需求', trigger: 'blur' }]
};

const coopCards = [
  { value: '1', icon: 'compute', title: '算力合作', desc: '算力资源接入算力超市，面向 OPC 与企业产品化销售、在线交付。' },
  { value: '2', icon: 'model', title: '模型合作', desc: '大模型接入聚合平台，统一接入、统一计价，提供 Token 优惠。' },
  { value: '3', icon: 'agent', title: '智能体/应用上架', desc: '智能体与 AI 应用上架智能体广场，触达入驻 OPC 与园区企业。' },
  { value: '4', icon: 'job', title: '场景与项目订单', desc: '开放产业场景、发布项目订单，由入驻 OPC 承接交付。' },
  { value: '5', icon: 'users', title: '校企人才共育', desc: '共建课程、赛题与实训项目，打通从学校到就业创业的通道。' },
  { value: '6', icon: 'money', title: '投融资合作', desc: '对接投资机构，为优质 OPC 项目提供融资咨询与路演机会。' },
  { value: '7', icon: 'help', title: '需求与帮助', desc: '算力、模型、注册、政策等任何问题，提交需求专人解答。' }
];

const partners = [
  { title: '算力与模型', type: '1', items: ['智算中心', '云服务商', '大模型厂商'] },
  { title: '企业服务', type: '8', items: ['代账与税务', '律师事务所', '知识产权代理', '人力资源'] },
  { title: '产业与场景', type: '4', items: ['制造企业', '电商与品牌方', '文旅与内容机构'] },
  { title: '人才与资本', type: '5', items: ['高校院所', '职业培训机构', '投资机构'] }
];

const steps = [
  { title: '提交意向', desc: '在线填写合作类型与需求' },
  { title: '专人对接', desc: '运营人员联系确认需求细节' },
  { title: '方案沟通', desc: '结合平台资源制定合作方案' },
  { title: '签约落地', desc: '签订协议，推进合作落地' }
];

const scrollToForm = (type?: string) => {
  if (type) {
    form.coopType = type;
  }
  formSection.value?.scrollIntoView({ behavior: 'smooth', block: 'start' });
};

const applyQueryType = () => {
  const type = route.query.type;
  if (typeof type === 'string' && cooperationTypes.some(item => item.value === type)) {
    scrollToForm(type);
  }
};

onMounted(applyQueryType);
watch(() => route.query.type, applyQueryType);

const submit = async () => {
  if (!requireLogin('请先登录后再提交')) {
    return;
  }
  const valid = await formRef.value?.validate().catch(() => false);
  if (!valid) {
    return;
  }
  submitting.value = true;
  try {
    const res = await submitCooperationApply({ ...form });
    ElMessage.success(res.msg || '提交成功，运营人员会尽快与你联系');
    form.orgName = '';
    form.contactName = '';
    form.contactPhone = '';
    form.email = '';
    form.content = '';
    formRef.value?.clearValidate();
  } catch {
    // 错误信息已由请求工具提示
  } finally {
    submitting.value = false;
  }
};
</script>

<style scoped>
.hero-actions {
  margin-top: 26px;
}

.hero-btn { color: #fff; border: 1px solid var(--primary); background: var(--primary); font-weight: 500; }

.hero-btn:hover, .hero-btn:focus-visible { color: #fff; background: var(--primary-hover); border-color: var(--primary-hover); }

.coop-card {
  display: flex;
  flex-direction: column;
  align-items: flex-start;
  gap: 10px;
  width: 100%;
  padding: 24px 22px;
  font: inherit;
  text-align: left;
  color: inherit;
  cursor: pointer;
}

.coop-icon {
  width: 46px;
  height: 46px;
  display: grid;
  place-items: center;
  border-radius: 8px;
  font-size: 24px;
  color: var(--c-primary);
  background: var(--primary-soft);
}

.coop-card:nth-child(even) .coop-icon {
  color: var(--c-mint);
  background: var(--primary-soft);
}

.coop-card h3 {
  margin: 4px 0 0;
  font-family: var(--portal-display);
  font-size: 18px;
}

.coop-card p {
  margin: 0;
  font-size: 13px;
  line-height: 1.7;
  color: var(--portal-text-2);
}

.coop-link {
  margin-top: auto;
  font-size: 13px;
  color: var(--c-primary);
}

.partners {
  display: grid;
  gap: 18px;
}

.partner-group {
  display: flex;
  align-items: baseline;
  gap: 20px;
  padding-bottom: 18px;
  border-bottom: 1px solid var(--portal-border);
}

.partner-group h4 {
  width: 96px;
  flex-shrink: 0;
  margin: 0;
  font-family: var(--portal-display);
  font-size: 16px;
  color: var(--c-primary);
}

.partner-chips {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
}

.demo-card {
  display: flex;
  align-items: center;
  gap: 18px;
  margin-bottom: 20px;
  padding: 22px 24px;
  cursor: pointer;
  background: var(--surface-subtle);
}

.demo-card h3 {
  margin: 0 0 6px;
  font-size: 18px;
}

.demo-card p {
  margin: 0;
  font-size: 14px;
  color: var(--portal-text-2);
}

.demo-card .coop-link {
  flex-shrink: 0;
  margin-left: auto;
}

.partner-chip.partner-chip--open {
  cursor: pointer;
  color: var(--c-primary);
  border-style: dashed;
}

.partner-chip {
  padding: 6px 14px;
  border-radius: 6px;
  font-size: 14px;
  background: var(--surface-subtle);
  border: 1px solid var(--portal-border);
}

.form-section {
  scroll-margin-top: 76px;
}

.coop-form-wrap {
  display: grid;
  grid-template-columns: 0.9fr 1.1fr;
  gap: 32px;
  align-items: start;
}

.coop-steps {
  margin: 0;
  padding: 0;
  list-style: none;
  display: grid;
  gap: 16px;
}

.coop-steps li {
  display: flex;
  gap: 14px;
}

.coop-steps span {
  width: 32px;
  height: 32px;
  display: grid;
  place-items: center;
  flex-shrink: 0;
  border-radius: 50%;
  font-weight: 600;
  color: #fff;
  background: var(--primary);
}

.coop-steps b {
  font-size: 15px;
}

.coop-steps p {
  margin: 2px 0 0;
  font-size: 13px;
  color: var(--portal-text-2);
}

.coop-contact {
  margin-top: 26px;
  padding: 16px 18px;
  border-radius: 10px;
  background: #fff;
  border: 1px solid var(--portal-border);
}

.coop-contact p {
  display: flex;
  align-items: center;
  gap: 8px;
  margin: 6px 0;
  font-size: 14px;
  color: var(--portal-text-2);
}

.coop-form-card {
  padding: 26px 28px 30px;
  border-top: 3px solid var(--c-primary);
}

.coop-form-card:hover {
  box-shadow: none;
}

.coop-submit {
  width: 100%;
  margin-top: 4px;
}

@media (max-width: 960px) {
  .coop-form-wrap {
    grid-template-columns: minmax(0, 1fr);
  }

  .partner-group {
    flex-direction: column;
    gap: 10px;
  }
}

.coop-form-card { max-width: 760px; } @media (max-width: 640px) { .coop-form-card { padding: 24px 16px; } .demo-card { flex-wrap: wrap; } }
</style>
