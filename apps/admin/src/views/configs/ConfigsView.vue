<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue';
import { ElMessage } from 'element-plus';
import { configApi } from '@/api';
import type { ConfigItem, ConfigListData } from '@/types/api';
import { formatDateTime } from '@/utils/format';

const loading = ref(false);
const failed = ref(false);
const data = ref<ConfigListData | null>(null);
const activeCategory = ref('');
const values = reactive<Record<string, string>>({});
const saving = ref<string | null>(null);

async function load(): Promise<void> {
  loading.value = true;
  failed.value = false;
  try {
    const result = await configApi.list();
    data.value = result;
    for (const key of Object.keys(values)) {
      delete values[key];
    }
    for (const item of result.items) {
      values[item.key] = item.value ?? '';
    }
    if (result.categories.length > 0 && !result.categories.includes(activeCategory.value)) {
      activeCategory.value = result.categories[0];
    }
  } catch (error) {
    failed.value = true;
    ElMessage.error(error instanceof Error ? error.message : '配置加载失败');
  } finally {
    loading.value = false;
  }
}

function itemsOf(category: string): ConfigItem[] {
  if (!data.value) return [];
  return data.value.items.filter((item) => item.category === category);
}

async function save(item: ConfigItem): Promise<void> {
  const value = (values[item.key] || '').trim();
  if (!value) {
    ElMessage.info(item.isSecret ? '未填写新值，已跳过保存' : '请输入新值');
    return;
  }
  saving.value = item.key;
  try {
    await configApi.update(item.key, value);
    if (item.restartRequired) {
      ElMessage.warning('保存成功，该配置需要重启后端生效');
    } else {
      ElMessage.success('保存成功');
    }
    await load();
  } catch (error) {
    ElMessage.error(error instanceof Error ? error.message : '保存失败');
  } finally {
    saving.value = null;
  }
}

onMounted(() => {
  void load();
});
</script>

<template>
  <div class="page">
    <el-card shadow="never">
      <div class="config-head">
        <div>
          <div class="config-title">网络与系统配置</div>
          <div class="config-sub">
            密钥类配置不回显明文，留空表示不修改；带「需重启」标记的配置保存后需重启后端生效。
          </div>
        </div>
        <el-button :icon="'Refresh'" :loading="loading" @click="load">刷新</el-button>
      </div>

      <div v-if="failed && !data" class="error-box">
        <div class="error-title">配置加载失败</div>
        <el-button type="primary" size="small" @click="load">重试</el-button>
      </div>

      <el-tabs v-else v-model="activeCategory" v-loading="loading">
        <el-tab-pane
          v-for="category in data?.categories || []"
          :key="category"
          :label="category"
          :name="category"
        >
          <div class="config-list">
            <div v-for="item in itemsOf(category)" :key="item.key" class="config-item">
              <div class="config-item-info">
                <div class="config-item-key">
                  <code>{{ item.key }}</code>
                  <el-tag v-if="item.isSecret" type="info" size="small">密钥</el-tag>
                  <el-tag v-if="item.restartRequired" type="warning" size="small">需重启</el-tag>
                </div>
                <div class="config-item-desc">{{ item.description }}</div>
                <div class="config-item-meta">
                  <span v-if="item.masked">当前值：{{ item.masked }}</span>
                  <span>更新时间：{{ formatDateTime(item.updatedAt) }}</span>
                </div>
              </div>
              <div class="config-item-actions">
                <el-input
                  v-model="values[item.key]"
                  :type="item.isSecret ? 'password' : 'text'"
                  :show-password="item.isSecret"
                  :placeholder="item.isSecret ? '留空不修改' : '请输入新值'"
                  style="width: 320px"
                  @keyup.enter="save(item)"
                />
                <el-button type="primary" size="small" :loading="saving === item.key" @click="save(item)">
                  保存
                </el-button>
              </div>
            </div>
            <el-empty v-if="itemsOf(category).length === 0" description="该分类暂无配置" :image-size="60" />
          </div>
        </el-tab-pane>
      </el-tabs>
    </el-card>
  </div>
</template>

<style scoped>
.config-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 16px;
  margin-bottom: 16px;
}

.config-title {
  font-size: 16px;
  font-weight: 600;
  color: #303133;
}

.config-sub {
  font-size: 13px;
  color: #909399;
  margin-top: 6px;
}

.config-list {
  min-height: 120px;
}

.config-item {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 24px;
  padding: 16px 0;
  border-bottom: 1px solid var(--shike-border);
}

.config-item:last-child {
  border-bottom: none;
}

.config-item-info {
  min-width: 0;
  flex: 1;
}

.config-item-key {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 14px;
  color: #303133;
}

.config-item-key code {
  font-family: Consolas, Monaco, monospace;
  font-size: 13px;
  color: #2f9e6e;
  background-color: #eaf5f0;
  border-radius: 4px;
  padding: 1px 6px;
}

.config-item-desc {
  font-size: 13px;
  color: #606266;
  margin-top: 6px;
}

.config-item-meta {
  display: flex;
  gap: 16px;
  font-size: 12px;
  color: #c0c4cc;
  margin-top: 6px;
}

.config-item-actions {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-shrink: 0;
}

@media (max-width: 900px) {
  .config-item {
    flex-direction: column;
    align-items: stretch;
    gap: 12px;
  }

  .config-item-actions {
    justify-content: flex-end;
  }
}
</style>
