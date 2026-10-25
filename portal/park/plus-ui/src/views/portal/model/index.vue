<template>
  <div class="p-2 app-container portal-model-page">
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
          <el-form-item label="模型标识" prop="modelName">
            <el-input v-model="queryParams.modelName" placeholder="请输入模型标识" clearable @keyup.enter="handleQuery" />
          </el-form-item>
          <el-form-item label="厂商" prop="vendor">
            <el-input v-model="queryParams.vendor" placeholder="请输入厂商" clearable @keyup.enter="handleQuery" />
          </el-form-item>
          <el-form-item label="类型" prop="modelType">
            <el-select v-model="queryParams.modelType" placeholder="全部" clearable>
              <el-option v-for="dict in portal_model_type" :key="dict.value" :label="dict.label" :value="dict.value" />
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
            <span class="panel-kicker">Model Marketplace</span>
            <h3>模型列表</h3>
            <p>共 {{ total }} 个模型。可以手工录入，也可以从 new-api 一键同步。</p>
          </div>
          <div class="toolbar-actions">
            <el-button v-hasPermi="['portal:model:add']" type="primary" plain icon="Plus" @click="handleAdd">新增</el-button>
            <el-button
              v-hasPermi="['portal:model:edit']"
              type="success"
              plain
              icon="Edit"
              :disabled="single"
              @click="handleUpdate()"
            >
              修改
            </el-button>
            <el-button
              v-hasPermi="['portal:model:remove']"
              type="danger"
              plain
              icon="Delete"
              :disabled="multiple"
              @click="handleDelete()"
            >
              删除
            </el-button>
            <el-button v-hasPermi="['portal:model:sync']" type="warning" plain icon="Refresh" :loading="syncing" @click="handleSync">
              同步 new-api
            </el-button>
            <right-toolbar v-model:show-search="showSearch" :search="false" @query-table="getList"></right-toolbar>
          </div>
        </div>
      </template>

      <el-table v-loading="loading" border class="data-table" :data="modelList" @selection-change="handleSelectionChange">
        <el-table-column type="selection" width="55" align="center" />
        <el-table-column label="模型" min-width="220">
          <template #default="scope">
            <div class="model-name">{{ scope.row.displayName || scope.row.modelName }}</div>
            <div class="model-id">{{ scope.row.modelName }}</div>
          </template>
        </el-table-column>
        <el-table-column label="厂商" align="center" prop="vendor" width="110" />
        <el-table-column label="类型" align="center" prop="modelType" width="90">
          <template #default="scope">
            <dict-tag :options="portal_model_type" :value="scope.row.modelType" />
          </template>
        </el-table-column>
        <el-table-column label="价格" align="center" min-width="170">
          <template #default="scope">
            <template v-if="scope.row.inputPrice != null">
              <div>输入 {{ scope.row.inputPrice }} / 输出 {{ scope.row.outputPrice ?? '-' }}</div>
              <div class="model-id">{{ scope.row.priceUnit }}</div>
            </template>
            <span v-else class="model-id">{{ scope.row.priceNote || '未设置' }}</span>
          </template>
        </el-table-column>
        <el-table-column label="推荐" align="center" prop="isRecommend" width="80">
          <template #default="scope">
            <dict-tag :options="sys_yes_no" :value="scope.row.isRecommend" />
          </template>
        </el-table-column>
        <el-table-column label="来源" align="center" prop="source" width="110">
          <template #default="scope">
            <dict-tag :options="portal_model_source" :value="scope.row.source" />
          </template>
        </el-table-column>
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
                v-hasPermi="['portal:model:edit']"
                link
                type="primary"
                icon="Edit"
                @click="handleUpdate(scope.row)"
              ></el-button>
            </el-tooltip>
            <el-tooltip content="删除" placement="top">
              <el-button
                v-hasPermi="['portal:model:remove']"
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
      <el-form ref="modelFormRef" :model="form" :rules="rules" label-width="96px">
        <el-row :gutter="16">
          <el-col :span="12">
            <el-form-item label="模型标识" prop="modelName">
              <el-input v-model="form.modelName" placeholder="调用接口时的 model 参数" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="展示名称" prop="displayName">
              <el-input v-model="form.displayName" placeholder="门户上显示的名称" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="厂商" prop="vendor">
              <el-input v-model="form.vendor" placeholder="如：DeepSeek、阿里云" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="类型" prop="modelType">
              <el-select v-model="form.modelType" placeholder="请选择">
                <el-option v-for="dict in portal_model_type" :key="dict.value" :label="dict.label" :value="dict.value" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="上下文长度" prop="contextLength">
              <el-input v-model="form.contextLength" placeholder="如：128K" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="标签" prop="tags">
              <el-input v-model="form.tags" placeholder="多个用英文逗号分隔" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="输入价格" prop="inputPrice">
              <el-input-number v-model="form.inputPrice" :min="0" :precision="4" controls-position="right" style="width: 100%" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="输出价格" prop="outputPrice">
              <el-input-number v-model="form.outputPrice" :min="0" :precision="4" controls-position="right" style="width: 100%" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="计价单位" prop="priceUnit">
              <el-input v-model="form.priceUnit" placeholder="如：元/百万tokens" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="价格说明" prop="priceNote">
              <el-input v-model="form.priceNote" placeholder="如：限时7折、以控制台为准" />
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="图标地址" prop="icon">
              <el-input v-model="form.icon" placeholder="图片地址，可不填" />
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

<script setup name="PortalModel" lang="ts">
import {
  addPortalModel,
  delPortalModel,
  getPortalModel,
  listPortalModel,
  syncPortalModelFromNewApi,
  updatePortalModel
} from '@/api/portal/model';
import type { PortalModelForm, PortalModelQuery, PortalModelVO } from '@/api/portal/model/types';
import { useLoading } from '@/hooks/async/useLoading';
import { useFormDialog } from '@/hooks/dialog/useFormDialog';
import { useSearchReset } from '@/hooks/form/useSearchReset';
import { useSearchToggle } from '@/hooks/form/useSearchToggle';
import { useTableSelection } from '@/hooks/table/useTableSelection';
import modal from '@/plugins/modal';
import { useDict } from '@/utils/dict';

const { portal_model_type, portal_publish_status, portal_model_source, sys_yes_no } = toRefs<any>(
  useDict('portal_model_type', 'portal_publish_status', 'portal_model_source', 'sys_yes_no')
);

const modelList = ref<PortalModelVO[]>([]);
const total = ref(0);
const syncing = ref(false);
const { loading, withLoading } = useLoading(true);
const { showSearch } = useSearchToggle();
const queryFormRef = ref<ElFormInstance>();
const modelFormRef = ref<ElFormInstance>();

const initFormData: PortalModelForm = {
  modelId: undefined,
  modelName: '',
  displayName: '',
  vendor: '',
  modelType: '1',
  tags: '',
  contextLength: '',
  description: '',
  inputPrice: undefined,
  outputPrice: undefined,
  priceUnit: '元/百万tokens',
  priceNote: '',
  icon: '',
  isRecommend: 'N',
  sort: 0,
  source: '1',
  status: '0',
  remark: ''
};

const data = reactive<PageData<PortalModelForm, PortalModelQuery>>({
  form: { ...initFormData },
  queryParams: {
    pageNum: 1,
    pageSize: 10,
    modelName: '',
    vendor: '',
    modelType: '',
    status: ''
  },
  rules: {
    modelName: [{ required: true, message: '模型标识不能为空', trigger: 'blur' }],
    modelType: [{ required: true, message: '请选择模型类型', trigger: 'change' }]
  }
});

const { queryParams, form, rules } = toRefs(data);
const { ids, single, multiple, handleSelectionChange } = useTableSelection<PortalModelVO>(item => item.modelId);
const {
  dialog,
  resetForm: reset,
  openDialog,
  showDialog,
  closeDialog
} = useFormDialog({
  form,
  formRef: modelFormRef,
  initialFormData: initFormData
});

/** 查询模型列表 */
const getList = async () => {
  await withLoading(async () => {
    const res = await listPortalModel(queryParams.value);
    modelList.value = res.data?.rows;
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
  openDialog('新增模型');
};

/** 修改 */
const handleUpdate = async (row?: Partial<PortalModelVO>) => {
  reset();
  const modelId = row?.modelId || ids.value[0];
  const { data } = await getPortalModel(modelId);
  Object.assign(form.value, data);
  showDialog('修改模型');
};

/** 提交 */
const submitForm = () => {
  modelFormRef.value?.validate(async (valid: boolean) => {
    if (!valid) {
      return;
    }
    form.value.modelId ? await updatePortalModel(form.value) : await addPortalModel(form.value);
    modal.msgSuccess('操作成功');
    closeDialog();
    await getList();
  });
};

/** 删除 */
const handleDelete = async (row?: Partial<PortalModelVO>) => {
  const modelIds = row?.modelId || ids.value;
  await modal.confirm('是否确认删除选中的模型？');
  await delPortalModel(modelIds);
  await getList();
  modal.msgSuccess('删除成功');
};

/** 从 new-api 同步 */
const handleSync = async () => {
  await modal.confirm('将读取 new-api 的模型定价列表：新模型自动上架，已有模型更新价格。确定同步吗？');
  syncing.value = true;
  try {
    const res: any = await syncPortalModelFromNewApi();
    modal.msgSuccess(res?.msg || '同步完成');
    await getList();
  } finally {
    syncing.value = false;
  }
};

onMounted(() => {
  getList();
});
</script>

<style lang="scss" scoped>
@use '@/assets/styles/components/page-shell' as pageShell;

@include pageShell.table-crud-page;

.model-name {
  font-weight: 600;
  color: var(--el-text-color-primary);
}

.model-id {
  font-size: 12px;
  color: var(--el-text-color-secondary);
}
</style>
