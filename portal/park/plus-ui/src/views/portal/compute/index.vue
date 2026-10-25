<template>
  <div class="p-2 app-container portal-compute-page">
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
          <el-form-item label="产品名称" prop="name">
            <el-input v-model="queryParams.name" placeholder="请输入产品名称" clearable @keyup.enter="handleQuery" />
          </el-form-item>
          <el-form-item label="GPU型号" prop="gpuModel">
            <el-input v-model="queryParams.gpuModel" placeholder="请输入型号" clearable @keyup.enter="handleQuery" />
          </el-form-item>
          <el-form-item label="部署方式" prop="deployType">
            <el-select v-model="queryParams.deployType" placeholder="全部" clearable>
              <el-option v-for="dict in portal_deploy_type" :key="dict.value" :label="dict.label" :value="dict.value" />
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
            <span class="panel-kicker">Compute Resources</span>
            <h3>算力资源列表</h3>
            <p>共 {{ total }} 个规格。价格不填时，门户显示「咨询报价」。</p>
          </div>
          <div class="toolbar-actions">
            <el-button v-hasPermi="['portal:compute:add']" type="primary" plain icon="Plus" @click="handleAdd">新增</el-button>
            <el-button
              v-hasPermi="['portal:compute:edit']"
              type="success"
              plain
              icon="Edit"
              :disabled="single"
              @click="handleUpdate()"
            >
              修改
            </el-button>
            <el-button
              v-hasPermi="['portal:compute:remove']"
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

      <el-table v-loading="loading" border class="data-table" :data="computeList" @selection-change="handleSelectionChange">
        <el-table-column type="selection" width="55" align="center" />
        <el-table-column label="产品名称" prop="name" min-width="180" :show-overflow-tooltip="true" />
        <el-table-column label="GPU" min-width="170">
          <template #default="scope">
            <div>{{ scope.row.gpuModel || '-' }} × {{ scope.row.gpuCount ?? '-' }}</div>
            <div class="sub-text">显存 {{ scope.row.gpuMemory || '-' }}</div>
          </template>
        </el-table-column>
        <el-table-column label="配置" min-width="190">
          <template #default="scope">
            <div class="sub-text">CPU {{ scope.row.cpu || '-' }} / 内存 {{ scope.row.memory || '-' }}</div>
            <div class="sub-text">存储 {{ scope.row.storage || '-' }}</div>
          </template>
        </el-table-column>
        <el-table-column label="部署方式" align="center" prop="deployType" width="90">
          <template #default="scope">
            <dict-tag :options="portal_deploy_type" :value="scope.row.deployType" />
          </template>
        </el-table-column>
        <el-table-column label="国产" align="center" prop="isDomestic" width="70">
          <template #default="scope">
            <dict-tag :options="sys_yes_no" :value="scope.row.isDomestic" />
          </template>
        </el-table-column>
        <el-table-column label="价格" align="center" width="130">
          <template #default="scope">
            <span v-if="scope.row.price != null">{{ scope.row.price }} {{ scope.row.priceUnit }}</span>
            <span v-else class="sub-text">咨询报价</span>
          </template>
        </el-table-column>
        <el-table-column label="库存" align="center" prop="stockStatus" width="80">
          <template #default="scope">
            <dict-tag :options="portal_stock_status" :value="scope.row.stockStatus" />
          </template>
        </el-table-column>
        <el-table-column label="状态" align="center" prop="status" width="80">
          <template #default="scope">
            <dict-tag :options="portal_publish_status" :value="scope.row.status" />
          </template>
        </el-table-column>
        <el-table-column label="操作" align="center" width="110" class-name="small-padding fixed-width">
          <template #default="scope">
            <el-tooltip content="修改" placement="top">
              <el-button
                v-hasPermi="['portal:compute:edit']"
                link
                type="primary"
                icon="Edit"
                @click="handleUpdate(scope.row)"
              ></el-button>
            </el-tooltip>
            <el-tooltip content="删除" placement="top">
              <el-button
                v-hasPermi="['portal:compute:remove']"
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

    <el-dialog v-model="dialog.visible" :title="dialog.title" width="860px" append-to-body destroy-on-close @closed="reset">
      <el-form ref="computeFormRef" :model="form" :rules="rules" label-width="96px">
        <el-row :gutter="16">
          <el-col :span="24">
            <el-form-item label="产品名称" prop="name">
              <el-input v-model="form.name" placeholder="如：A100 80G · 8卡裸金属" maxlength="100" />
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="GPU型号" prop="gpuModel">
              <el-input v-model="form.gpuModel" placeholder="如：NVIDIA A100" />
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="卡数" prop="gpuCount">
              <el-input-number v-model="form.gpuCount" :min="1" controls-position="right" style="width: 100%" />
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="单卡显存" prop="gpuMemory">
              <el-input v-model="form.gpuMemory" placeholder="如：80GB" />
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="CPU" prop="cpu">
              <el-input v-model="form.cpu" placeholder="如：128 vCPU" />
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="内存" prop="memory">
              <el-input v-model="form.memory" placeholder="如：1024GB" />
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="存储" prop="storage">
              <el-input v-model="form.storage" placeholder="如：4TB NVMe" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="部署方式">
              <el-radio-group v-model="form.deployType">
                <el-radio v-for="dict in portal_deploy_type" :key="dict.value" :value="dict.value">{{ dict.label }}</el-radio>
              </el-radio-group>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="国产算力">
              <el-radio-group v-model="form.isDomestic">
                <el-radio v-for="dict in sys_yes_no" :key="dict.value" :value="dict.value">{{ dict.label }}</el-radio>
              </el-radio-group>
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="参考价格" prop="price">
              <el-input-number v-model="form.price" :min="0" :precision="2" controls-position="right" style="width: 100%" />
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="计价单位" prop="priceUnit">
              <el-input v-model="form.priceUnit" placeholder="如：元/月" />
            </el-form-item>
          </el-col>
          <el-col :span="8">
            <el-form-item label="最短租期" prop="minTerm">
              <el-input v-model="form.minTerm" placeholder="如：1个月" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="库存状态">
              <el-radio-group v-model="form.stockStatus">
                <el-radio v-for="dict in portal_stock_status" :key="dict.value" :value="dict.value">{{ dict.label }}</el-radio>
              </el-radio-group>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="标签" prop="tags">
              <el-input v-model="form.tags" placeholder="多个用英文逗号分隔" />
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

<script setup name="PortalCompute" lang="ts">
import {
  addPortalCompute,
  delPortalCompute,
  getPortalCompute,
  listPortalCompute,
  updatePortalCompute
} from '@/api/portal/compute';
import type { PortalComputeForm, PortalComputeQuery, PortalComputeVO } from '@/api/portal/compute/types';
import { useLoading } from '@/hooks/async/useLoading';
import { useFormDialog } from '@/hooks/dialog/useFormDialog';
import { useSearchReset } from '@/hooks/form/useSearchReset';
import { useSearchToggle } from '@/hooks/form/useSearchToggle';
import { useTableSelection } from '@/hooks/table/useTableSelection';
import modal from '@/plugins/modal';
import { useDict } from '@/utils/dict';

const { portal_deploy_type, portal_stock_status, portal_publish_status, sys_yes_no } = toRefs<any>(
  useDict('portal_deploy_type', 'portal_stock_status', 'portal_publish_status', 'sys_yes_no')
);

const computeList = ref<PortalComputeVO[]>([]);
const total = ref(0);
const { loading, withLoading } = useLoading(true);
const { showSearch } = useSearchToggle();
const queryFormRef = ref<ElFormInstance>();
const computeFormRef = ref<ElFormInstance>();

const initFormData: PortalComputeForm = {
  computeId: undefined,
  name: '',
  gpuModel: '',
  gpuCount: 8,
  gpuMemory: '',
  cpu: '',
  memory: '',
  storage: '',
  deployType: '1',
  isDomestic: 'N',
  price: undefined,
  priceUnit: '元/月',
  minTerm: '1个月',
  stockStatus: '0',
  tags: '',
  description: '',
  isRecommend: 'N',
  sort: 0,
  status: '0',
  remark: ''
};

const data = reactive<PageData<PortalComputeForm, PortalComputeQuery>>({
  form: { ...initFormData },
  queryParams: {
    pageNum: 1,
    pageSize: 10,
    name: '',
    gpuModel: '',
    deployType: '',
    status: ''
  },
  rules: {
    name: [{ required: true, message: '产品名称不能为空', trigger: 'blur' }]
  }
});

const { queryParams, form, rules } = toRefs(data);
const { ids, single, multiple, handleSelectionChange } = useTableSelection<PortalComputeVO>(item => item.computeId);
const {
  dialog,
  resetForm: reset,
  openDialog,
  showDialog,
  closeDialog
} = useFormDialog({
  form,
  formRef: computeFormRef,
  initialFormData: initFormData
});

/** 查询算力资源列表 */
const getList = async () => {
  await withLoading(async () => {
    const res = await listPortalCompute(queryParams.value);
    computeList.value = res.data?.rows;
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
  openDialog('新增算力资源');
};

/** 修改 */
const handleUpdate = async (row?: Partial<PortalComputeVO>) => {
  reset();
  const computeId = row?.computeId || ids.value[0];
  const { data } = await getPortalCompute(computeId);
  Object.assign(form.value, data);
  showDialog('修改算力资源');
};

/** 提交 */
const submitForm = () => {
  computeFormRef.value?.validate(async (valid: boolean) => {
    if (!valid) {
      return;
    }
    form.value.computeId ? await updatePortalCompute(form.value) : await addPortalCompute(form.value);
    modal.msgSuccess('操作成功');
    closeDialog();
    await getList();
  });
};

/** 删除 */
const handleDelete = async (row?: Partial<PortalComputeVO>) => {
  const computeIds = row?.computeId || ids.value;
  await modal.confirm('是否确认删除选中的算力资源？');
  await delPortalCompute(computeIds);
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

.sub-text {
  font-size: 12px;
  color: var(--el-text-color-secondary);
}
</style>
