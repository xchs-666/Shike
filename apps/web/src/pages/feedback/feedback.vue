<template>
  <view class="page">
    <view class="page-head">
      <text class="page-title">意见反馈</text>
      <text class="page-sub">遇到问题或有建议？填写后会进入管理后台处理。</text>
    </view>

    <view class="card form-card">
      <view class="field-row">
        <text class="field-label">反馈类型</text>
        <picker
          class="field-picker"
          mode="selector"
          :range="categoryLabels"
          :value="categoryIndex"
          @change="onCategoryChange"
        >
          <view class="picker-box">
            <text class="picker-text">{{ categoryLabels[categoryIndex] }}</text>
            <text class="picker-arrow">▾</text>
          </view>
        </picker>
      </view>

      <view class="field-row">
        <text class="field-label">反馈内容</text>
        <textarea
          class="content-input"
          v-model="content"
          maxlength="1000"
          placeholder="请描述你遇到的问题或建议（最多 1000 字）"
        />
        <text class="counter">{{ content.length }}/1000</text>
      </view>

      <view class="field-row">
        <text class="field-label">联系方式（可选）</text>
        <input
          class="input-box"
          v-model="contact"
          maxlength="128"
          placeholder="手机号、微信号或邮箱"
        />
      </view>

      <text v-if="errorMessage" class="error-text">{{ errorMessage }}</text>

      <button class="submit-button" :loading="submitting" :disabled="submitting" @click="handleSubmit">
        提交反馈
      </button>
    </view>

    <view class="list-head">
      <text class="list-title">我的反馈</text>
      <text class="list-count" v-if="!loading">{{ total }} 条</text>
    </view>

    <view v-if="loading" class="card state-card">
      <text class="state-text">正在加载反馈记录…</text>
    </view>

    <view v-else-if="items.length === 0" class="card state-card">
      <text class="state-text">还没有提交过反馈</text>
    </view>

    <view v-else class="feedback-list">
      <view v-for="item in items" :key="item.id" class="card feedback-item">
        <view class="feedback-head">
          <text class="category-badge">{{ categoryLabel(item.category) }}</text>
          <text class="status-badge" :class="'status-' + item.status.toLowerCase()">
            {{ statusLabel(item.status) }}
          </text>
        </view>
        <text class="feedback-content">{{ item.content }}</text>
        <text class="feedback-time">{{ formatDate(item.createdAt) }}</text>
        <view v-if="item.reply" class="reply-box">
          <text class="reply-label">官方回复</text>
          <text class="reply-text">{{ item.reply }}</text>
        </view>
      </view>
    </view>
  </view>
</template>

<script setup lang="ts">
import { ref } from 'vue';
import { onShow } from '@dcloudio/uni-app';
import { feedbackApi } from '@/api/feedback';
import { useAuthStore } from '@/stores/auth';
import type { FeedbackCategory, FeedbackItem, FeedbackStatus } from '@/types/api';
import { formatDate } from '@/utils/format';

const auth = useAuthStore();
const categoryOptions: { label: string; value: FeedbackCategory }[] = [
  { label: '功能异常', value: 'BUG' },
  { label: '功能建议', value: 'FEATURE' },
  { label: '内容/数据问题', value: 'CONTENT' },
  { label: '账号问题', value: 'ACCOUNT' },
  { label: '其他', value: 'OTHER' },
];
const categoryLabels = categoryOptions.map((option) => option.label);

const categoryIndex = ref(0);
const content = ref('');
const contact = ref('');
const submitting = ref(false);
const errorMessage = ref('');
const items = ref<FeedbackItem[]>([]);
const total = ref(0);
const loading = ref(false);

const statusLabels: Record<FeedbackStatus, string> = {
  PENDING: '待处理',
  PROCESSING: '处理中',
  RESOLVED: '已解决',
  CLOSED: '已关闭',
};

function categoryLabel(category: FeedbackCategory): string {
  return categoryOptions.find((option) => option.value === category)?.label || category;
}

function statusLabel(status: FeedbackStatus): string {
  return statusLabels[status] || status;
}

function onCategoryChange(event: { detail: { value: string | number } }) {
  categoryIndex.value = Number(event.detail.value);
}

async function loadList() {
  if (loading.value) {
    return;
  }
  loading.value = true;
  try {
    const data = await feedbackApi.my(1, 20);
    items.value = data.items;
    total.value = data.total;
  } catch (error) {
    errorMessage.value = error instanceof Error ? error.message : '反馈记录加载失败';
  } finally {
    loading.value = false;
  }
}

onShow(() => {
  if (!auth.token) {
    uni.reLaunch({ url: '/pages/login/login' });
    return;
  }
  void loadList();
});

async function handleSubmit() {
  const text = content.value.trim();
  if (!text) {
    errorMessage.value = '请填写反馈内容';
    return;
  }
  submitting.value = true;
  errorMessage.value = '';
  try {
    await feedbackApi.submit({
      category: categoryOptions[categoryIndex.value]?.value ?? 'OTHER',
      content: text,
      contact: contact.value.trim() || undefined,
    });
    content.value = '';
    contact.value = '';
    uni.showToast({ title: '反馈已提交', icon: 'success' });
    await loadList();
  } catch (error) {
    errorMessage.value = error instanceof Error ? error.message : '提交失败，请稍后重试';
  } finally {
    submitting.value = false;
  }
}
</script>

<style>
.page {
  max-width: 480px;
  margin: 0 auto;
  padding: 16px 16px 32px;
}

.page-head {
  padding: 4px 2px 16px;
}

.page-title {
  display: block;
  font-size: 20px;
  font-weight: 700;
  color: #1f2933;
}

.page-sub {
  display: block;
  margin-top: 6px;
  font-size: 12px;
  line-height: 1.6;
  color: #6b7280;
}

.card {
  background: #ffffff;
  border-radius: 18px;
  box-shadow: 0 8px 24px rgba(31, 111, 74, 0.06);
}

.form-card {
  padding: 18px;
}

.field-row {
  margin-bottom: 16px;
}

.field-label {
  display: block;
  margin-bottom: 8px;
  font-size: 13px;
  font-weight: 700;
  color: #1f2933;
}

.field-picker {
  width: 100%;
}

.picker-box {
  display: flex;
  align-items: center;
  justify-content: space-between;
  height: 44px;
  padding: 0 12px;
  border: 1px solid #d6eee0;
  border-radius: 12px;
  background: #f6fbf8;
}

.picker-text {
  font-size: 14px;
  color: #1f2933;
}

.picker-arrow {
  color: #2f9e6e;
  font-size: 12px;
}

.content-input {
  width: 100%;
  min-height: 120px;
  padding: 12px;
  border: 1px solid #d6eee0;
  border-radius: 12px;
  background: #f6fbf8;
  font-size: 14px;
  line-height: 1.7;
  color: #1f2933;
}

.counter {
  display: block;
  margin-top: 6px;
  text-align: right;
  color: #9ca3af;
  font-size: 11px;
}

.input-box {
  height: 44px;
  padding: 0 12px;
  border: 1px solid #d6eee0;
  border-radius: 12px;
  background: #f6fbf8;
  font-size: 14px;
  color: #1f2933;
}

.error-text {
  display: block;
  margin-bottom: 12px;
  color: #d9534f;
  font-size: 12px;
}

.submit-button {
  width: 100%;
  height: 44px;
  border-radius: 999px;
  background: #2f9e6e;
  color: #ffffff;
  font-size: 15px;
  line-height: 44px;
}

.list-head {
  display: flex;
  align-items: baseline;
  justify-content: space-between;
  margin: 20px 2px 10px;
}

.list-title {
  font-size: 16px;
  font-weight: 700;
  color: #1f2933;
}

.list-count {
  font-size: 12px;
  color: #9ca3af;
}

.state-card {
  padding: 24px 18px;
  text-align: center;
}

.state-text {
  font-size: 13px;
  color: #6b7280;
}

.feedback-list {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.feedback-item {
  padding: 16px;
}

.feedback-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
  margin-bottom: 10px;
}

.category-badge {
  padding: 4px 10px;
  border-radius: 999px;
  background: #e8f5ee;
  color: #1f6f4a;
  font-size: 11px;
}

.status-badge {
  padding: 4px 10px;
  border-radius: 999px;
  font-size: 11px;
}

.status-pending {
  background: #fff8e6;
  color: #8a6d00;
}

.status-processing {
  background: #e8f1fd;
  color: #2f6ab0;
}

.status-resolved {
  background: #e8f5ee;
  color: #1f6f4a;
}

.status-closed {
  background: #f1f3f5;
  color: #6b7280;
}

.feedback-content {
  display: block;
  font-size: 13px;
  line-height: 1.7;
  color: #1f2933;
  white-space: pre-wrap;
}

.feedback-time {
  display: block;
  margin-top: 8px;
  font-size: 11px;
  color: #9ca3af;
}

.reply-box {
  margin-top: 12px;
  padding: 10px 12px;
  border-radius: 12px;
  background: #e8f5ee;
}

.reply-label {
  display: block;
  margin-bottom: 6px;
  color: #1f6f4a;
  font-size: 11px;
  font-weight: 700;
}

.reply-text {
  display: block;
  font-size: 12px;
  line-height: 1.6;
  color: #1f2933;
  white-space: pre-wrap;
}
</style>
