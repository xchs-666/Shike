<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue';
import { ElMessage, ElMessageBox, type FormInstance, type FormRules } from 'element-plus';
import { changelogApi } from '@/api';
import type { ChangelogItem, ChangelogPayload } from '@/types/api';
import { formatDateTime } from '@/utils/format';

const loading = ref(false);
const items = ref<ChangelogItem[]>([]);
const total = ref(0);
const page = ref(1);
const size = ref(20);
const publishedFilter = ref<'' | 0 | 1>('');

const dialogVisible = ref(false);
const dialogMode = ref<'create' | 'edit'>('create');
const editingId = ref<number | null>(null);
const saving = ref(false);
const formRef = ref<FormInstance>();

interface ChangelogFormModel {
  version: string;
  title: string;
  content: string;
  tags: string;
  published: number;
}

const form = reactive<ChangelogFormModel>({
  version: '',
  title: '',
  content: '',
  tags: '',
  published: 1,
});

const rules: FormRules = {
  version: [{ required: true, message: '请输入版本号', trigger: 'blur' }],
  title: [{ required: true, message: '请输入标题', trigger: 'blur' }],
  content: [{ required: true, message: '请输入内容', trigger: 'blur' }],
};

function tagList(tags: string | null): string[] {
  return (tags || '')
    .split(',')
    .map((item) => item.trim())
    .filter(Boolean);
}

async function loadList(): Promise<void> {
  loading.value = true;
  try {
    const params: Record<string, unknown> = { page: page.value, size: size.value };
    if (publishedFilter.value !== '') params.published = publishedFilter.value;
    const result = await changelogApi.list(params);
    items.value = result.items;
    total.value = result.total;
  } catch (error) {
    ElMessage.error(error instanceof Error ? error.message : '更新日志加载失败');
  } finally {
    loading.value = false;
  }
}

function handleSearch(): void {
  page.value = 1;
  void loadList();
}

function handlePageChange(newPage: number): void {
  page.value = newPage;
  void loadList();
}

function handleSizeChange(): void {
  page.value = 1;
  void loadList();
}

function resetForm(): void {
  form.version = '';
  form.title = '';
  form.content = '';
  form.tags = '';
  form.published = 1;
}

function openCreate(): void {
  dialogMode.value = 'create';
  editingId.value = null;
  resetForm();
  dialogVisible.value = true;
}

function openEdit(row: ChangelogItem): void {
  dialogMode.value = 'edit';
  editingId.value = row.id;
  form.version = row.version;
  form.title = row.title;
  form.content = row.content;
  form.tags = row.tags || '';
  form.published = row.published;
  dialogVisible.value = true;
}

async function handleSubmit(): Promise<void> {
  if (!formRef.value) return;
  const valid = await formRef.value.validate().then(() => true).catch(() => false);
  if (!valid) return;
  saving.value = true;
  try {
    const payload: ChangelogPayload = {
      version: form.version.trim(),
      title: form.title.trim(),
      content: form.content.trim(),
      published: form.published,
    };
    if (form.tags.trim()) {
      payload.tags = form.tags.trim();
    }
    if (dialogMode.value === 'create') {
      await changelogApi.create(payload);
      ElMessage.success('创建成功');
    } else if (editingId.value != null) {
      await changelogApi.update(editingId.value, payload);
      ElMessage.success('保存成功');
    }
    dialogVisible.value = false;
    void loadList();
  } catch (error) {
    ElMessage.error(error instanceof Error ? error.message : '保存失败');
  } finally {
    saving.value = false;
  }
}

async function togglePublish(row: ChangelogItem): Promise<void> {
  const target = row.published === 1 ? 0 : 1;
  const actionText = target === 1 ? '发布' : '下线';
  try {
    await ElMessageBox.confirm(`确定要${actionText}「${row.title}」吗？`, '提示', {
      type: 'warning',
      confirmButtonText: actionText,
      cancelButtonText: '取消',
    });
  } catch {
    return;
  }
  try {
    await changelogApi.publish(row.id, target);
    ElMessage.success(`${actionText}成功`);
    void loadList();
  } catch (error) {
    ElMessage.error(error instanceof Error ? error.message : `${actionText}失败`);
  }
}

async function removeRow(row: ChangelogItem): Promise<void> {
  try {
    await ElMessageBox.confirm(`确定要删除「${row.title}」吗？删除后不可恢复。`, '提示', {
      type: 'warning',
      confirmButtonText: '删除',
      cancelButtonText: '取消',
    });
  } catch {
    return;
  }
  try {
    await changelogApi.remove(row.id);
    ElMessage.success('删除成功');
    void loadList();
  } catch (error) {
    ElMessage.error(error instanceof Error ? error.message : '删除失败');
  }
}

onMounted(() => {
  void loadList();
});
</script>

<template>
  <div class="page">
    <el-card shadow="never">
      <div class="toolbar">
        <el-form inline @submit.prevent="handleSearch">
          <el-form-item label="发布状态">
            <el-select
              v-model="publishedFilter"
              placeholder="全部"
              clearable
              style="width: 140px"
              @change="handleSearch"
            >
              <el-option label="已发布" :value="1" />
              <el-option label="未发布" :value="0" />
            </el-select>
          </el-form-item>
        </el-form>
        <el-button type="primary" :icon="'Plus'" @click="openCreate">新建更新日志</el-button>
      </div>

      <el-table :data="items" v-loading="loading" style="width: 100%">
        <el-table-column prop="id" label="ID" width="70" />
        <el-table-column prop="version" label="版本" width="110">
          <template #default="{ row }">
            <el-tag size="small" type="success">{{ row.version }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="title" label="标题" min-width="180" show-overflow-tooltip />
        <el-table-column label="标签" width="220">
          <template #default="{ row }">
            <template v-if="tagList(row.tags).length > 0">
              <el-tag v-for="tag in tagList(row.tags)" :key="tag" size="small" type="info" class="tag-item">
                {{ tag }}
              </el-tag>
            </template>
            <span v-else class="no-tag">-</span>
          </template>
        </el-table-column>
        <el-table-column label="发布状态" width="110">
          <template #default="{ row }">
            <el-tag :type="row.published === 1 ? 'success' : 'info'" size="small">
              {{ row.published === 1 ? '已发布' : '未发布' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="创建时间" width="160">
          <template #default="{ row }">{{ formatDateTime(row.createdAt) }}</template>
        </el-table-column>
        <el-table-column label="操作" width="180" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" size="small" @click="openEdit(row as ChangelogItem)">编辑</el-button>
            <el-button
              link
              :type="row.published === 1 ? 'warning' : 'success'"
              size="small"
              @click="togglePublish(row as ChangelogItem)"
            >
              {{ row.published === 1 ? '下线' : '发布' }}
            </el-button>
            <el-button link type="danger" size="small" @click="removeRow(row as ChangelogItem)">删除</el-button>
          </template>
        </el-table-column>
        <template #empty>
          <el-empty description="暂无更新日志" />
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

    <el-dialog
      v-model="dialogVisible"
      :title="dialogMode === 'create' ? '新建更新日志' : '编辑更新日志'"
      width="560px"
      :close-on-click-modal="false"
    >
      <el-form ref="formRef" :model="form" :rules="rules" label-width="80px">
        <el-form-item label="版本号" prop="version">
          <el-input v-model="form.version" placeholder="如 v0.2.0" />
        </el-form-item>
        <el-form-item label="标题" prop="title">
          <el-input v-model="form.title" placeholder="更新日志标题" />
        </el-form-item>
        <el-form-item label="内容" prop="content">
          <el-input v-model="form.content" type="textarea" :rows="5" placeholder="更新内容，支持换行" />
        </el-form-item>
        <el-form-item label="标签">
          <el-input v-model="form.tags" placeholder="多个标签用逗号分隔，可选" />
        </el-form-item>
        <el-form-item label="发布状态">
          <el-radio-group v-model="form.published">
            <el-radio :value="1">已发布</el-radio>
            <el-radio :value="0">未发布</el-radio>
          </el-radio-group>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="handleSubmit">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<style scoped>
.toolbar {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 16px;
}

.tag-item {
  margin-right: 6px;
}

.no-tag {
  color: #c0c4cc;
}
</style>
