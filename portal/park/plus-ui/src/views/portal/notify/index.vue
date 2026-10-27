<template>
  <div class="p-2 app-container portal-notify-page">
    <el-card shadow="hover" class="table-panel mode-panel">
      <div class="mode-line">
        <div>
          <span class="panel-kicker">SMS</span>
          <h3>通知短信：{{ config ? (config.dryRun ? '空跑（只记录，不发送）' : '真实发送') : '…' }}</h3>
          <p v-if="config">
            {{ modeNote }}
            发短信的审核结果：{{ kindsText }}。同一次审核只发一次；没绑手机号的不发；测试号码（{{ (config.testPrefixes || []).join('、') }} 开头）永远不发。
            券到账、快到期、作废，AI 办公咨询进度、采购合作处理结果只发站内消息。
          </p>
        </div>
        <el-button v-hasPermi="['portal:notify:test']" type="primary" plain icon="Message" @click="openTest">发测试短信</el-button>
      </div>
    </el-card>

    <el-card shadow="hover" class="table-panel">
      <el-tabs v-model="tab" @tab-change="onTab">
        <el-tab-pane label="站内消息" name="message">
          <el-form ref="messageFormRef" :model="messageQuery" :inline="true" class="query-form">
            <el-form-item label="手机号" prop="phone">
              <el-input v-model="messageQuery.phone" placeholder="收件人手机号" clearable @keyup.enter="searchMessages" />
            </el-form-item>
            <el-form-item label="事件" prop="event">
              <el-select v-model="messageQuery.event" placeholder="全部" clearable>
                <el-option v-for="e in messageEvents" :key="e.value" :label="e.label" :value="e.value" />
              </el-select>
            </el-form-item>
            <el-form-item label="已读" prop="readFlag">
              <el-select v-model="messageQuery.readFlag" placeholder="全部" clearable>
                <el-option label="未读" value="0" />
                <el-option label="已读" value="1" />
              </el-select>
            </el-form-item>
            <el-form-item>
              <el-button type="primary" icon="Search" @click="searchMessages">搜索</el-button>
              <el-button icon="Refresh" @click="resetMessages">重置</el-button>
            </el-form-item>
          </el-form>

          <el-table v-loading="messageLoading" border class="data-table" :data="messages">
            <el-table-column label="收件人" min-width="130" :show-overflow-tooltip="true">
              <template #default="scope">
                <div>{{ scope.row.userName || '-' }}</div>
                <div class="sub-text">{{ scope.row.phone || scope.row.userId }}</div>
              </template>
            </el-table-column>
            <el-table-column label="事件" align="center" width="100">
              <template #default="scope">{{ eventLabel(scope.row.event) }}</template>
            </el-table-column>
            <el-table-column label="消息" min-width="300">
              <template #default="scope">
                <div class="msg-title">{{ scope.row.title }}</div>
                <div class="sub-text">{{ scope.row.content }}</div>
              </template>
            </el-table-column>
            <el-table-column label="已读" align="center" width="90">
              <template #default="scope">
                <el-tag :type="scope.row.readFlag === '1' ? 'success' : 'warning'" size="small">{{ scope.row.readFlag === '1' ? '已读' : '未读' }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column label="短信" align="center" width="110">
              <template #default="scope">
                <el-tag v-if="scope.row.smsStatus" :type="smsStatus(scope.row.smsStatus).type" size="small">{{ smsStatus(scope.row.smsStatus).label }}</el-tag>
                <span v-else class="sub-text">不发</span>
              </template>
            </el-table-column>
            <el-table-column label="通知时间" align="center" prop="createTime" width="165" />
          </el-table>
          <pagination
            v-show="messageTotal > 0"
            v-model:page="messageQuery.pageNum"
            v-model:limit="messageQuery.pageSize"
            :total="messageTotal"
            @pagination="getMessages"
          />
        </el-tab-pane>

        <el-tab-pane label="短信记录" name="sms">
          <el-form ref="smsFormRef" :model="smsQuery" :inline="true" class="query-form">
            <el-form-item label="手机号" prop="phone">
              <el-input v-model="smsQuery.phone" placeholder="完整手机号" clearable @keyup.enter="searchSms" />
            </el-form-item>
            <el-form-item label="状态" prop="status">
              <el-select v-model="smsQuery.status" placeholder="全部" clearable>
                <el-option v-for="(s, key) in SMS_STATUS" :key="key" :label="s.label" :value="key" />
              </el-select>
            </el-form-item>
            <el-form-item>
              <el-button type="primary" icon="Search" @click="searchSms">搜索</el-button>
              <el-button icon="Refresh" @click="resetSms">重置</el-button>
            </el-form-item>
          </el-form>

          <el-table v-loading="smsLoading" border class="data-table" :data="smsRows">
            <el-table-column label="收件人" min-width="130" :show-overflow-tooltip="true">
              <template #default="scope">
                <div>{{ scope.row.phone || '没有手机号' }}</div>
                <div class="sub-text">{{ scope.row.userName || scope.row.userId }}</div>
              </template>
            </el-table-column>
            <el-table-column label="对应消息" min-width="180" :show-overflow-tooltip="true">
              <template #default="scope">{{ scope.row.title || eventLabel(scope.row.event) }}</template>
            </el-table-column>
            <el-table-column label="模板" min-width="150">
              <template #default="scope">
                <div>{{ scope.row.templateKey === 'approved' ? '审核通过' : '审核未通过' }}</div>
                <div class="sub-text">{{ scope.row.templateId || '（空跑不带模板号）' }}</div>
              </template>
            </el-table-column>
            <el-table-column label="变量" min-width="130" prop="params" :show-overflow-tooltip="true" />
            <el-table-column label="状态" align="center" width="110">
              <template #default="scope">
                <el-tag :type="smsStatus(scope.row.status).type" size="small">{{ smsStatus(scope.row.status).label }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column label="回执号 / 失败原因" min-width="200" :show-overflow-tooltip="true">
              <template #default="scope">
                <span v-if="scope.row.bizId">{{ scope.row.bizId }}</span>
                <span v-else-if="scope.row.errorMsg" class="error-text">{{ scope.row.errorMsg }}</span>
                <span v-else class="sub-text">-</span>
              </template>
            </el-table-column>
            <el-table-column label="尝试" align="center" prop="tryCount" width="70" />
            <el-table-column label="时间" align="center" width="165">
              <template #default="scope">{{ scope.row.sendTime || scope.row.createTime }}</template>
            </el-table-column>
          </el-table>
          <pagination v-show="smsTotal > 0" v-model:page="smsQuery.pageNum" v-model:limit="smsQuery.pageSize" :total="smsTotal" @pagination="getSms" />
          <p class="sub-text tab-foot">
            「已提交」表示阿里云已收下，是否送达在服务器上查：python3 /opt/aiupopc-platform/sms_detail.py 手机号。移动号码在签名的移动报备生效前会失败（PORT_NOT_REGISTERED）。
          </p>
        </el-tab-pane>
      </el-tabs>
    </el-card>

    <el-dialog v-model="testOpen" title="发测试短信" width="460px" append-to-body>
      <el-form ref="testFormRef" :model="testForm" :rules="testRules" label-width="80px">
        <el-form-item label="手机号" prop="phone">
          <el-input v-model="testForm.phone" maxlength="11" placeholder="收短信的手机号" />
        </el-form-item>
        <el-form-item label="模板" prop="templateKey">
          <el-radio-group v-model="testForm.templateKey">
            <el-radio value="approved">审核通过</el-radio>
            <el-radio value="rejected">审核未通过</el-radio>
          </el-radio-group>
        </el-form-item>
      </el-form>
      <p class="sub-text">变量填「算力申请」。空跑时只记录、不发送；测试号码不发。同一手机号 1 分钟内只能收 1 条。</p>
      <template #footer>
        <el-button @click="testOpen = false">取消</el-button>
        <el-button type="primary" :loading="testing" @click="submitTest">发送</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup name="PortalNotify" lang="ts">
import { getNoticeSmsConfig, listNoticeMessage, listNoticeSms, sendNoticeSmsTest } from '@/api/portal/notify';
import type { NoticeMessageQuery, NoticeMessageVO, NoticeSmsConfig, NoticeSmsQuery, NoticeSmsVO } from '@/api/portal/notify/types';
import modal from '@/plugins/modal';

type TagType = 'primary' | 'success' | 'info' | 'warning' | 'danger';

const SMS_STATUS: Record<string, { label: string; type: TagType }> = {
  '0': { label: '待发送', type: 'warning' },
  '1': { label: '已提交', type: 'success' },
  '2': { label: '空跑', type: 'info' },
  '3': { label: '失败', type: 'danger' },
  '4': { label: '没有手机号', type: 'info' },
  '5': { label: '测试号码不发', type: 'info' }
};
const messageEvents = [
  { value: 'apply_result', label: '审核结果' },
  { value: 'apply_progress', label: '申请进度' },
  { value: 'voucher_issued', label: '券到账' },
  { value: 'voucher_expiring', label: '券快到期' },
  { value: 'voucher_voided', label: '券作废' }
];
const KINDS: Record<string, string> = { settle: '入驻 / 加入申请', student: '学生认证', compute: '算力申请' };

const tab = ref('message');
const config = ref<NoticeSmsConfig>();
const messageFormRef = ref<ElFormInstance>();
const smsFormRef = ref<ElFormInstance>();
const testFormRef = ref<ElFormInstance>();

const messages = ref<NoticeMessageVO[]>([]);
const messageTotal = ref(0);
const messageLoading = ref(false);
const messageQuery = ref<NoticeMessageQuery>({ pageNum: 1, pageSize: 20, phone: '', event: '', readFlag: '' });

const smsRows = ref<NoticeSmsVO[]>([]);
const smsTotal = ref(0);
const smsLoading = ref(false);
const smsQuery = ref<NoticeSmsQuery>({ pageNum: 1, pageSize: 20, phone: '', status: '' });

const testOpen = ref(false);
const testing = ref(false);
const testForm = ref({ phone: '', templateKey: 'approved' });
const testRules = {
  phone: [
    { required: true, message: '请填写手机号', trigger: 'blur' },
    { pattern: /^1\d{10}$/, message: '手机号格式不正确', trigger: 'blur' }
  ]
};

const eventLabel = (event: string) => (event === 'sms_test' ? '测试短信' : messageEvents.find(e => e.value === event)?.label || event);
const smsStatus = (status: string) => SMS_STATUS[status] || { label: status, type: 'info' as TagType };

const kindsText = computed(() => (config.value?.kinds || []).map(k => KINDS[k] || k).join('、') || '无');
const modeNote = computed(() => {
  const c = config.value;
  if (!c) {
    return '';
  }
  if (!c.smsService) {
    return '阿里云短信还没配置（测试模式），通知短信只记录。';
  }
  const t = (id: string) => id || '未配置';
  return `审核通过模板 ${t(c.approvedTemplate)}，审核未通过模板 ${t(c.rejectedTemplate)}${c.dryRun ? '：没配模板号的那一类只记录、不发送。' : '。'}`;
});

const getMessages = async () => {
  messageLoading.value = true;
  try {
    const res = await listNoticeMessage(messageQuery.value);
    messages.value = res.data?.rows || [];
    messageTotal.value = res.data?.total || 0;
  } finally {
    messageLoading.value = false;
  }
};

const getSms = async () => {
  smsLoading.value = true;
  try {
    const res = await listNoticeSms(smsQuery.value);
    smsRows.value = res.data?.rows || [];
    smsTotal.value = res.data?.total || 0;
  } finally {
    smsLoading.value = false;
  }
};

const searchMessages = () => {
  messageQuery.value.pageNum = 1;
  getMessages();
};

const resetMessages = () => {
  messageFormRef.value?.resetFields();
  searchMessages();
};

const searchSms = () => {
  smsQuery.value.pageNum = 1;
  getSms();
};

const resetSms = () => {
  smsFormRef.value?.resetFields();
  searchSms();
};

const onTab = (name: string | number) => {
  if (name === 'sms') {
    getSms();
  } else {
    getMessages();
  }
};

const openTest = () => {
  testForm.value = { phone: '', templateKey: 'approved' };
  testOpen.value = true;
};

const submitTest = async () => {
  await testFormRef.value?.validate();
  testing.value = true;
  try {
    const { data } = await sendNoticeSmsTest(testForm.value);
    const s = smsStatus(data?.status || '');
    if (data?.status === '1') {
      modal.msgSuccess(`已提交给阿里云（回执号 ${data.bizId || '-'}）`);
    } else if (data?.status === '3') {
      modal.msgError(`发送失败：${data.errorMsg || '未知原因'}`);
    } else {
      modal.msgWarning(`没有真的发出：${s.label}`);
    }
    testOpen.value = false;
    tab.value = 'sms';
    await getSms();
  } finally {
    testing.value = false;
  }
};

onMounted(async () => {
  getMessages();
  try {
    config.value = (await getNoticeSmsConfig()).data;
  } catch {
    // 错误信息已由请求工具提示
  }
});
</script>

<style lang="scss" scoped>
@use '@/assets/styles/components/page-shell' as pageShell;

@include pageShell.table-crud-page;

.mode-panel {
  margin-bottom: 12px;
}

.mode-line {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 16px;

  h3 {
    margin: 4px 0 6px;
  }

  p {
    margin: 0;
    font-size: 13px;
    line-height: 1.7;
    color: var(--el-text-color-secondary);
  }
}

.msg-title {
  font-weight: 500;
}

.sub-text {
  font-size: 12px;
  color: var(--el-text-color-secondary);
}

.error-text {
  color: var(--el-color-danger);
}

.tab-foot {
  margin: 12px 0 0;
}

@media (max-width: 768px) {
  .mode-line {
    flex-direction: column;
  }
}
</style>
