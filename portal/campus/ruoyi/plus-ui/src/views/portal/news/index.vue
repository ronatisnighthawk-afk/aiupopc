<template>
  <div class="p-2 app-container portal-news-page">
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
          <el-form-item label="标题" prop="title">
            <el-input v-model="queryParams.title" placeholder="请输入标题" clearable @keyup.enter="handleQuery" />
          </el-form-item>
          <el-form-item label="分类" prop="category">
            <el-select v-model="queryParams.category" placeholder="全部" clearable>
              <el-option v-for="dict in portal_news_category" :key="dict.value" :label="dict.label" :value="dict.value" />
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
            <span class="panel-kicker">Portal News</span>
            <h3>资讯列表</h3>
            <p>共 {{ total }} 条记录，上架的资讯显示在门户首页和资讯中心。</p>
          </div>
          <div class="toolbar-actions">
            <el-button v-hasPermi="['portal:news:add']" type="primary" plain icon="Plus" @click="handleAdd">新增</el-button>
            <el-button
              v-hasPermi="['portal:news:edit']"
              type="success"
              plain
              icon="Edit"
              :disabled="single"
              @click="handleUpdate()"
            >
              修改
            </el-button>
            <el-button
              v-hasPermi="['portal:news:remove']"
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

      <el-table v-loading="loading" border class="data-table" :data="newsList" @selection-change="handleSelectionChange">
        <el-table-column type="selection" width="55" align="center" />
        <el-table-column label="标题" prop="title" min-width="240" :show-overflow-tooltip="true" />
        <el-table-column label="分类" align="center" prop="category" width="100">
          <template #default="scope">
            <dict-tag :options="portal_news_category" :value="scope.row.category" />
          </template>
        </el-table-column>
        <el-table-column label="置顶" align="center" prop="isTop" width="80">
          <template #default="scope">
            <dict-tag :options="sys_yes_no" :value="scope.row.isTop" />
          </template>
        </el-table-column>
        <el-table-column label="状态" align="center" prop="status" width="80">
          <template #default="scope">
            <dict-tag :options="portal_publish_status" :value="scope.row.status" />
          </template>
        </el-table-column>
        <el-table-column label="浏览量" align="center" prop="viewCount" width="90" />
        <el-table-column label="发布时间" align="center" prop="publishTime" width="170" />
        <el-table-column label="操作" align="center" width="110" class-name="small-padding fixed-width">
          <template #default="scope">
            <el-tooltip content="修改" placement="top">
              <el-button
                v-hasPermi="['portal:news:edit']"
                link
                type="primary"
                icon="Edit"
                @click="handleUpdate(scope.row)"
              ></el-button>
            </el-tooltip>
            <el-tooltip content="删除" placement="top">
              <el-button
                v-hasPermi="['portal:news:remove']"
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
      <el-form ref="newsFormRef" :model="form" :rules="rules" label-width="90px">
        <el-row :gutter="16">
          <el-col :span="24">
            <el-form-item label="标题" prop="title">
              <el-input v-model="form.title" placeholder="请输入标题" maxlength="200" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="分类" prop="category">
              <el-select v-model="form.category" placeholder="请选择">
                <el-option v-for="dict in portal_news_category" :key="dict.value" :label="dict.label" :value="dict.value" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="来源" prop="source">
              <el-input v-model="form.source" placeholder="如：平台运营" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="发布时间" prop="publishTime">
              <el-date-picker
                v-model="form.publishTime"
                type="datetime"
                value-format="YYYY-MM-DD HH:mm:ss"
                placeholder="不填则为当前时间"
                style="width: 100%"
              />
            </el-form-item>
          </el-col>
          <el-col :span="6">
            <el-form-item label="置顶">
              <el-radio-group v-model="form.isTop">
                <el-radio v-for="dict in sys_yes_no" :key="dict.value" :value="dict.value">{{ dict.label }}</el-radio>
              </el-radio-group>
            </el-form-item>
          </el-col>
          <el-col :span="6">
            <el-form-item label="状态">
              <el-radio-group v-model="form.status">
                <el-radio v-for="dict in portal_publish_status" :key="dict.value" :value="dict.value">
                  {{ dict.label }}
                </el-radio>
              </el-radio-group>
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="封面图" prop="cover">
              <el-input v-model="form.cover" placeholder="图片地址，可不填" />
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="摘要" prop="summary">
              <el-input v-model="form.summary" type="textarea" :rows="2" maxlength="500" show-word-limit />
            </el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="正文">
              <editor v-model="form.content" :min-height="240" />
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

<script setup name="PortalNews" lang="ts">
import { addPortalNews, delPortalNews, getPortalNews, listPortalNews, updatePortalNews } from '@/api/portal/news';
import type { PortalNewsForm, PortalNewsQuery, PortalNewsVO } from '@/api/portal/news/types';
import { useLoading } from '@/hooks/async/useLoading';
import { useFormDialog } from '@/hooks/dialog/useFormDialog';
import { useSearchReset } from '@/hooks/form/useSearchReset';
import { useSearchToggle } from '@/hooks/form/useSearchToggle';
import { useTableSelection } from '@/hooks/table/useTableSelection';
import modal from '@/plugins/modal';
import { useDict } from '@/utils/dict';

const { portal_news_category, portal_publish_status, sys_yes_no } = toRefs<any>(
  useDict('portal_news_category', 'portal_publish_status', 'sys_yes_no')
);

const newsList = ref<PortalNewsVO[]>([]);
const total = ref(0);
const { loading, withLoading } = useLoading(true);
const { showSearch } = useSearchToggle();
const queryFormRef = ref<ElFormInstance>();
const newsFormRef = ref<ElFormInstance>();

const initFormData: PortalNewsForm = {
  newsId: undefined,
  title: '',
  category: '1',
  cover: '',
  summary: '',
  content: '',
  source: '',
  isTop: 'N',
  publishTime: undefined,
  status: '0',
  remark: ''
};

const data = reactive<PageData<PortalNewsForm, PortalNewsQuery>>({
  form: { ...initFormData },
  queryParams: {
    pageNum: 1,
    pageSize: 10,
    title: '',
    category: '',
    status: ''
  },
  rules: {
    title: [{ required: true, message: '标题不能为空', trigger: 'blur' }],
    category: [{ required: true, message: '请选择分类', trigger: 'change' }]
  }
});

const { queryParams, form, rules } = toRefs(data);
const { ids, single, multiple, handleSelectionChange } = useTableSelection<PortalNewsVO>(item => item.newsId);
const {
  dialog,
  resetForm: reset,
  openDialog,
  showDialog,
  closeDialog
} = useFormDialog({
  form,
  formRef: newsFormRef,
  initialFormData: initFormData
});

/** 查询资讯列表 */
const getList = async () => {
  await withLoading(async () => {
    const res = await listPortalNews(queryParams.value);
    newsList.value = res.data?.rows;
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
  openDialog('新增资讯');
};

/** 修改 */
const handleUpdate = async (row?: Partial<PortalNewsVO>) => {
  reset();
  const newsId = row?.newsId || ids.value[0];
  const { data } = await getPortalNews(newsId);
  Object.assign(form.value, data);
  showDialog('修改资讯');
};

/** 提交 */
const submitForm = () => {
  newsFormRef.value?.validate(async (valid: boolean) => {
    if (!valid) {
      return;
    }
    form.value.newsId ? await updatePortalNews(form.value) : await addPortalNews(form.value);
    modal.msgSuccess('操作成功');
    closeDialog();
    await getList();
  });
};

/** 删除 */
const handleDelete = async (row?: Partial<PortalNewsVO>) => {
  const newsIds = row?.newsId || ids.value;
  await modal.confirm('是否确认删除选中的资讯？');
  await delPortalNews(newsIds);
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
</style>
