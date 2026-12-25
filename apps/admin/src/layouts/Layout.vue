<script setup lang="ts">
import { computed } from 'vue';
import { useRoute } from 'vue-router';
import { ElMessageBox } from 'element-plus';
import { useAuthStore } from '@/stores/auth';

interface MenuItem {
  path: string;
  title: string;
  icon: string;
}

const route = useRoute();
const auth = useAuthStore();

const menus: MenuItem[] = [
  { path: '/dashboard', title: '仪表盘', icon: 'Odometer' },
  { path: '/users', title: '用户管理', icon: 'User' },
  { path: '/operation-logs', title: '操作日志', icon: 'Document' },
  { path: '/stats', title: '统计分类', icon: 'PieChart' },
  { path: '/configs', title: '网络配置', icon: 'Setting' },
  { path: '/feedback', title: '用户反馈', icon: 'ChatDotRound' },
  { path: '/changelogs', title: '更新日志', icon: 'Files' },
];

const currentTitle = computed(() => route.meta.title || '');
const nickname = computed(() => auth.user?.nickname || auth.user?.username || '管理员');

async function handleLogout(): Promise<void> {
  try {
    await ElMessageBox.confirm('确定要退出登录吗？', '提示', {
      type: 'warning',
      confirmButtonText: '退出',
      cancelButtonText: '取消',
    });
  } catch {
    return;
  }
  auth.logout();
}
</script>

<template>
  <el-container class="layout">
    <el-aside width="220px" class="layout-aside">
      <div class="layout-logo">
        <el-icon class="layout-logo-icon"><Food /></el-icon>
        <span>食刻管理后台</span>
      </div>
      <el-menu
        class="layout-menu"
        :default-active="route.path"
        router
        background-color="#1e3d31"
        text-color="#9fc0b0"
        active-text-color="#ffffff"
      >
        <el-menu-item v-for="item in menus" :key="item.path" :index="item.path">
          <el-icon><component :is="item.icon" /></el-icon>
          <span>{{ item.title }}</span>
        </el-menu-item>
      </el-menu>
    </el-aside>
    <el-container class="layout-body">
      <el-header class="layout-header">
        <el-breadcrumb separator="/">
          <el-breadcrumb-item :to="{ path: '/dashboard' }">首页</el-breadcrumb-item>
          <el-breadcrumb-item v-if="currentTitle">{{ currentTitle }}</el-breadcrumb-item>
        </el-breadcrumb>
        <div class="layout-header-right">
          <span class="service-status">
            <span class="online-dot"></span>
            <span>服务正常</span>
          </span>
          <el-dropdown trigger="click" @command="handleLogout">
            <span class="layout-user">
              <el-avatar :size="28" class="layout-avatar">{{ nickname.charAt(0) }}</el-avatar>
              <span class="layout-nickname">{{ nickname }}</span>
              <el-icon><ArrowDown /></el-icon>
            </span>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item command="logout">退出登录</el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </div>
      </el-header>
      <el-main class="layout-main">
        <router-view />
      </el-main>
    </el-container>
  </el-container>
</template>

<style scoped>
.layout {
  height: 100vh;
}

.layout-aside {
  background-color: var(--shike-aside-bg);
  display: flex;
  flex-direction: column;
  overflow: hidden;
}

.layout-logo {
  height: 60px;
  flex-shrink: 0;
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 0 20px;
  color: #ffffff;
  font-size: 17px;
  font-weight: 600;
  letter-spacing: 1px;
  border-bottom: 1px solid rgba(255, 255, 255, 0.08);
}

.layout-logo-icon {
  font-size: 24px;
  color: #45c98b;
}

.layout-menu {
  flex: 1;
  border-right: none;
  overflow-y: auto;
}

.layout-menu :deep(.el-menu-item) {
  border-left: 3px solid transparent;
}

.layout-menu :deep(.el-menu-item:hover) {
  background-color: rgba(255, 255, 255, 0.06);
}

.layout-menu :deep(.el-menu-item.is-active) {
  background-color: #2f9e6e;
  color: #ffffff;
}

.layout-body {
  min-width: 0;
}

.layout-header {
  height: 60px;
  background-color: #ffffff;
  border-bottom: 1px solid var(--shike-border);
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0 20px;
}

.layout-header-right {
  display: flex;
  align-items: center;
  gap: 16px;
}

.service-status {
  display: flex;
  align-items: center;
  font-size: 13px;
  color: #606266;
}

.layout-user {
  display: flex;
  align-items: center;
  gap: 8px;
  cursor: pointer;
  color: #303133;
  outline: none;
}

.layout-avatar {
  background-color: #2f9e6e;
  color: #ffffff;
}

.layout-nickname {
  font-size: 14px;
}

.layout-main {
  background-color: var(--shike-bg);
  padding: 16px;
  overflow: auto;
}
</style>
