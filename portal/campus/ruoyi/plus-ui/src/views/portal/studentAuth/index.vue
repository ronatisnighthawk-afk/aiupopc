<template>
  <div class="p-2 app-container portal-student-auth-page">
    <div class="search-wrap">
      <el-card shadow="hover" class="search-panel" :class="{ 'is-collapsed': !showSearch }">
        <template #header>
          <div class="panel-heading search-panel-toggle" @click.stop="showSearch = !showSearch">
            <div>
              <span class="panel-kicker">Search Filters</span>
              <h3>筛选条件</h3>
            </div>
          </div>
        </template>
        <el-form ref="queryFormRef" :model="queryParams" :inline="true" class="query-form">
          <el-form-item label="姓名" prop="realName">
            <el-input v-model="queryParams.realName" placeholder="请输入姓名" clearable @keyup.enter="handleQuery" />
          </el-form-item>
          <el-form-item label="学校" prop="school">
            <el-input v-model="queryParams.school" placeholder="请输入学校" clearable @keyup.enter="handleQuery" />
          </el-form-item>
          <el-form-item label="验证码" prop="chsiCode">
            <el-input v-model="queryParams.chsiCode" placeholder="学信网在线验证码" clearable @keyup.enter="handleQuery" />
          </el-form-item>
          <el-form-item label="学历" prop="degree">
            <el-select v-model="queryParams.degree" placeholder="全部" clearable>
              <el-option v-for="dict in portal_student_degree" :key="dict.value" :label="dict.label" :value="dict.value" />
            </el-select>
          </el-form-item>
          <el-form-item label="状态" prop="status">
            <el-select v-model="queryParams.status" placeholder="全部" clearable>
              <el-option v-for="dict in portal_apply_status" :key="dict.value" :label="dict.label" :value="dict.value" />
            </el-select>
          </el-form-item>
          <el-form-item>
            <el-button type="primary" icon="Search" @click="handleQuery">搜索</el-button>
            <el-button icon="Refresh" @click="resetQuery">重置</el-button>
          </el-form-item>
        </el-form>
      </el-card>
    </div>

    <el-card shadow="hover" class="table-panel">
      <template #header>
        <div class="toolbar-shell">
          <div class="table-heading">
            <span class="panel-kicker">Student Verification</span>
            <h3>学生认证</h3>
            <p>共 {{ total }} 条。审核前请到学信网用验证码核验，确认姓名、学校与在读状态一致后再通过。</p>
          </div>
          <div class="toolbar-actions">
            <el-button type="primary" plain icon="Link" @click="openChsi()">打开学信网核验页</el-button>
            <el-button
              v-hasPermi="['portal:studentAuth:remove']"
              type="danger"
              plain
              icon="Delete"
              :disabled="multiple"
              @click="handleDelete()"
            >
              删除
            </el-button>
            <right-toolbar v-model:show-search="showSearch" :search="false" @query-table="getList"></right-toolbar>
          </div>
        </div>
      </template>

      <el-table v-loading="loading" border class="data-table" :data="authList" @selection-change="handleSelectionChange">
        <el-table-column type="selection" width="55" align="center" />
        <el-table-column label="姓名" align="center" prop="realName" width="100" />
        <el-table-column label="学校" prop="school" min-width="160" :show-overflow-tooltip="true" />
        <el-table-column label="学历" align="center" prop="degree" width="80">
          <template #default="scope">
            <dict-tag :options="portal_student_degree" :value="scope.row.degree" />
          </template>
        </el-table-column>
        <el-table-column label="入学年份" align="center" prop="entryYear" width="90" />
        <el-table-column label="学信网验证码" align="center" prop="chsiCode" min-width="190">
          <template #default="scope">
            <span class="code">{{ scope.row.chsiCode }}</span>
            <el-button link type="primary" icon="DocumentCopy" @click="copyCode(scope.row.chsiCode)"></el-button>
          </template>
        </el-table-column>
        <el-table-column label="状态" align="center" prop="status" width="90">
          <template #default="scope">
            <dict-tag :options="portal_apply_status" :value="scope.row.status" />
          </template>
        </el-table-column>
        <el-table-column label="申请账号" align="center" prop="createByName" width="110" />
        <el-table-column label="提交时间" align="center" prop="createTime" width="170" />
        <el-table-column label="操作" align="center" width="130" class-name="small-padding fixed-width">
          <template #default="scope">
            <el-tooltip content="详情" placement="top">
              <el-button link type="primary" icon="View" @click="handleDetail(scope.row)"></el-button>
            </el-tooltip>
            <el-tooltip v-if="scope.row.status === '0'" content="审核" placement="top">
              <el-button v-hasPermi="['portal:studentAuth:audit']" link type="primary" icon="Stamp" @click="handleAudit(scope.row)"></el-button>
            </el-tooltip>
            <el-tooltip content="删除" placement="top">
              <el-button v-hasPermi="['portal:studentAuth:remove']" link type="primary" icon="Delete" @click="handleDelete(scope.row)"></el-button>
            </el-tooltip>
          </template>
        </el-table-column>
      </el-table>

      <pagination
        v-show="total > 0"
        v-model:page="queryParams.pageNum"
        v-model:limit="queryParams.pageSize"
        :total="total"
        @pagination="getList"
      />
    </el-card>

    <el-dialog v-model="detailDialog.visible" title="学生认证详情" width="720px" append-to-body>
      <el-descriptions :column="2" border>
        <el-descriptions-item label="姓名">{{ detail.realName }}</el-descriptions-item>
        <el-descriptions-item label="学校">{{ detail.school }}</el-descriptions-item>
        <el-descriptions-item label="院系专业">{{ detail.college || '-' }}</el-descriptions-item>
        <el-descriptions-item label="学历">
          <dict-tag :options="portal_student_degree" :value="detail.degree" />
        </el-descriptions-item>
        <el-descriptions-item label="入学年份">{{ detail.entryYear }}</el-descriptions-item>
        <el-descriptions-item label="联系电话">{{ detail.contactPhone || '-' }}</el-descriptions-item>
        <el-descriptions-item label="学信网验证码" :span="2">
          <span class="code">{{ detail.chsiCode }}</span>
          <el-button link type="primary" icon="DocumentCopy" @click="copyCode(detail.chsiCode)">复制</el-button>
          <el-button link type="primary" icon="Link" @click="openChsi(detail.chsiCode)">去学信网核验</el-button>
        </el-descriptions-item>
        <el-descriptions-item label="感兴趣的赛道">
          <dict-tag v-if="detail.track" :options="portal_student_track" :value="detail.track" />
          <span v-else>-</span>
        </el-descriptions-item>
        <el-descriptions-item label="申请账号">{{ detail.createByName || '-' }}</el-descriptions-item>
        <el-descriptions-item label="提交时间">{{ detail.createTime }}</el-descriptions-item>
        <el-descriptions-item label="状态">
          <dict-tag :options="portal_apply_status" :value="detail.status" />
        </el-descriptions-item>
        <el-descriptions-item label="审核人">{{ detail.auditByName || '-' }}</el-descriptions-item>
        <el-descriptions-item label="审核时间">{{ detail.auditTime || '-' }}</el-descriptions-item>
        <el-descriptions-item label="审核意见" :span="2">{{ detail.auditRemark || '-' }}</el-descriptions-item>
      </el-descriptions>
    </el-dialog>

    <el-dialog v-model="auditDialog.visible" title="审核学生认证" width="560px" append-to-body destroy-on-close>
      <el-alert type="info" :closable="false" show-icon class="audit-tip">
        <template #title>
          先到学信网输入验证码
          <b class="code">{{ auditTarget.chsiCode }}</b>
          核验，确认报告里的姓名「{{ auditTarget.realName }}」、学校「{{ auditTarget.school }}」一致，且学籍状态为在读。
        </template>
        <el-button link type="primary" icon="Link" @click="openChsi(auditTarget.chsiCode)">打开学信网核验页</el-button>
      </el-alert>
      <el-form ref="auditFormRef" :model="auditForm" :rules="auditRules" label-width="80px">
        <el-form-item label="审核结果" prop="status">
          <el-radio-group v-model="auditForm.status">
            <el-radio value="1">通过</el-radio>
            <el-radio value="2">驳回</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="审核意见" prop="auditRemark">
          <el-input
            v-model="auditForm.auditRemark"
            type="textarea"
            :rows="3"
            maxlength="500"
            show-word-limit
            :placeholder="auditForm.status === '2' ? '驳回必填，会展示给学生，例如：验证码已过期，请重新生成后提交' : '可选，会展示给学生'"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <div class="dialog-footer">
          <el-button type="primary" :loading="auditing" @click="submitAudit">确 定</el-button>
          <el-button @click="closeAuditDialog">取 消</el-button>
        </div>
      </template>
    </el-dialog>
  </div>
</template>

<script setup name="PortalStudentAuth" lang="ts">
import {
  auditPortalStudentAuth,
  delPortalStudentAuth,
  getPortalStudentAuth,
  listPortalStudentAuth
} from '@/api/portal/studentAuth';
import type { PortalStudentAuthAuditForm, PortalStudentAuthQuery, PortalStudentAuthVO } from '@/api/portal/studentAuth/types';
import { useLoading } from '@/hooks/async/useLoading';
import { useDialogState } from '@/hooks/dialog/useDialogState';
import { useSearchReset } from '@/hooks/form/useSearchReset';
import { useSearchToggle } from '@/hooks/form/useSearchToggle';
import { useTableSelection } from '@/hooks/table/useTableSelection';
import modal from '@/plugins/modal';
import { useDict } from '@/utils/dict';

/** 学信网《教育部学籍在线验证报告》的查询入口 */
const CHSI_VERIFY_URL = 'https://www.chsi.com.cn/xlcx/bgcx.jsp';

const { portal_apply_status, portal_student_degree, portal_student_track } = toRefs<any>(
  useDict('portal_apply_status', 'portal_student_degree', 'portal_student_track')
);

const authList = ref<PortalStudentAuthVO[]>([]);
const total = ref(0);
const { loading, withLoading } = useLoading(true);
const { showSearch } = useSearchToggle();
const queryFormRef = ref<ElFormInstance>();
const auditFormRef = ref<ElFormInstance>();
const auditing = ref(false);

const queryParams = ref<PortalStudentAuthQuery>({
  pageNum: 1,
  pageSize: 10,
  realName: '',
  school: '',
  chsiCode: '',
  degree: '',
  status: ''
});

const detail = ref<PortalStudentAuthVO>({} as PortalStudentAuthVO);
const auditTarget = ref<PortalStudentAuthVO>({} as PortalStudentAuthVO);
const auditForm = ref<PortalStudentAuthAuditForm>({ authId: undefined, status: '1', auditRemark: '' });
const auditRules = {
  status: [{ required: true, message: '请选择审核结果', trigger: 'change' }],
  auditRemark: [
    {
      validator: (_rule: unknown, value: string, callback: (error?: Error) => void) => {
        if (auditForm.value.status === '2' && !value?.trim()) {
          callback(new Error('驳回时请写明原因'));
          return;
        }
        callback();
      },
      trigger: 'blur'
    }
  ]
};

const { ids, multiple, handleSelectionChange } = useTableSelection<PortalStudentAuthVO>(item => item.authId);
const { dialog: detailDialog, openDialog: openDetailDialog } = useDialogState('学生认证详情');
const { dialog: auditDialog, openDialog: openAuditDialog, closeDialog: closeAuditDialog } = useDialogState('审核学生认证');

/** 查询认证列表 */
const getList = async () => {
  await withLoading(async () => {
    const res = await listPortalStudentAuth(queryParams.value);
    authList.value = res.data?.rows;
    total.value = res.data?.total;
  });
};

/** 搜索 */
const handleQuery = () => {
  queryParams.value.pageNum = 1;
  getList();
};

const { resetQuery } = useSearchReset({
  queryFormRef,
  queryParams,
  pageNumKey: 'pageNum',
  afterReset: () => {
    handleQuery();
  }
});

/** 复制验证码，方便粘到学信网 */
const copyCode = async (code: string) => {
  try {
    await navigator.clipboard.writeText(code);
    modal.msgSuccess('验证码已复制');
  } catch {
    modal.msgWarning('浏览器不允许自动复制，请手动选中复制');
  }
};

/** 打开学信网核验页；带了验证码时顺手复制，到学信网直接粘贴 */
const openChsi = (code?: string) => {
  if (code) {
    copyCode(code);
  }
  window.open(CHSI_VERIFY_URL, '_blank', 'noopener');
};

/** 详情 */
const handleDetail = async (row: PortalStudentAuthVO) => {
  const { data } = await getPortalStudentAuth(row.authId);
  detail.value = data;
  openDetailDialog();
};

/** 打开审核 */
const handleAudit = (row: PortalStudentAuthVO) => {
  auditTarget.value = row;
  auditForm.value = { authId: row.authId, status: '1', auditRemark: '' };
  openAuditDialog();
};

/** 提交审核 */
const submitAudit = () => {
  auditFormRef.value?.validate(async (valid: boolean) => {
    if (!valid) {
      return;
    }
    auditing.value = true;
    try {
      const res: any = await auditPortalStudentAuth(auditForm.value);
      // 后端返回的说明：审核结果已同步到 AI 平台申请中心，审核通过时按规则自动发券的结果
      modal.msgSuccess(res?.msg || '审核完成');
      closeAuditDialog();
      await getList();
    } finally {
      auditing.value = false;
    }
  });
};

/** 删除 */
const handleDelete = async (row?: Partial<PortalStudentAuthVO>) => {
  const authIds = row?.authId || ids.value;
  await modal.confirm('是否确认删除选中的认证记录？');
  await delPortalStudentAuth(authIds);
  await getList();
  modal.msgSuccess('删除成功');
};

const route = useRoute();

onMounted(async () => {
  getList();
  // 从公共 AI 平台申请中心「去门户后台」过来：直接打开这一条（待审核的打开审核，其他打开详情）
  const id = route.query.id as string | undefined;
  if (id) {
    const { data } = await getPortalStudentAuth(id);
    if (data) {
      data.status === '0' ? handleAudit(data) : handleDetail(data);
    }
  }
});
</script>

<style lang="scss" scoped>
@use '@/assets/styles/components/page-shell' as pageShell;

@include pageShell.table-crud-page;

.code {
  font-family: ui-monospace, SFMono-Regular, Menlo, Consolas, monospace;
  letter-spacing: 0.5px;
}

.audit-tip {
  margin-bottom: 18px;
  line-height: 1.7;
}
</style>
