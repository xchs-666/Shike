<template>
  <view class="page">
    <view class="page-head">
      <view>
        <text class="page-sub">按日期查看每一餐</text>
      </view>
      <picker mode="date" :value="selectedDate" @change="onDateChange">
        <view class="date-picker">
          <text class="date-picker-value">{{ selectedDate }}</text>
          <text class="date-picker-arrow">▾</text>
        </view>
      </picker>
    </view>

    <view class="summary-row">
      <text>共 {{ total }} 条记录</text>
      <text>合计 {{ formatNumber(totalCalories) }} kcal</text>
    </view>

    <view class="loading-text" v-if="loading">加载中...</view>

    <view class="error-card" v-if="errorMessage">
      <text class="error-text">{{ errorMessage }}</text>
      <text class="retry-text" @click="loadRecords">重试</text>
    </view>

    <view v-if="!loading && !errorMessage && records.length === 0" class="empty-card">
      <text class="empty-title">这一天还没有记录</text>
      <text class="empty-sub">手动添加和拍照识别将在 Iteration 1 接入。</text>
    </view>

    <view class="record-card" v-for="record in records" :key="record.id">
      <view class="record-head">
        <view class="meal-badge">{{ mealLabel(record.mealType) }}</view>
        <text class="record-time">{{ formatTime(record.recordedAt) }}</text>
      </view>
      <view class="record-body">
        <view>
          <text class="record-name">{{ record.foodName }}</text>
          <text class="record-grams">{{ formatNumber(record.grams) }} g</text>
        </view>
        <text class="record-calories">{{ formatNumber(record.calories) }} kcal</text>
      </view>
      <view class="macro-row">
        <text class="macro-item" v-if="record.proteinG !== null">
          蛋白质 {{ formatNumber(record.proteinG, 1) }} g
        </text>
        <text class="macro-item" v-if="record.carbsG !== null">
          碳水 {{ formatNumber(record.carbsG, 1) }} g
        </text>
        <text class="macro-item" v-if="record.fatG !== null">
          脂肪 {{ formatNumber(record.fatG, 1) }} g
        </text>
        <text class="macro-missing" v-if="record.proteinG === null && record.carbsG === null && record.fatG === null">
          暂无宏量营养数据
        </text>
      </view>
    </view>
  </view>
</template>

<script setup lang="ts">
import { computed, ref } from 'vue';
import { onShow } from '@dcloudio/uni-app';
import { recordsApi } from '@/api/records';
import { useAuthStore } from '@/stores/auth';
import type { RecordItem } from '@/types/api';
import { formatNumber, formatTime, mealLabel, todayDateString } from '@/utils/format';

const auth = useAuthStore();
const selectedDate = ref(todayDateString());
const records = ref<RecordItem[]>([]);
const total = ref(0);
const loading = ref(false);
const errorMessage = ref('');

const totalCalories = computed(() =>
  records.value.reduce((sum, record) => sum + Number(record.calories || 0), 0),
);

async function loadRecords() {
  if (!auth.token) {
    uni.reLaunch({ url: '/pages/login/login' });
    return;
  }

  loading.value = true;
  errorMessage.value = '';
  try {
    const items = await recordsApi.listAll(selectedDate.value);
    records.value = items;
    total.value = items.length;
  } catch (error) {
    errorMessage.value = error instanceof Error ? error.message : '加载失败';
  } finally {
    loading.value = false;
  }
}

function onDateChange(event: { detail: { value: string } }) {
  selectedDate.value = event.detail.value;
  loadRecords();
}

onShow(() => {
  loadRecords();
});
</script>

<style>
.page {
  max-width: 480px;
  margin: 0 auto;
  padding: 16px 16px 32px;
}

.page-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  padding: 4px 2px 18px;
}

.page-sub {
  display: block;
  font-size: 13px;
  color: #6b7280;
}

.date-picker {
  display: flex;
  align-items: center;
  gap: 6px;
  padding: 10px 12px;
  border-radius: 12px;
  background: #ffffff;
  border: 1px solid #e5efe9;
}

.date-picker-value {
  font-size: 13px;
  color: #1f6f4a;
  font-weight: 600;
}

.date-picker-arrow {
  font-size: 12px;
  color: #6b7280;
}

.summary-row {
  display: flex;
  justify-content: space-between;
  margin: 4px 2px 12px;
  font-size: 12px;
  color: #6b7280;
}

.loading-text {
  padding: 24px 0;
  text-align: center;
  font-size: 13px;
  color: #6b7280;
}

.empty-card,
.error-card {
  padding: 24px 18px;
  border-radius: 18px;
  background: #ffffff;
  box-shadow: 0 8px 24px rgba(31, 111, 74, 0.06);
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 8px;
}

.empty-title {
  font-size: 15px;
  font-weight: 600;
  color: #374151;
}

.empty-sub {
  font-size: 12px;
  color: #6b7280;
}

.error-text {
  font-size: 13px;
  color: #d9534f;
}

.retry-text {
  font-size: 13px;
  color: #2f9e6e;
  font-weight: 600;
}

.record-card {
  margin-bottom: 12px;
  padding: 16px;
  border-radius: 18px;
  background: #ffffff;
  box-shadow: 0 8px 24px rgba(31, 111, 74, 0.06);
}

.record-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 12px;
}

.meal-badge {
  padding: 5px 9px;
  border-radius: 8px;
  background: #e8f5ee;
  color: #1f6f4a;
  font-size: 11px;
  font-weight: 600;
}

.record-time {
  font-size: 12px;
  color: #9ca3af;
}

.record-body {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 12px;
}

.record-name {
  display: block;
  font-size: 17px;
  font-weight: 700;
  color: #1f2933;
}

.record-grams {
  display: block;
  margin-top: 4px;
  font-size: 12px;
  color: #6b7280;
}

.record-calories {
  font-size: 16px;
  font-weight: 700;
  color: #1f6f4a;
  white-space: nowrap;
}

.macro-row {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-top: 14px;
  padding-top: 12px;
  border-top: 1px solid #eef5f1;
}

.macro-item {
  font-size: 11px;
  color: #4b5563;
}

.macro-missing {
  font-size: 11px;
  color: #9ca3af;
}
</style>
