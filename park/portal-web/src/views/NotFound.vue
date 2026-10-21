<template>
  <div class="container not-found">
    <div class="code">404</div>
    <p>页面不存在或已被移除</p>
    <el-button type="primary" @click="router.push('/')">返回首页</el-button>
  </div>
</template>

<script setup lang="ts">
import { useRouter } from 'vue-router';

const router = useRouter();
</script>

<style scoped>
.not-found {
  padding: 120px 20px;
  text-align: center;
}

.code {
  font-size: 96px;
  font-weight: 800;
  line-height: 1;
  background: none;
  color: var(--primary);
}

.not-found p {
  margin: 16px 0 28px;
  color: var(--portal-text-2);
}
</style>
