<template>
  <div class="p-2 app-container portal-agent-page">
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
          <el-form-item label="名称" prop="name">
            <el-input v-model="queryParams.name" placeholder="请输入名称" clearable @keyup.enter="handleQuery" />
          </el-form-item>
          <el-form-item label="分类" prop="category">
            <el-select v-model="queryParams.category" placeholder="全部" clearable>
              <el-option v-for="dict in portal_agent_category" :key="dict.value" :label="dict.label" :value="dict.value" />
            </el-select>
          </el-form-item>
          <el-form-item label="状态" prop="status">
            <el-select v-model="queryParams.status" placeholder="全部" clearable>
              <el-option v-for="dict in portal_publish_status" :key="dict.value" :label="dict.label" :value="dict.value" />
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
            <span class="panel-kicker">Agent Square</span>
            <h3>智能体列表</h3>
            <p>共 {{ total }} 个智能体。在 Dify 发布应用后，把应用的访问地址填到「应用地址」里。</p>
          </div>
          <div class="toolbar-actions">
            <el-button v-hasPermi="['portal:agent:add']" type="primary" plain icon="Plus" @click="handleAdd">新增</el-button>
            <el-button
              v-hasPermi="['portal:agent:edit']"
              type="success"
              plain
              icon="Edit"
              :disabled="single"
              @click="handleUpdate()"
            >
              修改
            </el-button>
            <el-button
              v-hasPermi="['portal:agent:remove']"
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

      <el-table v-loading="loading" border class="data-table" :data="agentList" @selection-change="handleSelectionChange">
        <el-table-column type="selection" width="55" align="center" />
        <el-table-column label="图标" align="center" width="70">
          <template #default="scope">
            <el-image v-if="isUrl(scope.row.icon)" :src="scope.row.icon" class="agent-icon" fit="contain" />
            <span v-else class="agent-emoji">{{ scope.row.icon || '🤖' }}</span>
          </template>
        </el-table-column>
        <el-table-column label="名称" prop="name" min-width="150" :show-overflow-tooltip="true" />
        <el-table-column label="分类" align="center" prop="category" width="100">
          <template #default="scope">
            <dict-tag :options="portal_agent_category" :value="scope.row.category" />
          </template>
        </el-table-column>
        <el-table-column label="应用地址" align="center" width="100">
          <template #default="scope">
            <el-tooltip v-if="scope.row.appUrl" :content="scope.row.appUrl" placement="top">
              <el-tag type="success">已配置</el-tag>
            </el-tooltip>
            <el-tag v-else type="info">未配置</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="打开方式" align="center" prop="openMode" width="110">
          <template #default="scope">
            <dict-tag :options="portal_open_mode" :value="scope.row.openMode" />
          </template>
        </el-table-column>
        <el-table-column label="需登录" align="center" prop="needLogin" width="80">
          <template #default="scope">
            <dict-tag :options="sys_yes_no" :value="scope.row.needLogin" />
          </template>
        </el-table-column>
        <el-table-column label="推荐" align="center" prop="isRecommend" width="80">
          <template #default="scope">
            <dict-tag :options="sys_yes_no" :value="scope.row.isRecommend" />
          </template>
        </el-table-column>
        <el-table-column label="浏览量" align="center" prop="viewCount" width="80" />
        <el-table-column label="状态" align="center" prop="status" width="80">
          <template #default="scope">
            <dict-tag :options="portal_publish_status" :value="scope.row.status" />
          </template>
        </el-table-column>
        <el-table-column label="排序" align="center" prop="sort" width="70" />
        <el-table-column label="操作" align="center" width="110" class-name="small-padding fixed-width">
          <template #default="scope">
            <el-tooltip content="修改" placement="top">
              <el-button
                v-hasPermi="['portal:agent:edit']"
                link
                type="primary"
                icon="Edit"
                @click="handleUpdate(scope.row)"
              ></el-button>
            </el-tooltip>
            <el-tooltip content="删除" placement="top">
              <el-button
                v-hasPermi="['portal:agent:remove']"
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

    <el-dialog v-model="dialog.visible" :title="dialog.title" width="820px" append-to-body destroy-on-close @closed="reset">
      <el-form ref="agentFormRef" :model="form" :rules="rules" label-width="96px">
        <el-row :gutter="16">
          <el-col :span="12">
            <el-form-item label="名称" prop="name">
              <el-input v-model="form.name" placeholder="请输入名称" maxlength="100" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="分类" prop="category">
              <el-select v-model="form.category" placeholder="请选择">
                <el-option v-for="dict in portal_agent_category" :key="dict.value" :label="dict.label" :value="dict.value" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="图标" prop="icon">
              <el-input v-model="form.icon" placeholder="Emoji（如 💬）或图片地址" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="标签" prop="tags">
              <el-input v-model="form.tags" placeholder="多个用英文逗号分隔" />
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="应用地址" prop="appUrl">
              <el-input v-model="form.appUrl" placeholder="例如 http://localhost/chat/xxxxxxxx" />
              <div class="form-tip">在 Dify 打开应用 → 发布 → 访问 Web 应用，复制浏览器地址栏里的地址。不填时门户显示「即将上线」。</div>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="打开方式">
              <el-radio-group v-model="form.openMode">
                <el-radio v-for="dict in portal_open_mode" :key="dict.value" :value="dict.value">{{ dict.label }}</el-radio>
              </el-radio-group>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="需要登录">
              <el-radio-group v-model="form.needLogin">
                <el-radio v-for="dict in sys_yes_no" :key="dict.value" :value="dict.value">{{ dict.label }}</el-radio>
              </el-radio-group>
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="推荐">
              <el-radio-group v-model="form.isRecommend">
                <el-radio v-for="dict in sys_yes_no" :key="dict.value" :value="dict.value">{{ dict.label }}</el-radio>
              </el-radio-group>
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="状态">
              <el-radio-group v-model="form.status">
                <el-radio v-for="dict in portal_publish_status" :key="dict.value" :value="dict.value">
                  {{ dict.label }}
                </el-radio>
              </el-radio-group>
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="排序" prop="sort">
              <el-input-number v-model="form.sort" :min="0" controls-position="right" style="width: 100%" />
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="简介" prop="description">
              <el-input v-model="form.description" type="textarea" :rows="3" maxlength="1000" show-word-limit />
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="备注" prop="remark">
              <el-input v-model="form.remark" placeholder="仅后台可见" />
            </el-form-item>
          </el-col>
        </el-row>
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

<script setup name="PortalAgent" lang="ts">
import { addPortalAgent, delPortalAgent, getPortalAgent, listPortalAgent, updatePortalAgent } from '@/api/portal/agent';
import type { PortalAgentForm, PortalAgentQuery, PortalAgentVO } from '@/api/portal/agent/types';
import { useLoading } from '@/hooks/async/useLoading';
import { useFormDialog } from '@/hooks/dialog/useFormDialog';
import { useSearchReset } from '@/hooks/form/useSearchReset';
import { useSearchToggle } from '@/hooks/form/useSearchToggle';
import { useTableSelection } from '@/hooks/table/useTableSelection';
import modal from '@/plugins/modal';
import { useDict } from '@/utils/dict';

const { portal_agent_category, portal_publish_status, portal_open_mode, sys_yes_no } = toRefs<any>(
  useDict('portal_agent_category', 'portal_publish_status', 'portal_open_mode', 'sys_yes_no')
);

const agentList = ref<PortalAgentVO[]>([]);
const total = ref(0);
const { loading, withLoading } = useLoading(true);
const { showSearch } = useSearchToggle();
const queryFormRef = ref<ElFormInstance>();
const agentFormRef = ref<ElFormInstance>();

const isUrl = (value?: string) => !!value && /^(https?:)?\/\//.test(value);

const initFormData: PortalAgentForm = {
  agentId: undefined,
  name: '',
  category: '9',
  icon: '🤖',
  description: '',
  tags: '',
  appUrl: '',
  openMode: '1',
  needLogin: 'Y',
  isRecommend: 'N',
  sort: 0,
  status: '0',
  remark: ''
};

const data = reactive<PageData<PortalAgentForm, PortalAgentQuery>>({
  form: { ...initFormData },
  queryParams: {
    pageNum: 1,
    pageSize: 10,
    name: '',
    category: '',
    status: ''
  },
  rules: {
    name: [{ required: true, message: '名称不能为空', trigger: 'blur' }],
    category: [{ required: true, message: '请选择分类', trigger: 'change' }]
  }
});

const { queryParams, form, rules } = toRefs(data);
const { ids, single, multiple, handleSelectionChange } = useTableSelection<PortalAgentVO>(item => item.agentId);
const {
  dialog,
  resetForm: reset,
  openDialog,
  showDialog,
  closeDialog
} = useFormDialog({
  form,
  formRef: agentFormRef,
  initialFormData: initFormData
});

/** 查询智能体列表 */
const getList = async () => {
  await withLoading(async () => {
    const res = await listPortalAgent(queryParams.value);
    agentList.value = res.data?.rows;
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

/** 新增 */
const handleAdd = () => {
  openDialog('新增智能体');
};

/** 修改 */
const handleUpdate = async (row?: Partial<PortalAgentVO>) => {
  reset();
  const agentId = row?.agentId || ids.value[0];
  const { data } = await getPortalAgent(agentId);
  Object.assign(form.value, data);
  showDialog('修改智能体');
};

/** 提交 */
const submitForm = () => {
  agentFormRef.value?.validate(async (valid: boolean) => {
    if (!valid) {
      return;
    }
    form.value.agentId ? await updatePortalAgent(form.value) : await addPortalAgent(form.value);
    modal.msgSuccess('操作成功');
    closeDialog();
    await getList();
  });
};

/** 删除 */
const handleDelete = async (row?: Partial<PortalAgentVO>) => {
  const agentIds = row?.agentId || ids.value;
  await modal.confirm('是否确认删除选中的智能体？');
  await delPortalAgent(agentIds);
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

.agent-icon {
  width: 28px;
  height: 28px;
}

.agent-emoji {
  font-size: 24px;
  line-height: 1;
}

.form-tip {
  margin-top: 4px;
  font-size: 12px;
  line-height: 1.5;
  color: var(--el-text-color-secondary);
}
</style>
