<script setup lang="ts">
import { onMounted, ref } from 'vue';
import { ElMessage } from 'element-plus';
import { logApi } from '@/api';
import type { OperationLogItem } from '@/types/api';
import { formatDateTime, prettyJson } from '@/utils/format';

const loading = ref(false);
const items = ref<OperationLogItem[]>([]);
const total = ref(0);
const page = ref(1);
const size = ref(20);

const keywordModule = ref('');
const keywordAction = ref('');
const keywordOperator = ref('');
const statusFilter = ref<'' | 'SUCCESS' | 'FAILED'>('');
const dateRange = ref<string[] | null>(null);

const detailVisible = ref(false);
const current = ref<OperationLogItem | null>(null);

async function loadList(): Promise<void> {
  loading.value = true;
  try {
    const params: Record<string, unknown> = { page: page.value, size: size.value };
    if (keywordModule.value.trim()) params.module = keywordModule.value.trim();
    if (keywordAction.value.trim()) params.action = keywordAction.value.trim();
    if (keywordOperator.value.trim()) params.operator = keywordOperator.value.trim();
    if (statusFilter.value !== '') params.status = statusFilter.value;
    const range = dateRange.value;
    if (range && range.length === 2) {
      params.from = String(range[0]);
      params.to = String(range[1]);
    }
    const result = await logApi.list(params);
    items.value = result.items;
    total.value = result.total;
  } catch (error) {
    ElMessage.error(error instanceof Error ? error.message : '操作日志加载失败');
  } finally {
    loading.value = false;
  }
}

function handleSearch(): void {
  page.value = 1;
  void loadList();
}

function handleReset(): void {
  keywordModule.value = '';
  keywordAction.value = '';
  keywordOperator.value = '';
  statusFilter.value = '';
  dateRange.value = null;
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

function openDetail(row: OperationLogItem): void {
  current.value = row;
  detailVisible.value = true;
}

onMounted(() => {
  void loadList();
});
</script>

<template>
  <div class="page">
    <el-card shadow="never">
      <el-form class="filter-form" inline @submit.prevent="handleSearch">
        <el-form-item label="模块">
          <el-input
            v-model="keywordModule"
            placeholder="模块名称"
            clearable
            style="width: 150px"
            @keyup.enter="handleSearch"
          />
        </el-form-item>
        <el-form-item label="操作">
          <el-input
            v-model="keywordAction"
            placeholder="操作名称"
            clearable
            style="width: 150px"
            @keyup.enter="handleSearch"
          />
        </el-form-item>
        <el-form-item label="操作人">
          <el-input
            v-model="keywordOperator"
            placeholder="用户名"
            clearable
            style="width: 140px"
            @keyup.enter="handleSearch"
          />
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="statusFilter" placeholder="全部" clearable style="width: 120px">
            <el-option label="成功" value="SUCCESS" />
            <el-option label="失败" value="FAILED" />
          </el-select>
        </el-form-item>
        <el-form-item label="日期范围">
          <el-date-picker
            v-model="dateRange"
            type="daterange"
            value-format="YYYY-MM-DD"
            range-separator="至"
            start-placeholder="开始日期"
            end-placeholder="结束日期"
            style="width: 260px"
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
        <el-table-column prop="operatorName" label="操作人" width="120" />
        <el-table-column prop="module" label="模块" width="120" />
        <el-table-column prop="action" label="操作" width="140" />
        <el-table-column prop="method" label="方式" width="80" />
        <el-table-column prop="path" label="路径" min-width="200" show-overflow-tooltip />
        <el-table-column prop="ip" label="IP" width="130" />
        <el-table-column label="状态" width="90">
          <template #default="{ row }">
            <el-tag :type="row.status === 'SUCCESS' ? 'success' : 'danger'" size="small">
              {{ row.status === 'SUCCESS' ? '成功' : '失败' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="耗时" width="90">
          <template #default="{ row }">{{ row.costMs }} ms</template>
        </el-table-column>
        <el-table-column label="时间" width="160">
          <template #default="{ row }">{{ formatDateTime(row.createdAt) }}</template>
        </el-table-column>
        <el-table-column label="操作" width="80" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" size="small" @click.stop="openDetail(row as OperationLogItem)">详情</el-button>
          </template>
        </el-table-column>
        <template #empty>
          <el-empty description="暂无日志数据" />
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

    <el-dialog v-model="detailVisible" title="操作日志详情" width="680px">
      <el-descriptions v-if="current" :column="2" border size="small">
        <el-descriptions-item label="ID">{{ current.id }}</el-descriptions-item>
        <el-descriptions-item label="操作人">
          {{ current.operatorName }}（ID {{ current.operatorId }}）
        </el-descriptions-item>
        <el-descriptions-item label="模块">{{ current.module }}</el-descriptions-item>
        <el-descriptions-item label="操作">{{ current.action }}</el-descriptions-item>
        <el-descriptions-item label="请求方式">{{ current.method }}</el-descriptions-item>
        <el-descriptions-item label="IP">{{ current.ip }}</el-descriptions-item>
        <el-descriptions-item label="状态">
          <el-tag :type="current.status === 'SUCCESS' ? 'success' : 'danger'" size="small">
            {{ current.status === 'SUCCESS' ? '成功' : '失败' }}
          </el-tag>
        </el-descriptions-item>
        <el-descriptions-item label="耗时">{{ current.costMs }} ms</el-descriptions-item>
        <el-descriptions-item label="路径" :span="2">{{ current.path }}</el-descriptions-item>
        <el-descriptions-item label="时间" :span="2">{{ formatDateTime(current.createdAt) }}</el-descriptions-item>
        <el-descriptions-item v-if="current.errorMessage" label="错误信息" :span="2">
          {{ current.errorMessage }}
        </el-descriptions-item>
      </el-descriptions>
      <h4 class="section-title">请求参数</h4>
      <pre class="params-pre">{{ prettyJson(current?.params) }}</pre>
    </el-dialog>
  </div>
</template>

<style scoped>
.params-pre {
  margin: 0;
  padding: 12px;
  background-color: #f5f7f6;
  border: 1px solid var(--shike-border);
  border-radius: 6px;
  font-size: 12px;
  line-height: 1.6;
  color: #303133;
  max-height: 320px;
  overflow: auto;
  white-space: pre-wrap;
  word-break: break-all;
}
</style>
