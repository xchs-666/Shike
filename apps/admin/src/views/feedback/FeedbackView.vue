<script setup lang="ts">
import { onMounted, ref } from 'vue';
import { ElMessage } from 'element-plus';
import { feedbackApi } from '@/api';
import type { FeedbackCategory, FeedbackItem, FeedbackStatus } from '@/types/api';
import { feedbackCategoryText, formatDateTime } from '@/utils/format';

const loading = ref(false);
const items = ref<FeedbackItem[]>([]);
const total = ref(0);
const page = ref(1);
const size = ref(20);

const statusTab = ref<'ALL' | FeedbackStatus>('ALL');
const categoryFilter = ref<'' | FeedbackCategory>('');
const keyword = ref('');

const statusOptions: Array<{ value: FeedbackStatus; label: string }> = [
  { value: 'PENDING', label: '待处理' },
  { value: 'PROCESSING', label: '处理中' },
  { value: 'RESOLVED', label: '已解决' },
  { value: 'CLOSED', label: '已关闭' },
];

const categoryOptions: Array<{ value: FeedbackCategory; label: string }> = [
  { value: 'BUG', label: '缺陷反馈' },
  { value: 'FEATURE', label: '功能建议' },
  { value: 'CONTENT', label: '内容问题' },
  { value: 'ACCOUNT', label: '账号问题' },
  { value: 'OTHER', label: '其他' },
];

function statusTagType(status: FeedbackStatus): 'warning' | 'primary' | 'success' | 'info' {
  if (status === 'PENDING') return 'warning';
  if (status === 'PROCESSING') return 'primary';
  if (status === 'RESOLVED') return 'success';
  return 'info';
}

async function loadList(): Promise<void> {
  loading.value = true;
  try {
    const params: Record<string, unknown> = { page: page.value, size: size.value };
    if (statusTab.value !== 'ALL') params.status = statusTab.value;
    if (categoryFilter.value !== '') params.category = categoryFilter.value;
    if (keyword.value.trim()) params.keyword = keyword.value.trim();
    const result = await feedbackApi.list(params);
    items.value = result.items;
    total.value = result.total;
  } catch (error) {
    ElMessage.error(error instanceof Error ? error.message : '反馈列表加载失败');
  } finally {
    loading.value = false;
  }
}

function handleTabChange(): void {
  page.value = 1;
  void loadList();
}

function handleSearch(): void {
  page.value = 1;
  void loadList();
}

function handleReset(): void {
  categoryFilter.value = '';
  keyword.value = '';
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

const detailVisible = ref(false);
const detailLoading = ref(false);
const detail = ref<FeedbackItem | null>(null);
const statusValue = ref<FeedbackStatus>('PENDING');
const replyText = ref('');
const replySaving = ref(false);

async function openDetail(row: FeedbackItem): Promise<void> {
  detailVisible.value = true;
  detailLoading.value = true;
  detail.value = null;
  replyText.value = '';
  try {
    const result = await feedbackApi.detail(row.id);
    detail.value = result;
    statusValue.value = result.status;
  } catch (error) {
    detailVisible.value = false;
    ElMessage.error(error instanceof Error ? error.message : '反馈详情加载失败');
  } finally {
    detailLoading.value = false;
  }
}

async function handleStatusChange(value: FeedbackStatus): Promise<void> {
  if (!detail.value) return;
  const id = detail.value.id;
  try {
    await feedbackApi.updateStatus(id, value);
    detail.value.status = value;
    ElMessage.success('状态已更新');
    void loadList();
  } catch (error) {
    statusValue.value = detail.value.status;
    ElMessage.error(error instanceof Error ? error.message : '状态更新失败');
  }
}

async function submitReply(): Promise<void> {
  if (!detail.value) return;
  const reply = replyText.value.trim();
  if (!reply) {
    ElMessage.info('请输入回复内容');
    return;
  }
  replySaving.value = true;
  try {
    await feedbackApi.reply(detail.value.id, reply);
    ElMessage.success('回复成功，反馈状态已更新为已解决');
    replyText.value = '';
    const updated = await feedbackApi.detail(detail.value.id);
    detail.value = updated;
    statusValue.value = updated.status;
    void loadList();
  } catch (error) {
    ElMessage.error(error instanceof Error ? error.message : '回复提交失败');
  } finally {
    replySaving.value = false;
  }
}

onMounted(() => {
  void loadList();
});
</script>

<template>
  <div class="page">
    <el-card shadow="never">
      <el-tabs v-model="statusTab" @tab-change="handleTabChange">
        <el-tab-pane label="全部" name="ALL" />
        <el-tab-pane label="待处理" name="PENDING" />
        <el-tab-pane label="处理中" name="PROCESSING" />
        <el-tab-pane label="已解决" name="RESOLVED" />
        <el-tab-pane label="已关闭" name="CLOSED" />
      </el-tabs>

      <el-form class="filter-form" inline @submit.prevent="handleSearch">
        <el-form-item label="分类">
          <el-select v-model="categoryFilter" placeholder="全部" clearable style="width: 150px">
            <el-option
              v-for="option in categoryOptions"
              :key="option.value"
              :label="option.label"
              :value="option.value"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="关键词">
          <el-input
            v-model="keyword"
            placeholder="内容 / 用户"
            clearable
            style="width: 180px"
            @keyup.enter="handleSearch"
          />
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
        <el-table-column label="用户" width="160">
          <template #default="{ row }">
            <div class="feedback-user">
              <div class="feedback-user-name">{{ row.nickname || row.username }}</div>
              <div class="feedback-user-sub">@{{ row.username }}</div>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="分类" width="110">
          <template #default="{ row }">
            <el-tag size="small" type="info">{{ feedbackCategoryText(row.category) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="content" label="内容" min-width="240" show-overflow-tooltip />
        <el-table-column label="状态" width="100">
          <template #default="{ row }">
            <el-tag size="small" :type="statusTagType(row.status)">
              {{ row.status === 'PENDING' ? '待处理' : row.status === 'PROCESSING' ? '处理中' : row.status === 'RESOLVED' ? '已解决' : '已关闭' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="提交时间" width="160">
          <template #default="{ row }">{{ formatDateTime(row.createdAt) }}</template>
        </el-table-column>
        <el-table-column label="操作" width="80" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" size="small" @click.stop="openDetail(row as FeedbackItem)">详情</el-button>
          </template>
        </el-table-column>
        <template #empty>
          <el-empty description="暂无反馈数据" />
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

    <el-drawer v-model="detailVisible" :title="`反馈详情 #${detail?.id ?? ''}`" size="560px">
      <div v-loading="detailLoading" class="feedback-detail">
        <template v-if="detail">
          <el-descriptions :column="1" border size="small">
            <el-descriptions-item label="用户">
              {{ detail.nickname || detail.username }}（@{{ detail.username }}）
            </el-descriptions-item>
            <el-descriptions-item label="分类">{{ feedbackCategoryText(detail.category) }}</el-descriptions-item>
            <el-descriptions-item label="状态">
              <el-select v-model="statusValue" size="small" style="width: 140px" @change="handleStatusChange">
                <el-option
                  v-for="option in statusOptions"
                  :key="option.value"
                  :label="option.label"
                  :value="option.value"
                />
              </el-select>
            </el-descriptions-item>
            <el-descriptions-item label="联系方式">{{ detail.contact || '-' }}</el-descriptions-item>
            <el-descriptions-item label="提交时间">{{ formatDateTime(detail.createdAt) }}</el-descriptions-item>
          </el-descriptions>

          <h4 class="section-title">反馈内容</h4>
          <div class="feedback-content">{{ detail.content }}</div>

          <template v-if="detail.images && detail.images.length > 0">
            <h4 class="section-title">图片（{{ detail.images.length }}）</h4>
            <div class="feedback-images">
              <el-image
                v-for="(image, index) in detail.images"
                :key="image"
                :src="image"
                :preview-src-list="detail.images"
                :initial-index="index"
                fit="cover"
                class="feedback-image"
              />
            </div>
          </template>

          <h4 class="section-title">回复</h4>
          <div v-if="detail.reply" class="feedback-reply">
            <div class="feedback-reply-body">{{ detail.reply }}</div>
            <div class="feedback-reply-meta">
              {{ detail.repliedByName || '管理员' }} · {{ formatDateTime(detail.repliedAt) }}
            </div>
          </div>
          <el-input
            v-model="replyText"
            type="textarea"
            :rows="4"
            maxlength="1000"
            show-word-limit
            placeholder="输入回复内容，提交后反馈状态将自动变为已解决"
          />
          <div class="feedback-reply-actions">
            <el-button type="primary" :loading="replySaving" :disabled="!replyText.trim()" @click="submitReply">
              提交回复
            </el-button>
          </div>
        </template>
      </div>
    </el-drawer>
  </div>
</template>

<style scoped>
.feedback-user-name {
  font-size: 14px;
  color: #303133;
}

.feedback-user-sub {
  font-size: 12px;
  color: #909399;
}

.feedback-detail {
  min-height: 200px;
}

.feedback-content {
  padding: 12px;
  background-color: #f5f7f6;
  border: 1px solid var(--shike-border);
  border-radius: 6px;
  font-size: 14px;
  line-height: 1.7;
  color: #303133;
  white-space: pre-wrap;
  word-break: break-all;
}

.feedback-images {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.feedback-image {
  width: 88px;
  height: 88px;
  border-radius: 6px;
  border: 1px solid var(--shike-border);
}

.feedback-reply {
  margin-bottom: 12px;
  padding: 12px;
  background-color: #eaf5f0;
  border-radius: 6px;
}

.feedback-reply-body {
  font-size: 14px;
  line-height: 1.7;
  color: #303133;
  white-space: pre-wrap;
  word-break: break-all;
}

.feedback-reply-meta {
  font-size: 12px;
  color: #909399;
  margin-top: 8px;
}

.feedback-reply-actions {
  display: flex;
  justify-content: flex-end;
  margin-top: 12px;
}
</style>
