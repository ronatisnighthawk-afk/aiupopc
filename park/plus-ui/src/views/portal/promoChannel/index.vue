<template>
  <div class="p-2 app-container portal-promo-channel-page">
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
          <el-form-item label="渠道编码" prop="code">
            <el-input v-model="queryParams.code" placeholder="请输入编码" clearable @keyup.enter="handleQuery" />
          </el-form-item>
          <el-form-item label="渠道名称" prop="name">
            <el-input v-model="queryParams.name" placeholder="请输入名称" clearable @keyup.enter="handleQuery" />
          </el-form-item>
          <el-form-item label="推广人" prop="owner">
            <el-input v-model="queryParams.owner" placeholder="请输入推广人" clearable @keyup.enter="handleQuery" />
          </el-form-item>
          <el-form-item label="状态" prop="status">
            <el-select v-model="queryParams.status" placeholder="全部" clearable>
              <el-option v-for="dict in sys_normal_disable" :key="dict.value" :label="dict.label" :value="dict.value" />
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
            <span class="panel-kicker">Promotion Channels</span>
            <h3>推广渠道</h3>
            <p>
              每个渠道一个编码，推广链接形如 <code>{{ portalBase }}/office?ref=编码</code>，任何门户页面后面加
              <code>?ref=编码</code> 都能统计。之后的点击和咨询都会记到这个渠道（30 天内有效）。
            </p>
          </div>
          <div class="toolbar-actions">
            <el-button v-hasPermi="['portal:promoChannel:add']" type="primary" plain icon="Plus" @click="handleAdd">新增</el-button>
            <el-button
              v-hasPermi="['portal:promoChannel:edit']"
              type="success"
              plain
              icon="Edit"
              :disabled="single"
              @click="handleUpdate()"
            >
              修改
            </el-button>
            <el-button
              v-hasPermi="['portal:promoChannel:remove']"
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

      <el-table v-loading="loading" border class="data-table" :data="channelList" @selection-change="handleSelectionChange">
        <el-table-column type="selection" width="55" align="center" />
        <el-table-column label="渠道" min-width="180">
          <template #default="scope">
            <div class="main-text">{{ scope.row.name }}</div>
            <div class="sub-text">编码 {{ scope.row.code }}</div>
          </template>
        </el-table-column>
        <el-table-column label="推广人" align="center" prop="owner" width="100" :show-overflow-tooltip="true" />
        <el-table-column label="访问" align="center" width="90">
          <template #default="scope">
            <div>{{ scope.row.visitCount ?? 0 }}</div>
            <div class="sub-text">{{ scope.row.visitorCount ?? 0 }} 人</div>
          </template>
        </el-table-column>
        <el-table-column label="点击产品" align="center" prop="clickCount" width="90" />
        <el-table-column label="咨询线索" align="center" width="90">
          <template #default="scope">
            <el-link v-if="scope.row.leadCount" type="primary" @click="openLeads(scope.row)">{{ scope.row.leadCount }}</el-link>
            <span v-else>0</span>
          </template>
        </el-table-column>
        <el-table-column label="成交" align="center" prop="dealCount" width="70" />
        <el-table-column label="状态" align="center" prop="status" width="80">
          <template #default="scope">
            <dict-tag :options="sys_normal_disable" :value="scope.row.status" />
          </template>
        </el-table-column>
        <el-table-column label="操作" align="center" width="140" class-name="small-padding fixed-width">
          <template #default="scope">
            <el-tooltip content="复制门户推广链接" placement="top">
              <el-button link type="primary" icon="DocumentCopy" @click="copyLink(scope.row)"></el-button>
            </el-tooltip>
            <el-tooltip v-if="platformBase" content="复制 AI 平台推广链接" placement="top">
              <el-button link type="primary" icon="Promotion" @click="copyLink(scope.row, platformBase)"></el-button>
            </el-tooltip>
            <el-tooltip content="修改" placement="top">
              <el-button
                v-hasPermi="['portal:promoChannel:edit']"
                link
                type="primary"
                icon="Edit"
                @click="handleUpdate(scope.row)"
              ></el-button>
            </el-tooltip>
            <el-tooltip content="删除" placement="top">
              <el-button
                v-hasPermi="['portal:promoChannel:remove']"
                link
                type="primary"
                icon="Delete"
                @click="handleDelete(scope.row)"
              ></el-button>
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

    <el-dialog v-model="dialog.visible" :title="dialog.title" width="600px" append-to-body destroy-on-close @closed="reset">
      <el-form ref="channelFormRef" :model="form" :rules="rules" label-width="96px">
        <el-form-item label="渠道编码" prop="code">
          <el-input v-model="form.code" maxlength="32" placeholder="如 park-a、zhang-san，出现在推广链接里" />
        </el-form-item>
        <el-form-item label="渠道名称" prop="name">
          <el-input v-model="form.name" maxlength="100" placeholder="如：某园区招商部、某公众号" />
        </el-form-item>
        <el-form-item label="推广人" prop="owner">
          <el-input v-model="form.owner" maxlength="50" />
        </el-form-item>
        <el-form-item label="联系方式" prop="contact">
          <el-input v-model="form.contact" maxlength="50" />
        </el-form-item>
        <el-form-item label="状态">
          <el-radio-group v-model="form.status">
            <el-radio v-for="dict in sys_normal_disable" :key="dict.value" :value="dict.value">{{ dict.label }}</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="备注" prop="remark">
          <el-input v-model="form.remark" type="textarea" :rows="2" maxlength="500" placeholder="如：分成约定" />
        </el-form-item>
        <el-form-item v-if="form.code" label="推广链接">
          <div>
            <code class="link-preview">{{ linkOf(form.code) }}</code>
            <code v-if="platformBase" class="link-preview link-preview--block">{{ linkOf(form.code, platformBase) }}</code>
          </div>
        </el-form-item>
      </el-form>
      <template #footer>
        <div class="dialog-footer">
          <el-button type="primary" @click="submitForm">确 定</el-button>
          <el-button @click="closeDialog">取 消</el-button>
        </div>
      </template>
    </el-dialog>
  </div>
</template>

<script setup name="PortalPromoChannel" lang="ts">
import {
  addPortalPromoChannel,
  delPortalPromoChannel,
  getPortalPromoChannel,
  listPortalPromoChannel,
  updatePortalPromoChannel
} from '@/api/portal/promoChannel';
import type {
  PortalPromoChannelForm,
  PortalPromoChannelQuery,
  PortalPromoChannelVO
} from '@/api/portal/promoChannel/types';
import { useLoading } from '@/hooks/async/useLoading';
import { useFormDialog } from '@/hooks/dialog/useFormDialog';
import { useSearchReset } from '@/hooks/form/useSearchReset';
import { useSearchToggle } from '@/hooks/form/useSearchToggle';
import { useTableSelection } from '@/hooks/table/useTableSelection';
import modal from '@/plugins/modal';
import { useDict } from '@/utils/dict';

const { sys_normal_disable } = toRefs<any>(useDict('sys_normal_disable'));

const router = useRouter();
const channelList = ref<PortalPromoChannelVO[]>([]);
const total = ref(0);
const { loading, withLoading } = useLoading(true);
const { showSearch } = useSearchToggle();
const queryFormRef = ref<ElFormInstance>();
const channelFormRef = ref<ElFormInstance>();

/**
 * 门户地址：运营后台是 xxx-ops.域名，门户是 xxx.域名（park-ops → park，edu-ops → edu）
 */
const portalBase = `${location.protocol}//${location.host.replace(/^([^.]+)-ops\./, '$1.')}`;
/**
 * 独立 AI 平台地址（与园区版共用后端，渠道和线索一起统计）：只有园区版构建时由部署脚本传入
 */
const platformBase = (import.meta.env.VITE_APP_PLATFORM_URL as string | undefined) || '';
const linkOf = (code: string, base = portalBase) => `${base}/office?ref=${encodeURIComponent(code)}`;

const initFormData: PortalPromoChannelForm = {
  channelId: undefined,
  code: '',
  name: '',
  owner: '',
  contact: '',
  status: '0',
  remark: ''
};

const data = reactive<PageData<PortalPromoChannelForm, PortalPromoChannelQuery>>({
  form: { ...initFormData },
  queryParams: {
    pageNum: 1,
    pageSize: 10,
    code: '',
    name: '',
    owner: '',
    status: ''
  },
  rules: {
    code: [
      { required: true, message: '渠道编码不能为空', trigger: 'blur' },
      { pattern: /^[A-Za-z0-9_-]{2,32}$/, message: '2-32 位字母、数字、短横线或下划线', trigger: 'blur' }
    ],
    name: [{ required: true, message: '渠道名称不能为空', trigger: 'blur' }]
  }
});

const { queryParams, form, rules } = toRefs(data);
const { ids, single, multiple, handleSelectionChange } = useTableSelection<PortalPromoChannelVO>(item => item.channelId);
const {
  dialog,
  resetForm: reset,
  openDialog,
  showDialog,
  closeDialog
} = useFormDialog({
  form,
  formRef: channelFormRef,
  initialFormData: initFormData
});

/** 查询渠道列表 */
const getList = async () => {
  await withLoading(async () => {
    const res = await listPortalPromoChannel(queryParams.value);
    channelList.value = res.data?.rows;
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

/** 复制推广链接 */
const copyLink = async (row: PortalPromoChannelVO, base = portalBase) => {
  const link = linkOf(row.code, base);
  try {
    await navigator.clipboard.writeText(link);
    modal.msgSuccess('已复制：' + link);
  } catch {
    modal.alert('浏览器不允许自动复制，请手动复制推广链接：' + link);
  }
};

/** 查看这个渠道带来的线索 */
const openLeads = (row: PortalPromoChannelVO) => {
  router.push({ path: '/office/officeLead', query: { refCode: row.code } });
};

/** 新增 */
const handleAdd = () => {
  openDialog('新增推广渠道');
};

/** 修改 */
const handleUpdate = async (row?: Partial<PortalPromoChannelVO>) => {
  reset();
  const channelId = row?.channelId || ids.value[0];
  const { data } = await getPortalPromoChannel(channelId);
  Object.assign(form.value, data);
  showDialog('修改推广渠道');
};

/** 提交 */
const submitForm = () => {
  channelFormRef.value?.validate(async (valid: boolean) => {
    if (!valid) {
      return;
    }
    form.value.channelId ? await updatePortalPromoChannel(form.value) : await addPortalPromoChannel(form.value);
    modal.msgSuccess('操作成功');
    closeDialog();
    await getList();
  });
};

/** 删除 */
const handleDelete = async (row?: Partial<PortalPromoChannelVO>) => {
  const channelIds = row?.channelId || ids.value;
  await modal.confirm('是否确认删除选中的渠道？已有的访问记录和线索保留，但该编码的推广链接不再统计。');
  await delPortalPromoChannel(channelIds);
  await getList();
  modal.msgSuccess('删除成功');
};

onMounted(() => {
  getList();
});
</script>

<style lang="scss" scoped>
@use '@/assets/styles/components/page-shell' as pageShell;

@include pageShell.table-crud-page;

.main-text {
  font-weight: 600;
}

.sub-text {
  font-size: 12px;
  color: var(--el-text-color-secondary);
}

.link-preview {
  word-break: break-all;
  font-size: 12px;
}

.link-preview--block {
  display: block;
  margin-top: 4px;
}
</style>
