<template>
  <div>
    <PageHero kicker="个人中心" :title="displayName" desc="API 令牌与用量、AI 办公咨询、算力申请和采购需求都在这里。" />

    <div class="container user-page">
      <div class="card user-card">
        <el-tabs v-model="tab">
          <el-tab-pane label="Token 与 API" name="dev">
            <template v-if="tab === 'dev'">
              <RedeemCard purchase-to="/contact" class="redeem" @redeemed="tokenKey++" />
              <TokenPanel :key="tokenKey" />
            </template>
          </el-tab-pane>

          <el-tab-pane label="AI 办公咨询" name="office">
            <el-table v-loading="office.loading" :data="office.rows" empty-text="还没有提交过 AI 办公咨询">
              <el-table-column prop="productName" label="产品" min-width="140" />
              <el-table-column label="类型" width="100">
                <template #default="{ row }">{{ row.leadType === '1' ? '申请试用' : '采购咨询' }}</template>
              </el-table-column>
              <el-table-column prop="companyName" label="单位" min-width="150" show-overflow-tooltip />
              <el-table-column label="进度" width="110">
                <template #default="{ row }">
                  <el-tag :type="officeStatusOf(row.status).type" effect="light">{{ officeStatusOf(row.status).label }}</el-tag>
                </template>
              </el-table-column>
              <el-table-column prop="createTime" label="提交时间" width="170" />
            </el-table>
            <div class="tab-more"><router-link to="/office">去 AI 办公 →</router-link></div>
          </el-tab-pane>

          <el-tab-pane label="算力申请" name="compute">
            <el-table v-loading="compute.loading" :data="compute.rows" empty-text="还没有算力申请">
              <el-table-column prop="computeName" label="算力产品" min-width="170" />
              <el-table-column prop="companyName" label="单位" min-width="140" show-overflow-tooltip />
              <el-table-column label="数量 / 时长" width="120">
                <template #default="{ row }">{{ row.quantity }} 台 / {{ row.durationMonths }} 月</template>
              </el-table-column>
              <el-table-column label="状态" width="100">
                <template #default="{ row }">
                  <el-tag :type="applyStatuses[row.status]?.type" effect="light">{{ applyStatuses[row.status]?.label || row.status }}</el-tag>
                </template>
              </el-table-column>
              <el-table-column prop="auditRemark" label="审核意见" min-width="140" show-overflow-tooltip />
              <el-table-column prop="createTime" label="提交时间" width="170" />
              <el-table-column label="操作" width="80">
                <template #default="{ row }">
                  <el-button v-if="row.status === '0'" link type="danger" @click="cancelCompute(row.applyId)">取消</el-button>
                </template>
              </el-table-column>
            </el-table>
            <div class="tab-more"><router-link to="/compute">去算力超市 →</router-link></div>
          </el-tab-pane>

          <el-tab-pane label="采购与合作需求" name="coop">
            <el-table v-loading="coop.loading" :data="coop.rows" empty-text="还没有提交过需求">
              <el-table-column label="类型" width="140">
                <template #default="{ row }">{{ coopTypeLabel(row.coopType) }}</template>
              </el-table-column>
              <el-table-column prop="orgName" label="单位" min-width="140" show-overflow-tooltip />
              <el-table-column prop="content" label="内容" min-width="200" show-overflow-tooltip />
              <el-table-column label="状态" width="100">
                <template #default="{ row }">
                  <el-tag :type="cooperationStatuses[row.status]?.type" effect="light">
                    {{ cooperationStatuses[row.status]?.label || row.status }}
                  </el-tag>
                </template>
              </el-table-column>
              <el-table-column prop="auditRemark" label="回复" min-width="140" show-overflow-tooltip />
              <el-table-column prop="createTime" label="提交时间" width="170" />
            </el-table>
            <div class="tab-more"><router-link to="/contact">提交新需求 →</router-link></div>
          </el-tab-pane>
        </el-tabs>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ElMessage, ElMessageBox } from 'element-plus';
import { computed, reactive, ref, watch } from 'vue';
import { useRoute } from 'vue-router';
import { listMyOfficeLeads, type OfficeLeadItem, officeLeadStatuses } from '@/api/office';
import {
  cancelComputeApply,
  type ComputeApplyItem,
  type CooperationApplyItem,
  listMyComputeApply,
  listMyCooperationApply
} from '@/api/portal';
import PageHero from '@/components/PageHero.vue';
import RedeemCard from '@/components/RedeemCard.vue';
import TokenPanel from '@/components/TokenPanel.vue';
import { applyStatuses, cooperationStatuses } from '@/constants/dicts';
import { userState } from '@/store/user';
import { platformCoopTypes } from '../constants';

const route = useRoute();
const tabs = ['dev', 'office', 'compute', 'coop'];
const tab = ref(tabs.includes(String(route.query.tab)) ? String(route.query.tab) : 'dev');
const displayName = computed(() => userState.nickName || userState.userName || '我的账号');
/** 兑换成功后换 key 让 TokenPanel 重新加载余额 */
const tokenKey = ref(0);

const office = reactive({ loading: false, loaded: false, rows: [] as OfficeLeadItem[] });
const coop = reactive({ loading: false, loaded: false, rows: [] as CooperationApplyItem[] });
const compute = reactive({ loading: false, loaded: false, rows: [] as ComputeApplyItem[] });

const officeStatusOf = (status: string) => officeLeadStatuses.find(item => item.value === status) ?? officeLeadStatuses[0];
const coopTypeLabel = (value: string) => platformCoopTypes.find(item => item.value === value)?.label || '其他';

const load = async (name: string) => {
  const list = name === 'office' ? office : name === 'coop' ? coop : name === 'compute' ? compute : null;
  if (!list || list.loaded) {
    return;
  }
  list.loading = true;
  try {
    const params = { pageNum: 1, pageSize: 50 };
    const res =
      name === 'office'
        ? await listMyOfficeLeads(params)
        : name === 'compute'
          ? await listMyComputeApply(params)
          : await listMyCooperationApply(params);
    list.rows = (res.data?.rows || []) as never[];
    list.loaded = true;
  } finally {
    list.loading = false;
  }
};

const cancelCompute = async (applyId: string) => {
  try {
    await ElMessageBox.confirm('确定取消这条算力申请吗？', '取消确认', { type: 'warning' });
  } catch {
    return;
  }
  try {
    await cancelComputeApply(applyId);
    ElMessage.success('已取消');
    compute.loaded = false;
    load('compute');
  } catch {
    // 错误信息已由请求工具提示
  }
};

watch(tab, load, { immediate: true });
watch(() => route.query.tab, value => {
  if (typeof value === 'string' && tabs.includes(value)) {
    tab.value = value;
  }
});
</script>

<style scoped>
.user-page {
  padding-top: 28px;
}

.user-card {
  padding: 8px 24px 24px;
}

.redeem {
  margin-bottom: 20px;
}

.tab-more {
  margin-top: 14px;
  font-size: 14px;
}

.tab-more a {
  color: var(--primary);
}

@media (max-width: 900px) {
  .user-card {
    padding: 4px 12px 16px;
  }
}
</style>
