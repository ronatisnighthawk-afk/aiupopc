<template>
  <div>
    <PageHero kicker="个人中心" :title="displayName" :desc="`账号：${userState.userName || '-'}`" />

    <div class="container user-page">
      <div class="card verify-banner" :class="{ 'verify-banner--done': settle?.status === '1' }">
        <div class="verify-text">
          <b>
            OPC 入驻
            <el-tag v-if="settleStatus" :type="settleStatus.type" size="small" effect="light">{{ settleStatus.label }}</el-tag>
            <el-tag v-else type="info" size="small" effect="light">未入驻</el-tag>
          </b>
          <span>{{ settleHint }}</span>
          <a v-if="site.authCentralUrl" :href="`${site.authCentralUrl}/user?tab=wallet`" target="_blank" rel="noopener" class="wallet-link">
            模型券、算力券到账后在 AI 平台「钱包与券」查看 ↗
          </a>
        </div>
        <router-link :to="settle?.status === '1' ? '/market' : '/settle'">
          <el-button :type="settle?.status === '1' ? 'default' : 'primary'" plain>
            {{ settle?.status === '1' ? '去供需大厅接单' : settle?.status === '0' ? '查看入驻说明' : '申请入驻' }}
          </el-button>
        </router-link>
      </div>

      <div v-if="site.authCentralUrl" class="card account-card">
        <div class="account-text">
          <b>账号安全</b>
          <span>账号由 AIupOPC AI 平台统一管理，一个账号通用全部站点；修改密码、更换手机号请到 AI 平台</span>
        </div>
        <a :href="`${site.authCentralUrl}/user`" target="_blank" rel="noopener" class="el-button is-plain">去 AI 平台 ↗</a>
      </div>
      <div v-else class="card account-card">
        <div class="account-text">
          <b>账号安全</b>
          <span v-if="userState.phoneNumber">手机号 {{ userState.phoneNumber }} · 可用手机号登录、找回密码</span>
          <span v-else>还没有绑定手机号，绑定后可以用手机号登录、找回密码</span>
        </div>
        <el-button :type="userState.phoneNumber ? 'default' : 'primary'" plain @click="bindVisible = true">
          {{ userState.phoneNumber ? '更换手机号' : '绑定手机号' }}
        </el-button>
      </div>
      <BindPhoneDialog v-model="bindVisible" />

      <nav class="workspace-links" aria-label="常用操作">
        <router-link to="/market" class="workspace-link">发现产业需求<span aria-hidden="true">↗</span></router-link>
        <router-link to="/portfolio" class="workspace-link">管理能力主页与作品<span aria-hidden="true">↗</span></router-link>
        <router-link to="/developer" class="workspace-link">使用 Token 与 API<span aria-hidden="true">↗</span></router-link>
      </nav>
      <div class="card user-card">
        <div class="workspace-heading"><h2>我的事务</h2><p>申请、承接、发布与资源使用进度</p></div>
        <el-tabs v-model="tab">
          <el-tab-pane label="我的入驻" name="settle">
            <el-table v-loading="opc.loading.value" :data="opc.rows.value" empty-text="还没有提交入驻申请">
              <el-table-column prop="projectName" label="项目名称" min-width="160" show-overflow-tooltip />
              <el-table-column label="产业方向" min-width="130">
                <template #default="{ row }">{{ labelOf(opcIndustries, row.industry) }}</template>
              </el-table-column>
              <el-table-column label="入驻形式" width="120">
                <template #default="{ row }">{{ labelOf(opcSettleTypes, row.settleType) }}</template>
              </el-table-column>
              <el-table-column label="状态" width="100">
                <template #default="{ row }">
                  <el-tag :type="applyStatuses[row.status]?.type" effect="light">{{ applyStatuses[row.status]?.label || row.status }}</el-tag>
                </template>
              </el-table-column>
              <el-table-column prop="auditRemark" label="审核意见" min-width="160" show-overflow-tooltip />
              <el-table-column prop="createTime" label="提交时间" width="170" />
              <el-table-column label="操作" width="80">
                <template #default="{ row }">
                  <el-button v-if="row.status === '0'" link type="danger" @click="cancel('入驻申请', () => cancelOpcApply(row.applyId), opc.load)">取消</el-button>
                </template>
              </el-table-column>
            </el-table>
            <ListPager :list="opc" />
            <div class="tab-more"><router-link to="/settle">去申请入驻 →</router-link></div>
          </el-tab-pane>

          <el-tab-pane label="承接与投递" name="job">
            <el-table v-loading="job.loading.value" :data="job.rows.value" empty-text="还没有承接或投递记录">
              <el-table-column prop="jobTitle" label="需求 / 岗位" min-width="180" show-overflow-tooltip />
              <el-table-column prop="company" label="发布方" min-width="150" show-overflow-tooltip />
              <el-table-column label="状态" width="100">
                <template #default="{ row }">
                  <el-tag :type="jobApplyStatuses[row.status]?.type" effect="light">{{ jobApplyStatuses[row.status]?.label || row.status }}</el-tag>
                </template>
              </el-table-column>
              <el-table-column prop="auditRemark" label="反馈" min-width="160" show-overflow-tooltip />
              <el-table-column prop="createTime" label="提交时间" width="170" />
              <el-table-column label="操作" width="80">
                <template #default="{ row }">
                  <el-button v-if="row.status === '0'" link type="danger" @click="cancel('报名', () => cancelJobApply(row.applyId), job.load)">撤回</el-button>
                </template>
              </el-table-column>
            </el-table>
            <ListPager :list="job" />
            <div class="tab-more"><router-link to="/market">去供需大厅 →</router-link></div>
          </el-tab-pane>

          <el-tab-pane label="我发布的需求" name="task">
            <el-table v-loading="task.loading.value" :data="task.rows.value" empty-text="还没有发布过需求">
              <el-table-column prop="title" label="需求" min-width="200" show-overflow-tooltip />
              <el-table-column label="类型" width="120">
                <template #default="{ row }">{{ labelOf(jobTypes, row.jobType) }}</template>
              </el-table-column>
              <el-table-column label="状态" width="100">
                <template #default="{ row }">
                  <el-tag :type="taskAuditStatuses[row.auditStatus]?.type" effect="light">
                    {{ taskAuditStatuses[row.auditStatus]?.label || row.auditStatus }}
                  </el-tag>
                </template>
              </el-table-column>
              <el-table-column prop="auditRemark" label="审核意见" min-width="160" show-overflow-tooltip />
              <el-table-column prop="createTime" label="提交时间" width="170" />
              <el-table-column label="操作" width="90">
                <template #default="{ row }">
                  <router-link v-if="row.auditStatus === '1'" :to="`/market/${row.jobId}`" class="table-link">查看</router-link>
                  <el-button v-if="row.auditStatus === '0'" link type="danger" @click="cancel('需求', () => cancelTask(row.jobId), task.load)">撤回</el-button>
                </template>
              </el-table-column>
            </el-table>
            <ListPager :list="task" />
            <div class="tab-more"><router-link to="/market?publish=1">发布新需求 →</router-link></div>
          </el-tab-pane>

          <el-tab-pane label="服务与合作" name="coop">
            <el-table v-loading="coop.loading.value" :data="coop.rows.value" empty-text="还没有服务申请或合作意向">
              <el-table-column label="类型" width="140">
                <template #default="{ row }">{{ labelOf(cooperationTypes, row.coopType) }}</template>
              </el-table-column>
              <el-table-column prop="orgName" label="单位 / 主体" min-width="150" show-overflow-tooltip />
              <el-table-column prop="content" label="内容" min-width="200" show-overflow-tooltip />
              <el-table-column label="状态" width="100">
                <template #default="{ row }">
                  <el-tag :type="cooperationStatuses[row.status]?.type" effect="light">{{ cooperationStatuses[row.status]?.label || row.status }}</el-tag>
                </template>
              </el-table-column>
              <el-table-column prop="auditRemark" label="处理意见" min-width="150" show-overflow-tooltip />
              <el-table-column prop="createTime" label="提交时间" width="170" />
              <el-table-column label="操作" width="80">
                <template #default="{ row }">
                  <el-button v-if="row.status === '0'" link type="danger" @click="cancel('申请', () => cancelCooperationApply(row.applyId), coop.load)">取消</el-button>
                </template>
              </el-table-column>
            </el-table>
            <ListPager :list="coop" />
            <div class="tab-more">
              <router-link to="/services">去服务大厅 →</router-link>
              <router-link to="/cooperation">提交合作意向 →</router-link>
            </div>
          </el-tab-pane>

          <el-tab-pane label="算力申请" name="compute">
            <el-table v-loading="compute.loading.value" :data="compute.rows.value" empty-text="还没有算力申请">
              <el-table-column prop="computeName" label="算力产品" min-width="180" />
              <el-table-column prop="companyName" label="企业名称" min-width="150" show-overflow-tooltip />
              <el-table-column label="数量 / 时长" width="130">
                <template #default="{ row }">{{ row.quantity }} 台 / {{ row.durationMonths }} 月</template>
              </el-table-column>
              <el-table-column label="状态" width="100">
                <template #default="{ row }">
                  <el-tag :type="applyStatuses[row.status]?.type" effect="light">{{ applyStatuses[row.status]?.label || row.status }}</el-tag>
                </template>
              </el-table-column>
              <el-table-column prop="auditRemark" label="审核意见" min-width="160" show-overflow-tooltip />
              <el-table-column prop="createTime" label="提交时间" width="170" />
              <el-table-column label="操作" width="80">
                <template #default="{ row }">
                  <el-button v-if="row.status === '0'" link type="danger" @click="cancel('算力申请', () => cancelComputeApply(row.applyId), compute.load)">取消</el-button>
                </template>
              </el-table-column>
            </el-table>
            <ListPager :list="compute" />
            <div class="tab-more"><router-link to="/compute">去算力超市 →</router-link></div>
          </el-tab-pane>

          <el-tab-pane label="AI 办公咨询" name="office">
            <el-table v-loading="office.loading.value" :data="office.rows.value" empty-text="还没有提交过 AI 办公咨询">
              <el-table-column prop="productName" label="产品" min-width="140" />
              <el-table-column label="类型" width="100">
                <template #default="{ row }">{{ row.leadType === '1' ? '申请试用' : '采购咨询' }}</template>
              </el-table-column>
              <el-table-column prop="companyName" label="单位" min-width="150" show-overflow-tooltip />
              <el-table-column label="人数" width="80">
                <template #default="{ row }">{{ row.seats ?? '-' }}</template>
              </el-table-column>
              <el-table-column label="进度" width="110">
                <template #default="{ row }">
                  <el-tag :type="officeStatusOf(row.status).type" effect="light">{{ officeStatusOf(row.status).label }}</el-tag>
                </template>
              </el-table-column>
              <el-table-column prop="createTime" label="提交时间" width="170" />
            </el-table>
            <ListPager :list="office" />
            <div class="tab-more"><router-link to="/office">去 AI 办公 →</router-link></div>
          </el-tab-pane>

          <el-tab-pane :label="site.authCentralUrl ? '钱包与券' : 'Token 与 API'" name="dev">
            <template v-if="tab === 'dev'">
              <!-- 统一认证：一个钱包，余额、券、兑换码、令牌和用量都在 AI 平台「我的」 -->
              <WalletJump v-if="site.authCentralUrl" />
              <template v-else>
                <RedeemCard class="redeem" @redeemed="tokenKey++" />
                <TokenPanel :key="tokenKey" />
              </template>
            </template>
          </el-tab-pane>
        </el-tabs>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ElMessage, ElMessageBox, ElPagination } from 'element-plus';
import { computed, defineComponent, h, type PropType, type Ref, ref, watch } from 'vue';
import { useRoute } from 'vue-router';
import {
  cancelComputeApply,
  cancelCooperationApply,
  cancelJobApply,
  cancelOpcApply,
  listMyComputeApply,
  listMyCooperationApply,
  listMyJobApply,
  listMyOpcApply,
  listMyTasks,
  cancelTask,
  getMySettle,
  type OpcApplyItem
} from '@/api/portal';
import { listMyOfficeLeads, officeLeadStatuses } from '@/api/office';
import BindPhoneDialog from '@/components/BindPhoneDialog.vue';
import { site } from '@/config/site';
import PageHero from '@/components/PageHero.vue';
import RedeemCard from '@/components/RedeemCard.vue';
import TokenPanel from '@/components/TokenPanel.vue';
import WalletJump from '@/components/WalletJump.vue';
import {
  applyStatuses,
  cooperationStatuses,
  cooperationTypes,
  jobApplyStatuses,
  labelOf,
  opcIndustries,
  opcSettleTypes,
  taskAuditStatuses,
  jobTypes
} from '@/constants/dicts';
import { userState } from '@/store/user';

const bindVisible = ref(false);
import type { ApiResult, PageResult } from '@/utils/request';

const pageSize = 10;

/** 入驻状态：撤回过的按未入驻处理 */
const settleStatusMap: Record<string, { label: string; type: 'warning' | 'success' | 'danger' | 'info' }> = {
  '0': { label: '审核中', type: 'warning' },
  '1': { label: '已入驻', type: 'success' },
  '2': { label: '未通过', type: 'danger' }
};
const settle = ref<OpcApplyItem | null>(null);
const settleStatus = computed(() => (settle.value ? settleStatusMap[settle.value.status] : undefined));
const settleHint = computed(() => {
  switch (settle.value?.status) {
    case '0':
      return '入驻申请审核中，一般 1—3 个工作日出结果';
    case '1':
      return `${settle.value.companyName || settle.value.projectName} · 已入驻，承接需求资格与入驻权益已开通`;
    case '2':
      return `未通过：${settle.value.auditRemark || '请查看原因后重新提交'}`;
    default:
      return '入驻社区后可承接供需大厅的需求，并享受算力券、模型券与各项服务';
  }
});
getMySettle()
  .then(res => {
    settle.value = res.data;
  })
  .catch(() => {
    // 错误信息已由请求工具提示
  });

/** 「我的申请」分页列表，首次切到对应标签时才加载 */
function usePagedList<T>(fetcher: (params: { pageNum: number; pageSize: number }) => Promise<ApiResult<PageResult<T>>>) {
  const rows = ref([]) as Ref<T[]>;
  const total = ref(0);
  const pageNum = ref(1);
  const loading = ref(false);
  const loaded = ref(false);

  const load = async () => {
    loading.value = true;
    try {
      const res = await fetcher({ pageNum: pageNum.value, pageSize });
      rows.value = res.data.rows || [];
      total.value = res.data.total || 0;
      loaded.value = true;
    } catch {
      // 错误信息已由请求工具提示
    } finally {
      loading.value = false;
    }
  };

  return { rows, total, pageNum, loading, loaded, load };
}

type PagedList = ReturnType<typeof usePagedList<unknown>>;

/** 列表分页条：超过一页才显示 */
const ListPager = defineComponent({
  props: { list: { type: Object as PropType<PagedList>, required: true } },
  setup(props) {
    return () =>
      props.list.total.value > pageSize
        ? h('div', { class: 'pager' }, [
            h(ElPagination, {
              currentPage: props.list.pageNum.value,
              pageSize,
              total: props.list.total.value,
              layout: 'prev, pager, next',
              'onUpdate:currentPage': (value: number) => {
                props.list.pageNum.value = value;
                props.list.load();
              }
            })
          ])
        : null;
  }
});

const route = useRoute();
const tabNames = ['settle', 'job', 'task', 'coop', 'compute', 'office', 'dev'];
const tab = ref(tabNames.includes(String(route.query.tab)) ? String(route.query.tab) : 'settle');
/** 兑换成功后换 key 让 TokenPanel 重新加载余额 */
const tokenKey = ref(0);
const opc = usePagedList(listMyOpcApply);
const job = usePagedList(listMyJobApply);
const coop = usePagedList(listMyCooperationApply);
const compute = usePagedList(listMyComputeApply);
const task = usePagedList(listMyTasks);
const office = usePagedList(listMyOfficeLeads);
const lists: Record<string, PagedList> = { settle: opc, job, task, coop, compute, office } as unknown as Record<string, PagedList>;
const officeStatusOf = (status: string) => officeLeadStatuses.find(item => item.value === status) ?? officeLeadStatuses[0];

const displayName = computed(() => userState.nickName || userState.userName || '我的账号');

watch(
  tab,
  name => {
    const list = lists[name];
    if (list && !list.loaded.value) {
      list.load();
    }
  },
  { immediate: true }
);

const cancel = async (label: string, action: () => Promise<unknown>, reload: () => Promise<void>) => {
  try {
    await ElMessageBox.confirm(`确定取消这条${label}吗？`, '取消确认', { type: 'warning' });
  } catch {
    return;
  }
  try {
    await action();
    ElMessage.success('已取消');
    reload();
  } catch {
    // 错误信息已由请求工具提示
  }
};

</script>

<style scoped>
.user-page { padding-bottom: 56px; min-width: 0; }
.verify-banner { position: relative; margin-top: -24px; display: flex; align-items: center; justify-content: space-between; gap: 24px; margin-bottom: 24px; padding: 24px; background: #fff; border-left: 3px solid var(--primary); }
.verify-banner--done { background: #fff; border-left-color: var(--success); }
.verify-text { display: flex; flex-direction: column; gap: 8px; }
.verify-text b { display: flex; flex-wrap: wrap; align-items: center; gap: 10px; font-size: 16px; }
.verify-text > span { font-size: 14px; line-height: 1.7; color: var(--portal-text-2); }
.wallet-link { font-size: 13px; color: var(--primary); }
.workspace-links { display: flex; align-items: center; flex-wrap: wrap; gap: 12px; margin-bottom: 24px; }
.workspace-link { display: flex; align-items: center; justify-content: space-between; gap: 24px; flex: 1; padding: 16px 20px; min-width: 180px; background: #fff; border: 1px solid var(--portal-border); border-radius: 8px; font-size: 14px; }
.workspace-link > span { color: var(--primary); }
.workspace-link:hover { border-color: var(--primary); color: var(--primary); }
.user-card { position: relative; min-width: 0; padding: 24px; }
.workspace-heading { display: flex; align-items: baseline; flex-wrap: wrap; gap: 8px 16px; margin-bottom: 12px; }
.workspace-heading h2 { margin: 0; font-size: 20px; }
.workspace-heading p { margin: 0; font-size: 13px; color: var(--portal-text-3); }
.user-card :deep(.el-tabs__nav-wrap::after) { height: 1px; background: var(--portal-border); }
.user-card :deep(.el-tabs__item) { height: 48px; font-weight: 500; }
.user-card :deep(.el-tabs__header) { margin-bottom: 24px; }
.table-link { color: var(--primary); text-decoration: underline; text-underline-offset: 3px; }
.redeem { margin-bottom: 20px; }
.tab-more { display: flex; flex-wrap: wrap; gap: 20px; margin-top: 24px; font-size: 14px; color: var(--primary); }
.tab-more a:hover { text-decoration: underline; }
.dev-guide { padding: 8px 0; line-height: 2; color: var(--portal-text-2); }
.dev-link { margin-left: 16px; color: var(--primary); }
@media (max-width: 640px) {
  .verify-banner { align-items: flex-start; flex-direction: column; padding: 20px; gap: 16px; }
  .verify-banner .el-button { min-height: 44px; }
  .workspace-links { gap: 8px; }
  .workspace-link { flex-basis: 100%; min-width: 0; padding: 14px 16px; }
  .user-card { padding: 20px 16px; }
}
.account-card { display: flex; align-items: center; justify-content: space-between; gap: 24px; margin-bottom: 24px; padding: 18px 24px; background: #fff; }
.account-text { display: flex; flex-direction: column; gap: 4px; min-width: 0; }
.account-text b { font-size: 15px; }
.account-text span { font-size: 13px; color: var(--portal-text-2); }
@media (max-width: 640px) { .account-card { flex-direction: column; align-items: flex-start; gap: 12px; padding: 16px; } }
</style>
