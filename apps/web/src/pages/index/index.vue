<template>
  <view class="page">
    <view class="top-row">
      <view>
        <text class="greeting">{{ greeting }}，{{ displayName }}</text>
        <text class="date-text">{{ todayLabel }}</text>
      </view>
      <view class="avatar avatar-click" @click="goProfileEdit">
        <image
          v-if="avatarSrc"
          class="avatar-image"
          :src="avatarSrc"
          mode="aspectFill"
        />
        <text v-else>{{ avatarText }}</text>
      </view>
    </view>

    <view class="hero-card">
      <text class="hero-label">今日已记录</text>
      <view class="hero-number-row">
        <text class="hero-number">{{ records.length }}</text>
        <text class="hero-unit">条</text>
      </view>
      <text class="hero-sub">
        共 {{ formatNumber(totalCalories) }} kcal · {{ mealCount }} 个餐次
      </text>
      <view class="hero-action" @click="goRecords">查看全部记录 →</view>
    </view>

    <view class="quick-grid">
      <view class="quick-card primary" @click="goRecognition">
        <text class="quick-title">导入照片</text>
        <text class="quick-sub">AI 识别候选 + 人工确认</text>
      </view>
      <view class="quick-card" @click="goAdvice">
        <text class="quick-title">今日建议</text>
        <text class="quick-sub">摄入 − BMR 运动方案</text>
      </view>
    </view>

    <view class="goal-entry" @click="goGoals">
      <view class="goal-entry-icon">营</view>
      <view class="goal-entry-main">
        <text class="goal-entry-title">手动营养目标</text>
        <text class="goal-entry-sub">设置每日热量与蛋白质 / 碳水 / 脂肪目标</text>
      </view>
      <text class="goal-entry-arrow">→</text>
    </view>

    <view class="goal-entry guideline-entry" @click="goGuideline">
      <view class="goal-entry-icon guideline-icon">塔</view>
      <view class="goal-entry-main">
        <text class="goal-entry-title">中国居民膳食指南</text>
        <text class="goal-entry-sub">查看膳食宝塔 · AI 分析今日营养缺口</text>
      </view>
      <text class="goal-entry-arrow guideline-arrow">→</text>
    </view>

    <view class="card error-card" v-if="errorMessage">
      <text class="error-text">{{ errorMessage }}</text>
      <text class="retry-text" @click="loadRecords">重试</text>
    </view>

  </view>
</template>

<script setup lang="ts">
import { computed, ref } from 'vue';
import { onShow } from '@dcloudio/uni-app';
import { recordsApi } from '@/api/records';
import { useAuthStore } from '@/stores/auth';
import type { RecordItem } from '@/types/api';
import { resolveAvatarUrl } from '@/utils/avatar';
import { formatNumber, todayDateString } from '@/utils/format';

const auth = useAuthStore();
const records = ref<RecordItem[]>([]);
const errorMessage = ref('');

const greeting = computed(() => {
  const hour = new Date().getHours();
  if (hour < 11) {
    return '早上好';
  }
  if (hour < 14) {
    return '中午好';
  }
  if (hour < 18) {
    return '下午好';
  }
  return '晚上好';
});

const displayName = computed(() => auth.user?.nickname || auth.user?.username || '同学');
const avatarText = computed(() => displayName.value.slice(0, 1));
const avatarSrc = computed(() => resolveAvatarUrl(auth.user?.avatarUrl));
const todayLabel = computed(() => {
  const now = new Date();
  return `${now.getMonth() + 1} 月 ${now.getDate()} 日`;
});

const totalCalories = computed(() =>
  records.value.reduce((sum, record) => sum + Number(record.calories || 0), 0),
);
const mealCount = computed(() => new Set(records.value.map((record) => record.mealType)).size);
async function loadRecords() {
  if (!auth.token) {
    uni.reLaunch({ url: '/pages/login/login' });
    return;
  }

  errorMessage.value = '';
  try {
    if (!auth.user) {
      await auth.fetchMe();
    }
    records.value = await recordsApi.listAll(todayDateString());
  } catch (error) {
    errorMessage.value = error instanceof Error ? error.message : '加载失败';
  }
}

onShow(() => {
  loadRecords();
});

function goRecords() {
  uni.switchTab({ url: '/pages/records/records' });
}

function goRecognition() {
  uni.navigateTo({ url: '/pages/recognition/recognition' });
}

function goAdvice() {
  uni.navigateTo({ url: '/pages/consult/consult' });
}

function goGoals() {
  uni.navigateTo({ url: '/pages/goals/goals?mode=manual' });
}

function goGuideline() {
  uni.navigateTo({ url: '/pages/guideline/guideline' });
}

function goProfileEdit() {
  uni.navigateTo({ url: '/pages/profile-edit/profile-edit' });
}
</script>

<style>
.page {
  max-width: 480px;
  margin: 0 auto;
  padding: 16px 16px 32px;
}

.top-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 4px 2px 18px;
}

.greeting {
  display: block;
  font-size: 22px;
  font-weight: 700;
  color: #1f2933;
}

.date-text {
  display: block;
  margin-top: 5px;
  font-size: 13px;
  color: #6b7280;
}

.avatar {
  width: 44px;
  height: 44px;
  border-radius: 50%;
  background: #e8f5ee;
  color: #1f6f4a;
  font-size: 18px;
  font-weight: 700;
  display: flex;
  align-items: center;
  justify-content: center;
  overflow: hidden;
  flex-shrink: 0;
}

.avatar-click {
  cursor: pointer;
}

.avatar-image {
  width: 100%;
  height: 100%;
  display: block;
}

.hero-card {
  padding: 22px 22px 18px;
  border-radius: 24px;
  background: linear-gradient(135deg, #2f9e6e 0%, #1f6f4a 100%);
  color: #ffffff;
  box-shadow: 0 14px 30px rgba(31, 111, 74, 0.22);
}

.hero-label {
  font-size: 13px;
  opacity: 0.86;
}

.hero-number-row {
  display: flex;
  align-items: baseline;
  gap: 6px;
  margin-top: 4px;
}

.hero-number {
  font-size: 50px;
  line-height: 1.05;
  font-weight: 800;
}

.hero-unit {
  font-size: 15px;
  opacity: 0.9;
}

.hero-sub {
  display: block;
  margin-top: 8px;
  font-size: 14px;
  opacity: 0.9;
}

.hero-action {
  margin-top: 18px;
  padding-top: 14px;
  border-top: 1px solid rgba(255, 255, 255, 0.22);
  font-size: 13px;
  font-weight: 600;
}

.quick-grid {
  display: flex;
  gap: 12px;
  margin-top: 16px;
}

.quick-card {
  flex: 1;
  padding: 16px;
  border-radius: 18px;
  background: #ffffff;
  border: 1px solid #e5efe9;
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.quick-card.primary {
  background: #f0f9f4;
  border-color: #cfe8da;
}

.quick-title {
  font-size: 15px;
  font-weight: 700;
  color: #1f2933;
}

.quick-sub {
  font-size: 11px;
  color: #6b7280;
}

.goal-entry {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-top: 16px;
  padding: 16px;
  border-radius: 18px;
  border: 1px solid #cfe8da;
  background: #f0f9f4;
  cursor: pointer;
}

.goal-entry-icon {
  width: 38px;
  height: 38px;
  border-radius: 12px;
  background: #2f9e6e;
  color: #ffffff;
  font-size: 16px;
  font-weight: 700;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
}

.goal-entry-main {
  flex: 1;
  min-width: 0;
}

.goal-entry-title {
  display: block;
  font-size: 15px;
  font-weight: 700;
  color: #1f2933;
}

.goal-entry-sub {
  display: block;
  margin-top: 4px;
  font-size: 11px;
  line-height: 1.5;
  color: #6b7280;
}

.goal-entry-arrow {
  color: #2f9e6e;
  font-size: 18px;
  flex-shrink: 0;
}

.guideline-entry {
  margin-top: 12px;
  border-color: #f0dfc2;
  background: #fff9ef;
}

.guideline-icon {
  background: #d99a35;
}

.guideline-arrow {
  color: #d99a35;
}

.section-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin: 22px 2px 10px;
}

.section-title {
  font-size: 17px;
  font-weight: 700;
  color: #1f2933;
}

.section-link {
  font-size: 13px;
  color: #2f9e6e;
}

.card {
  background: #ffffff;
  border-radius: 18px;
  box-shadow: 0 8px 24px rgba(31, 111, 74, 0.06);
}

.record-preview {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 16px;
}

.meal-badge {
  padding: 5px 9px;
  border-radius: 8px;
  background: #e8f5ee;
  color: #1f6f4a;
  font-size: 11px;
  font-weight: 600;
  white-space: nowrap;
}

.record-main {
  flex: 1;
  min-width: 0;
}

.record-name {
  display: block;
  font-size: 15px;
  font-weight: 600;
  color: #1f2933;
}

.record-meta {
  display: block;
  margin-top: 4px;
  font-size: 12px;
  color: #6b7280;
}

.record-calories {
  font-size: 14px;
  font-weight: 700;
  color: #1f6f4a;
  white-space: nowrap;
}

.empty-card,
.error-card {
  padding: 22px 18px;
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

.dev-note {
  display: block;
  margin-top: 22px;
  text-align: center;
  font-size: 11px;
  line-height: 1.6;
  color: #9ca3af;
}
</style>
