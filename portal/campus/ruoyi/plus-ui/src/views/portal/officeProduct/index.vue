<template>
  <div class="p-2 app-container portal-office-product-page">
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
          <el-form-item label="厂商" prop="vendor">
            <el-input v-model="queryParams.vendor" placeholder="请输入厂商" clearable @keyup.enter="handleQuery" />
          </el-form-item>
          <el-form-item label="分类" prop="category">
            <el-select v-model="queryParams.category" placeholder="全部" clearable>
              <el-option v-for="dict in portal_office_category" :key="dict.value" :label="dict.label" :value="dict.value" />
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
            <span class="panel-kicker">AI Office Products</span>
            <h3>AI 办公产品</h3>
            <p>共 {{ total }} 个产品。门户「了解产品」按钮会先记录点击，再跳转到渠道推广链接（没填时用官网地址）。</p>
          </div>
          <div class="toolbar-actions">
            <el-button v-hasPermi="['portal:officeProduct:add']" type="primary" plain icon="Plus" @click="handleAdd">新增</el-button>
            <el-button
              v-hasPermi="['portal:officeProduct:edit']"
              type="success"
              plain
              icon="Edit"
              :disabled="single"
              @click="handleUpdate()"
            >
              修改
            </el-button>
            <el-button
              v-hasPermi="['portal:officeProduct:remove']"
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

      <el-table v-loading="loading" border class="data-table" :data="productList" @selection-change="handleSelectionChange">
        <el-table-column type="selection" width="55" align="center" />
        <el-table-column label="产品" min-width="220">
          <template #default="scope">
            <div class="main-text">{{ scope.row.name }}</div>
            <div class="sub-text">{{ scope.row.slogan || '-' }}</div>
          </template>
        </el-table-column>
        <el-table-column label="厂商" align="center" prop="vendor" width="100" />
        <el-table-column label="分类" align="center" prop="category" width="100">
          <template #default="scope">
            <dict-tag :options="portal_office_category" :value="scope.row.category" />
          </template>
        </el-table-column>
        <el-table-column label="跳转链接" align="center" width="110">
          <template #default="scope">
            <el-tag v-if="scope.row.promoUrl" type="success">渠道链接</el-tag>
            <el-tag v-else-if="scope.row.officialUrl" type="info">官网</el-tag>
            <span v-else class="sub-text">未配置</span>
          </template>
        </el-table-column>
        <el-table-column label="试用" align="center" prop="trialEnabled" width="70">
          <template #default="scope">
            <dict-tag :options="sys_yes_no" :value="scope.row.trialEnabled" />
          </template>
        </el-table-column>
        <el-table-column label="点击" align="center" prop="clickCount" width="70" />
        <el-table-column label="线索" align="center" prop="leadCount" width="70" />
        <el-table-column label="排序" align="center" prop="sort" width="70" />
        <el-table-column label="状态" align="center" prop="status" width="80">
          <template #default="scope">
            <dict-tag :options="portal_publish_status" :value="scope.row.status" />
          </template>
        </el-table-column>
        <el-table-column label="操作" align="center" width="110" class-name="small-padding fixed-width">
          <template #default="scope">
            <el-tooltip content="修改" placement="top">
              <el-button
                v-hasPermi="['portal:officeProduct:edit']"
                link
                type="primary"
                icon="Edit"
                @click="handleUpdate(scope.row)"
              ></el-button>
            </el-tooltip>
            <el-tooltip content="删除" placement="top">
              <el-button
                v-hasPermi="['portal:officeProduct:remove']"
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

    <el-dialog v-model="dialog.visible" :title="dialog.title" width="900px" append-to-body destroy-on-close @closed="reset">
      <el-form ref="productFormRef" :model="form" :rules="rules" label-width="96px">
        <el-row :gutter="16">
          <el-col :span="12">
            <el-form-item label="产品名称" prop="name">
              <el-input v-model="form.name" placeholder="如：千问办公" maxlength="100" />
            </el-form-item>
          </el-col>
          <el-col :span="6">
            <el-form-item label="厂商" prop="vendor">
              <el-input v-model="form.vendor" placeholder="如：阿里巴巴" maxlength="50" />
            </el-form-item>
          </el-col>
          <el-col :span="6">
            <el-form-item label="分类" prop="category">
              <el-select v-model="form.category" placeholder="请选择">
                <el-option v-for="dict in portal_office_category" :key="dict.value" :label="dict.label" :value="dict.value" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="一句话介绍" prop="slogan">
              <el-input v-model="form.slogan" maxlength="200" placeholder="显示在产品卡片上" />
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="产品介绍" prop="description">
              <el-input v-model="form.description" type="textarea" :rows="3" maxlength="2000" show-word-limit />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="核心能力" prop="highlights">
              <el-input v-model="form.highlights" type="textarea" :rows="4" maxlength="2000" placeholder="一行一条" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="典型场景" prop="scenarios">
              <el-input v-model="form.scenarios" type="textarea" :rows="4" maxlength="2000" placeholder="一行一条" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="适合谁用" prop="audience">
              <el-input v-model="form.audience" maxlength="500" placeholder="如：园区企业、电商商家" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="价格说明" prop="priceNote">
              <el-input v-model="form.priceNote" maxlength="500" placeholder="没有授权报价前写「以厂商官方报价为准」" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="官网地址" prop="officialUrl">
              <el-input v-model="form.officialUrl" maxlength="500" placeholder="https://" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="渠道链接" prop="promoUrl">
              <el-input v-model="form.promoUrl" maxlength="500" placeholder="厂商给的带渠道编号的链接，优先于官网" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="标签" prop="tags">
              <el-input v-model="form.tags" placeholder="多个用英文逗号分隔" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="可申请试用">
              <el-radio-group v-model="form.trialEnabled">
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
            <el-form-item label="备注" prop="remark">
              <el-input v-model="form.remark" placeholder="仅后台可见，如授权状态、对接人" />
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

<script setup name="PortalOfficeProduct" lang="ts">
import {
  addPortalOfficeProduct,
  delPortalOfficeProduct,
  getPortalOfficeProduct,
  listPortalOfficeProduct,
  updatePortalOfficeProduct
} from '@/api/portal/officeProduct';
import type {
  PortalOfficeProductForm,
  PortalOfficeProductQuery,
  PortalOfficeProductVO
} from '@/api/portal/officeProduct/types';
import { useLoading } from '@/hooks/async/useLoading';
import { useFormDialog } from '@/hooks/dialog/useFormDialog';
import { useSearchReset } from '@/hooks/form/useSearchReset';
import { useSearchToggle } from '@/hooks/form/useSearchToggle';
import { useTableSelection } from '@/hooks/table/useTableSelection';
import modal from '@/plugins/modal';
import { useDict } from '@/utils/dict';

const { portal_office_category, portal_publish_status, sys_yes_no } = toRefs<any>(
  useDict('portal_office_category', 'portal_publish_status', 'sys_yes_no')
);

const productList = ref<PortalOfficeProductVO[]>([]);
const total = ref(0);
const { loading, withLoading } = useLoading(true);
const { showSearch } = useSearchToggle();
const queryFormRef = ref<ElFormInstance>();
const productFormRef = ref<ElFormInstance>();

const initFormData: PortalOfficeProductForm = {
  productId: undefined,
  name: '',
  vendor: '',
  category: '1',
  slogan: '',
  description: '',
  highlights: '',
  scenarios: '',
  audience: '',
  priceNote: '以厂商官方报价为准',
  trialEnabled: 'Y',
  officialUrl: '',
  promoUrl: '',
  tags: '',
  isRecommend: 'N',
  sort: 0,
  status: '0',
  remark: ''
};

const urlRule = { pattern: /^https?:\/\/\S+$/, message: '要以 http:// 或 https:// 开头', trigger: 'blur' };

const data = reactive<PageData<PortalOfficeProductForm, PortalOfficeProductQuery>>({
  form: { ...initFormData },
  queryParams: {
    pageNum: 1,
    pageSize: 10,
    name: '',
    vendor: '',
    category: '',
    status: ''
  },
  rules: {
    name: [{ required: true, message: '产品名称不能为空', trigger: 'blur' }],
    officialUrl: [urlRule],
    promoUrl: [urlRule]
  }
});

const { queryParams, form, rules } = toRefs(data);
const { ids, single, multiple, handleSelectionChange } = useTableSelection<PortalOfficeProductVO>(item => item.productId);
const {
  dialog,
  resetForm: reset,
  openDialog,
  showDialog,
  closeDialog
} = useFormDialog({
  form,
  formRef: productFormRef,
  initialFormData: initFormData
});

/** 查询产品列表 */
const getList = async () => {
  await withLoading(async () => {
    const res = await listPortalOfficeProduct(queryParams.value);
    productList.value = res.data?.rows;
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
  openDialog('新增 AI 办公产品');
};

/** 修改 */
const handleUpdate = async (row?: Partial<PortalOfficeProductVO>) => {
  reset();
  const productId = row?.productId || ids.value[0];
  const { data } = await getPortalOfficeProduct(productId);
  Object.assign(form.value, data);
  showDialog('修改 AI 办公产品');
};

/** 提交 */
const submitForm = () => {
  productFormRef.value?.validate(async (valid: boolean) => {
    if (!valid) {
      return;
    }
    form.value.productId ? await updatePortalOfficeProduct(form.value) : await addPortalOfficeProduct(form.value);
    modal.msgSuccess('操作成功');
    closeDialog();
    await getList();
  });
};

/** 删除 */
const handleDelete = async (row?: Partial<PortalOfficeProductVO>) => {
  const productIds = row?.productId || ids.value;
  await modal.confirm('是否确认删除选中的产品？已有的咨询线索会保留。');
  await delPortalOfficeProduct(productIds);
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
</style>
