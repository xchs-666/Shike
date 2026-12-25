<script setup lang="ts">
import { useAuthStore } from '@/stores/auth';

const auth = useAuthStore();

function handleLogout(): void {
  auth.logout();
}
</script>

<template>
  <div class="forbidden-page">
    <el-result icon="warning" title="无权限" sub-title="当前账号不是管理员，无法访问管理后台">
      <template #extra>
        <el-button type="primary" @click="handleLogout">退出登录</el-button>
      </template>
    </el-result>
  </div>
</template>

<style scoped>
.forbidden-page {
  min-height: 100vh;
  display: flex;
  align-items: center;
  justify-content: center;
  background-color: var(--shike-bg);
}
</style>
