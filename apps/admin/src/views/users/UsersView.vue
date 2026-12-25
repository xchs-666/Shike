<script setup lang="ts">
import { onBeforeUnmount, onMounted, reactive, ref } from 'vue';
import { ElMessage, ElMessageBox } from 'element-plus';
import { userApi } from '@/api';
import type { OnlineUser, UserDetail, UserItem, UserRole } from '@/types/api';
import { activityLevelText, formatDateTime, genderText, goalTypeText } from '@/utils/format';

const loading = ref(false);
const items = ref<UserItem[]>([]);
const total = ref(0);
const page = ref(1);
const size = ref(20);

const query = reactive<{
  keyword: string;
  status: '' | 0 | 1;
  role: '' | UserRole;
}>({
  keyword: '',
  status: '',
  role: '',
});

const onlineTotal = ref(0);
const onlineUsers = ref<OnlineUser[]>([]);
const onlineDrawerVisible = ref(false);
const onlineLoading = ref(false);
let onlineTimer: number | null = null;

async function loadList(): Promise<void> {
  loading.value = true;
  try {
    const params: Record<string, unknown> = { page: page.value, size: size.value };
    if (query.keyword.trim()) params.keyword = query.keyword.trim();
    if (query.status !== '') params.status = query.status;
    if (query.role !== '') params.role = query.role;
    const result = await userApi.list(params);
    items.value = result.items;
    total.value = result.total;
  } catch (error) {
    ElMessage.error(error instanceof Error ? error.message : '用户列表加载失败');
  } finally {
    loading.value = false;
  }
}

function handleSearch(): void {
  page.value = 1;
  void loadList();
}

function handleReset(): void {
  query.keyword = '';
  query.status = '';
  query.role = '';
  handleSearch();
}

function handlePageChange(newPage: number): void {
  page.value = newPage;
  void loadList();
}

function handleSizeChange(): void {
  page.value = 1;
  void loadList();
}

async function loadOnline(): Promise<void> {
  onlineLoading.value = true;
  try {
    const result = await userApi.online();
    onlineUsers.value = result.items;
    onlineTotal.value = result.total;
  } catch (error) {
    ElMessage.error(error instanceof Error ? error.message : '在线用户加载失败');
  } finally {
    onlineLoading.value = false;
  }
}

function openOnlineDrawer(): void {
  onlineDrawerVisible.value = true;
  void loadOnline();
  if (onlineTimer === null) {
    onlineTimer = window.setInterval(() => void loadOnline(), 5000);
  }
}

function closeOnlineDrawer(): void {
  onlineDrawerVisible.value = false;
  if (onlineTimer !== null) {
    window.clearInterval(onlineTimer);
    onlineTimer = null;
  }
}

const detailDrawerVisible = ref(false);
const detailLoading = ref(false);
const detail = ref<UserDetail | null>(null);

async function openDetail(row: UserItem): Promise<void> {
  detailDrawerVisible.value = true;
  detailLoading.value = true;
  detail.value = null;
  try {
    detail.value = await userApi.detail(row.id);
  } catch (error) {
    detailDrawerVisible.value = false;
    ElMessage.error(error instanceof Error ? error.message : '用户详情加载失败');
  } finally {
    detailLoading.value = false;
  }
}

async function toggleStatus(row: UserItem): Promise<void> {
  const target = row.status === 1 ? 0 : 1;
  const actionText = target === 0 ? '禁用' : '启用';
  try {
    await ElMessageBox.confirm(`确定要${actionText}用户「${row.nickname || row.username}」吗？`, '提示', {
      type: 'warning',
      confirmButtonText: actionText,
      cancelButtonText: '取消',
    });
  } catch {
    return;
  }
  try {
    await userApi.updateStatus(row.id, target);
    ElMessage.success(`${actionText}成功`);
    void loadList();
  } catch (error) {
    ElMessage.error(error instanceof Error ? error.message : `${actionText}失败`);
  }
}

async function setRole(row: UserItem, role: UserRole): Promise<void> {
  const actionText = role === 'ADMIN' ? '设为管理员' : '设为普通用户';
  try {
    await ElMessageBox.confirm(`确定要将「${row.nickname || row.username}」${actionText}吗？`, '提示', {
      type: 'warning',
      confirmButtonText: '确定',
      cancelButtonText: '取消',
    });
  } catch {
    return;
  }
  try {
    await userApi.updateRole(row.id, role);
    ElMessage.success('角色修改成功');
    void loadList();
  } catch (error) {
    ElMessage.error(error instanceof Error ? error.message : '角色修改失败');
  }
}

async function resetPassword(row: UserItem): Promise<void> {
  let password = '';
  try {
    const result = await ElMessageBox.prompt(
      `为「${row.nickname || row.username}」设置新密码（至少 8 位）`,
      '重置密码',
      {
        confirmButtonText: '确定',
        cancelButtonText: '取消',
        inputType: 'password',
        inputPlaceholder: '请输入新密码（至少 8 位）',
        inputValidator: (value: string) => (value.length >= 8 ? true : '密码至少 8 位'),
      },
    );
    password = result.value;
  } catch {
    return;
  }
  try {
    await userApi.resetPassword(row.id, password);
    ElMessage.success('密码重置成功');
  } catch (error) {
    ElMessage.error(error instanceof Error ? error.message : '密码重置失败');
  }
}

onMounted(() => {
  void loadList();
  void loadOnline();
});

onBeforeUnmount(() => {
  closeOnlineDrawer();
});
</script>

<template>
  <div class="page">
    <el-card shadow="never">
      <div class="online-bar">
        <div class="online-bar-left">
          <span class="online-dot"></span>
          <span class="online-bar-text">当前在线 <b>{{ onlineTotal }}</b> 人</span>
        </div>
        <el-button link type="primary" @click="openOnlineDrawer">查看在线用户</el-button>
      </div>
    </el-card>

    <el-card shadow="never">
      <el-form class="filter-form" inline @submit.prevent="handleSearch">
        <el-form-item label="关键词">
          <el-input
            v-model="query.keyword"
            placeholder="用户名 / 昵称"
            clearable
            style="width: 180px"
            @keyup.enter="handleSearch"
          />
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="query.status" placeholder="全部" clearable style="width: 120px">
            <el-option label="正常" :value="1" />
            <el-option label="禁用" :value="0" />
          </el-select>
        </el-form-item>
        <el-form-item label="角色">
          <el-select v-model="query.role" placeholder="全部" clearable style="width: 140px">
            <el-option label="管理员" value="ADMIN" />
            <el-option label="普通用户" value="USER" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="handleSearch">查询</el-button>
          <el-button @click="handleReset">重置</el-button>
        </el-form-item>
      </el-form>

      <el-table
        :data="items"
        v-loading="loading"
        row-class-name="clickable-row"
        style="width: 100%"
        @row-click="openDetail"
      >
        <el-table-column prop="id" label="ID" width="70" />
        <el-table-column label="用户" min-width="170">
          <template #default="{ row }">
            <div class="user-cell">
              <el-avatar :size="30" :src="row.avatarUrl || undefined" class="user-avatar">
                {{ (row.nickname || row.username).charAt(0) }}
              </el-avatar>
              <div class="user-cell-text">
                <div class="user-cell-name">{{ row.nickname || row.username }}</div>
                <div class="user-cell-sub">@{{ row.username }}</div>
              </div>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="角色" width="100">
          <template #default="{ row }">
            <el-tag :type="row.role === 'ADMIN' ? 'warning' : 'info'" size="small">
              {{ row.role === 'ADMIN' ? '管理员' : '普通用户' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="90">
          <template #default="{ row }">
            <el-tag :type="row.status === 1 ? 'success' : 'danger'" size="small">
              {{ row.status === 1 ? '正常' : '禁用' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="性别" width="70">
          <template #default="{ row }">{{ genderText(row.gender) }}</template>
        </el-table-column>
        <el-table-column label="目标" width="80">
          <template #default="{ row }">{{ goalTypeText(row.goalType) }}</template>
        </el-table-column>
        <el-table-column label="在线" width="90">
          <template #default="{ row }">
            <el-tag :type="row.online ? 'success' : 'info'" size="small" effect="light">
              <span class="status-dot" :class="{ on: row.online }"></span>
              {{ row.online ? '在线' : '离线' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="recordCount" label="记录数" width="80" />
        <el-table-column prop="feedbackCount" label="反馈数" width="80" />
        <el-table-column label="最近登录" width="160">
          <template #default="{ row }">{{ formatDateTime(row.lastLoginAt) }}</template>
        </el-table-column>
        <el-table-column label="注册时间" width="160">
          <template #default="{ row }">{{ formatDateTime(row.createdAt) }}</template>
        </el-table-column>
        <el-table-column label="操作" width="250" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" size="small" @click.stop="openDetail(row as UserItem)">详情</el-button>
            <el-button
              link
              :type="row.status === 1 ? 'danger' : 'success'"
              size="small"
              @click.stop="toggleStatus(row as UserItem)"
            >
              {{ row.status === 1 ? '禁用' : '启用' }}
            </el-button>
            <el-button
              link
              type="warning"
              size="small"
              @click.stop="setRole(row as UserItem, row.role === 'ADMIN' ? 'USER' : 'ADMIN')"
            >
              {{ row.role === 'ADMIN' ? '设为普通用户' : '设为管理员' }}
            </el-button>
            <el-button link type="primary" size="small" @click.stop="resetPassword(row as UserItem)">
              重置密码
            </el-button>
          </template>
        </el-table-column>
        <template #empty>
          <el-empty description="暂无用户数据" />
        </template>
      </el-table>

      <div class="pagination-bar">
        <el-pagination
          background
          layout="total, sizes, prev, pager, next"
          :total="total"
          v-model:current-page="page"
          v-model:page-size="size"
          :page-sizes="[10, 20, 50, 100]"
          @current-change="handlePageChange"
          @size-change="handleSizeChange"
        />
      </div>
    </el-card>

    <el-drawer v-model="onlineDrawerVisible" title="在线用户" size="420px" @close="closeOnlineDrawer">
      <div v-loading="onlineLoading" class="online-drawer-body">
        <el-alert
          v-if="onlineUsers.length === 0 && !onlineLoading"
          title="当前没有在线用户"
          type="info"
          :closable="false"
          show-icon
        />
        <div v-for="user in onlineUsers" :key="user.userId" class="online-user">
          <el-avatar :size="34" :src="user.avatarUrl || undefined" class="user-avatar">
            {{ user.nickname.charAt(0) }}
          </el-avatar>
          <div class="online-user-info">
            <div class="online-user-name">
              {{ user.nickname }}
              <el-tag v-if="user.role === 'ADMIN'" size="small" type="warning">管理员</el-tag>
            </div>
            <div class="online-user-sub">@{{ user.username }} · 最近活跃 {{ formatDateTime(user.lastSeen) }}</div>
          </div>
        </div>
        <div class="online-drawer-footer">列表每 5 秒自动刷新</div>
      </div>
    </el-drawer>

    <el-drawer v-model="detailDrawerVisible" title="用户详情" size="520px">
      <div v-loading="detailLoading" class="detail-body">
        <template v-if="detail">
          <div class="detail-header">
            <el-avatar :size="56" :src="detail.avatarUrl || undefined" class="user-avatar">
              {{ (detail.nickname || detail.username).charAt(0) }}
            </el-avatar>
            <div>
              <div class="detail-name">{{ detail.nickname || detail.username }}</div>
              <div class="detail-sub">@{{ detail.username }} · ID {{ detail.id }}</div>
            </div>
          </div>
          <el-descriptions :column="2" border size="small">
            <el-descriptions-item label="角色">
              <el-tag :type="detail.role === 'ADMIN' ? 'warning' : 'info'" size="small">
                {{ detail.role === 'ADMIN' ? '管理员' : '普通用户' }}
              </el-tag>
            </el-descriptions-item>
            <el-descriptions-item label="状态">
              <el-tag :type="detail.status === 1 ? 'success' : 'danger'" size="small">
                {{ detail.status === 1 ? '正常' : '禁用' }}
              </el-tag>
            </el-descriptions-item>
            <el-descriptions-item label="性别">{{ genderText(detail.gender) }}</el-descriptions-item>
            <el-descriptions-item label="出生日期">{{ detail.birthDate || '-' }}</el-descriptions-item>
            <el-descriptions-item label="身高">
              {{ detail.heightCm != null ? `${detail.heightCm} cm` : '-' }}
            </el-descriptions-item>
            <el-descriptions-item label="体重">
              {{ detail.weightKg != null ? `${detail.weightKg} kg` : '-' }}
            </el-descriptions-item>
            <el-descriptions-item label="活动水平">{{ activityLevelText(detail.activityLevel) }}</el-descriptions-item>
            <el-descriptions-item label="目标">{{ goalTypeText(detail.goalType) }}</el-descriptions-item>
            <el-descriptions-item label="最近登录">{{ formatDateTime(detail.lastLoginAt) }}</el-descriptions-item>
            <el-descriptions-item label="最近活跃">
              {{ detail.online ? `${formatDateTime(detail.lastSeen)}（在线）` : '-' }}
            </el-descriptions-item>
            <el-descriptions-item label="注册时间">{{ formatDateTime(detail.createdAt) }}</el-descriptions-item>
            <el-descriptions-item label="用户 ID">{{ detail.id }}</el-descriptions-item>
          </el-descriptions>
          <h4 class="section-title">统计</h4>
          <div class="stat-grid">
            <div class="stat-box">
              <div class="stat-box-value">{{ detail.recordCount }}</div>
              <div class="stat-box-label">饮食记录</div>
            </div>
            <div class="stat-box">
              <div class="stat-box-value">{{ detail.feedbackCount }}</div>
              <div class="stat-box-label">反馈数</div>
            </div>
            <div class="stat-box">
              <div class="stat-box-value">{{ detail.consultCount ?? 0 }}</div>
              <div class="stat-box-label">AI 咨询</div>
            </div>
          </div>
        </template>
      </div>
    </el-drawer>
  </div>
</template>

<style scoped>
.online-bar {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.online-bar-left {
  display: flex;
  align-items: center;
}

.online-bar-text {
  font-size: 14px;
  color: #303133;
}

.online-bar-text b {
  color: #2f9e6e;
  font-size: 16px;
}

.user-cell {
  display: flex;
  align-items: center;
  gap: 10px;
}

.user-avatar {
  background-color: #2f9e6e;
  color: #ffffff;
  flex-shrink: 0;
}

.user-cell-text {
  min-width: 0;
}

.user-cell-name {
  font-size: 14px;
  color: #303133;
}

.user-cell-sub {
  font-size: 12px;
  color: #909399;
}

.online-drawer-body {
  min-height: 200px;
}

.online-user {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 10px 0;
  border-bottom: 1px solid var(--shike-border);
}

.online-user-info {
  min-width: 0;
}

.online-user-name {
  font-size: 14px;
  color: #303133;
  display: flex;
  align-items: center;
  gap: 6px;
}

.online-user-sub {
  font-size: 12px;
  color: #909399;
  margin-top: 2px;
}

.online-drawer-footer {
  margin-top: 12px;
  text-align: center;
  font-size: 12px;
  color: #c0c4cc;
}

.detail-body {
  min-height: 200px;
}

.detail-header {
  display: flex;
  align-items: center;
  gap: 14px;
  margin-bottom: 16px;
}

.detail-name {
  font-size: 16px;
  font-weight: 600;
  color: #303133;
}

.detail-sub {
  font-size: 12px;
  color: #909399;
  margin-top: 2px;
}

.stat-grid {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 10px;
}

.stat-box {
  border: 1px solid var(--shike-border);
  border-radius: 8px;
  padding: 12px;
  text-align: center;
}

.stat-box-value {
  font-size: 20px;
  font-weight: 600;
  color: #2f9e6e;
}

.stat-box-label {
  font-size: 12px;
  color: #909399;
  margin-top: 2px;
}
</style>
