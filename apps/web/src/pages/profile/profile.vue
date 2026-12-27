<template>
  <view class="page">
    <view class="page-head">
      <text class="page-sub">账号与个人设置</text>
    </view>

    <view class="card profile-card">
      <view class="avatar avatar-click" @click="goProfileEdit">
        <image
          v-if="avatarSrc"
          class="avatar-image"
          :src="avatarSrc"
          mode="aspectFill"
        />
        <text v-else>{{ avatarText }}</text>
      </view>
      <view class="profile-main">
        <text class="profile-name">{{ displayName }}</text>
        <text class="profile-username">@{{ auth.user?.username || '—' }}</text>
        <text class="profile-hint">点击头像编辑个人资料</text>
      </view>
    </view>

    <view class="card energy-card">
      <view class="form-head">
        <view>
          <text class="form-title">能量估算</text>
          <text class="form-sub">Mifflin-St Jeor 公式 · 修改资料后点击刷新</text>
        </view>
        <view class="energy-actions">
          <text class="status-badge" :class="{ complete: energyReady }">
            {{ energyLoading ? '计算中' : energyError ? '加载失败' : energyReady ? '已计算' : '待补全' }}
          </text>
          <view
            class="refresh-button"
            :class="{ disabled: energyLoading }"
            @click="handleRefreshEnergy"
          >
            <text class="refresh-icon">↻</text>
            <text class="refresh-text">{{ energyLoading ? '刷新中' : '刷新' }}</text>
          </view>
        </view>
      </view>

      <view v-if="energyError" class="profile-error">
        <text class="error-text">{{ energyError }}</text>
        <text class="link-text" @click="handleRefreshEnergy">重试</text>
      </view>

      <view v-else-if="energyLoading && !energy" class="energy-loading">正在计算...</view>

      <view v-else-if="energy && energy.profileComplete" class="energy-body">
        <view class="energy-grid">
          <view class="energy-item">
            <text class="energy-label">基础代谢 BMR</text>
            <text class="energy-value">{{ formatNumber(energy.bmr, 0) }}</text>
            <text class="energy-unit">kcal / 天</text>
          </view>
          <view class="energy-item">
            <text class="energy-label">每日总消耗 TDEE</text>
            <text class="energy-value">{{ formatNumber(energy.tdee, 0) }}</text>
            <text class="energy-unit">kcal / 天</text>
          </view>
        </view>

        <view class="recommended-box" v-if="energy.recommended">
          <view class="recommended-row">
            <text class="recommended-label">推荐每日摄入</text>
            <text class="recommended-value">
              {{ formatNumber(energy.recommended.calories, 0) }} kcal
            </text>
          </view>
          <view class="energy-macro-row">
            <text class="energy-macro">蛋白质 {{ formatNumber(energy.recommended.protein, 1) }} g</text>
            <text class="energy-macro">碳水 {{ formatNumber(energy.recommended.carbs, 1) }} g</text>
            <text class="energy-macro">脂肪 {{ formatNumber(energy.recommended.fat, 1) }} g</text>
          </view>
          <text class="floor-hint" v-if="energy.calorieFloorApplied">
            推荐摄入已按保护下限调整（女性 1200 kcal / 男性 1500 kcal）。
          </text>
        </view>

        <text class="energy-note">
          BMR 使用 Mifflin-St Jeor 公式估算，TDEE = BMR × 活动系数。结果仅作健康参考，不构成医疗建议。
        </text>
      </view>

      <view v-else class="energy-empty">
        <text class="energy-empty-title">资料不完整，暂无法计算</text>
        <text class="energy-empty-sub">点击上方头像完善性别、出生日期、身高和体重后即可计算。</text>
      </view>
    </view>

    <view class="card info-card">
      <view class="info-row">
        <text class="info-label">账号 ID</text>
        <text class="info-value">{{ auth.user?.id ?? '—' }}</text>
      </view>
      <view class="info-row">
        <text class="info-label">加入时间</text>
        <text class="info-value">{{ createdAt ? formatDate(createdAt) : '—' }}</text>
      </view>
      <view class="info-row">
        <text class="info-label">资料状态</text>
        <text class="info-value" :class="{ muted: !profileComplete }">
          {{ profileLoading ? '加载中' : profileError ? '加载失败' : profileComplete ? '已完善' : '待完善' }}
        </text>
      </view>
    </view>

    <view class="card feedback-card" @click="goGoals">
      <view class="feedback-copy">
        <text class="feedback-title">营养目标</text>
        <text class="feedback-sub">查看或调整每日热量与蛋白质、碳水、脂肪目标。</text>
      </view>
      <text class="feedback-arrow">→</text>
    </view>

    <view class="card feedback-card" @click="goFeedback">
      <view class="feedback-copy">
        <text class="feedback-title">意见反馈</text>
        <text class="feedback-sub">遇到问题或有建议？告诉我们，我们会及时处理。</text>
      </view>
      <text class="feedback-arrow">→</text>
    </view>

    <button class="logout-button" @click="handleLogout">退出登录</button>
  </view>
</template>

<script setup lang="ts">
import { computed, ref } from 'vue';
import { onShow } from '@dcloudio/uni-app';
import { goalsApi } from '@/api/goals';
import { profileApi } from '@/api/profile';
import { useAuthStore } from '@/stores/auth';
import type { GoalData } from '@/types/api';
import { resolveAvatarUrl } from '@/utils/avatar';
import { formatDate, formatNumber } from '@/utils/format';

const auth = useAuthStore();
const profileComplete = ref(false);
const profileLoading = ref(false);
const profileError = ref('');
const energy = ref<GoalData | null>(null);
const energyLoading = ref(false);
const energyError = ref('');

const displayName = computed(() => auth.user?.nickname || auth.user?.username || '同学');
const avatarText = computed(() => displayName.value.slice(0, 1));
const avatarSrc = computed(() => resolveAvatarUrl(auth.user?.avatarUrl));
const createdAt = computed(() => auth.user?.createdAt || '');
const energyReady = computed(() => Boolean(energy.value?.profileComplete));

async function loadProfileStatus() {
  if (profileLoading.value) {
    return;
  }
  profileLoading.value = true;
  profileError.value = '';
  try {
    const data = await profileApi.get();
    profileComplete.value = data.profileComplete;
  } catch (error) {
    profileError.value = error instanceof Error ? error.message : '资料状态加载失败';
  } finally {
    profileLoading.value = false;
  }
}

async function loadEnergy() {
  if (energyLoading.value) {
    return;
  }
  energyLoading.value = true;
  energyError.value = '';
  try {
    energy.value = await goalsApi.get();
  } catch (error) {
    energyError.value = error instanceof Error ? error.message : '能量估算加载失败';
  } finally {
    energyLoading.value = false;
  }
}

onShow(async () => {
  if (!auth.token) {
    uni.reLaunch({ url: '/pages/login/login' });
    return;
  }
  try {
    await auth.fetchMe();
  } catch (error) {
    console.warn('fetchMe failed', error);
    if (!auth.user) {
      return;
    }
  }
  await Promise.all([loadProfileStatus(), loadEnergy()]);
});

async function handleRefreshEnergy() {
  if (energyLoading.value) {
    return;
  }
  await Promise.all([loadProfileStatus(), loadEnergy()]);
  if (!energyError.value) {
    uni.showToast({ title: '已刷新', icon: 'none' });
  }
}

function goProfileEdit() {
  uni.navigateTo({ url: '/pages/profile-edit/profile-edit' });
}

function goGoals() {
  uni.navigateTo({ url: '/pages/goals/goals' });
}

function goFeedback() {
  uni.navigateTo({ url: '/pages/feedback/feedback' });
}

function handleLogout() {
  uni.showModal({
    title: '退出登录',
    content: '确定要退出当前账号吗？',
    success: async (result) => {
      if (!result.confirm) {
        return;
      }
      try {
        await auth.logout();
      } finally {
        uni.reLaunch({ url: '/pages/login/login' });
      }
    },
  });
}
</script>

<style>
.page {
  max-width: 480px;
  margin: 0 auto;
  padding: 16px 16px 32px;
}

.page-head {
  padding: 4px 2px 18px;
}

.page-sub {
  display: block;
  font-size: 13px;
  color: #6b7280;
}

.card {
  background: #ffffff;
  border-radius: 20px;
  box-shadow: 0 8px 24px rgba(31, 111, 74, 0.06);
}

.profile-card {
  display: flex;
  align-items: center;
  gap: 16px;
  padding: 22px 18px;
}

.avatar {
  width: 62px;
  height: 62px;
  border-radius: 50%;
  background: linear-gradient(135deg, #e8f5ee, #cdebd9);
  color: #1f6f4a;
  font-size: 24px;
  font-weight: 800;
  display: flex;
  align-items: center;
  justify-content: center;
}

.profile-main {
  display: flex;
  flex-direction: column;
  gap: 5px;
}

.profile-name {
  font-size: 20px;
  font-weight: 700;
  color: #1f2933;
}

.profile-username {
  font-size: 13px;
  color: #6b7280;
}

.form-card {
  margin-top: 14px;
  padding: 18px;
}

.form-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 12px;
}

.form-title {
  display: block;
  font-size: 16px;
  font-weight: 700;
  color: #1f2933;
}

.form-sub {
  display: block;
  margin-top: 4px;
  font-size: 12px;
  line-height: 1.5;
  color: #6b7280;
}

.status-badge {
  flex-shrink: 0;
  padding: 5px 10px;
  border-radius: 999px;
  background: #f3f4f6;
  color: #6b7280;
  font-size: 11px;
  font-weight: 600;
}

.status-badge.complete {
  background: #e8f5ee;
  color: #1f6f4a;
}

.profile-error {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
  margin-top: 12px;
  padding: 10px 12px;
  border-radius: 12px;
  background: #fdf3f2;
}

.error-text {
  font-size: 13px;
  color: #b03a35;
}

.link-text {
  font-size: 12px;
  font-weight: 600;
  color: #2f9e6e;
}

.field-row {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 12px 0;
  border-bottom: 1px solid #eef5f1;
}

.field-row:last-of-type {
  border-bottom: none;
}

.field-label {
  width: 86px;
  flex-shrink: 0;
  font-size: 14px;
  color: #4b5563;
}

.field-control {
  flex: 1;
  min-width: 0;
  display: flex;
  justify-content: flex-end;
}

.date-field {
  align-items: center;
  gap: 8px;
}

.field-picker {
  display: block;
  width: 100%;
  min-width: 0;
}

.date-field .field-picker {
  flex: 1;
}

.picker-box {
  width: 100%;
  height: 42px;
  padding: 0 12px;
  box-sizing: border-box;
  border-radius: 12px;
  background: #f7fbf9;
  border: 1px solid #e5efe9;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
}

.picker-text {
  flex: 1;
  min-width: 0;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  font-size: 14px;
  color: #1f2933;
}

.picker-text.placeholder {
  color: #9ca3af;
}

.picker-arrow {
  flex-shrink: 0;
  font-size: 12px;
  color: #6b7280;
}

.input-box {
  width: 100%;
  height: 42px;
  padding: 0 12px;
  box-sizing: border-box;
  border-radius: 12px;
  background: #f7fbf9;
  border: 1px solid #e5efe9;
  font-size: 14px;
  color: #1f2933;
}

.clear-link {
  flex-shrink: 0;
  font-size: 12px;
  font-weight: 600;
  color: #2f9e6e;
}

.form-hint {
  display: block;
  margin: 10px 0 0;
  font-size: 12px;
  line-height: 1.6;
  color: #6b7280;
}

.save-button {
  width: 100%;
  height: 46px;
  margin: 16px 0 0;
  padding: 0;
  border-radius: 999px;
  background: #2f9e6e;
  color: #ffffff;
  font-size: 15px;
  font-weight: 600;
  line-height: 46px;
}

.save-button[disabled] {
  opacity: 0.7;
}

.energy-card {
  margin-top: 14px;
  padding: 18px;
}

.energy-actions {
  flex-shrink: 0;
  display: flex;
  align-items: center;
  gap: 8px;
}

.refresh-button {
  display: flex;
  align-items: center;
  gap: 4px;
  padding: 6px 10px;
  border-radius: 999px;
  background: #f0f9f4;
  border: 1px solid #cfe8da;
  color: #1f6f4a;
  font-size: 11px;
  font-weight: 600;
  line-height: 1;
  cursor: pointer;
}

.refresh-button.disabled {
  opacity: 0.6;
}

.refresh-icon {
  font-size: 14px;
  line-height: 1;
}

.refresh-text {
  line-height: 1;
}

.energy-loading {
  margin-top: 14px;
  font-size: 13px;
  color: #6b7280;
}

.energy-body {
  margin-top: 14px;
}

.energy-grid {
  display: flex;
  gap: 12px;
}

.energy-item {
  flex: 1;
  min-width: 0;
  padding: 14px 12px;
  border-radius: 14px;
  background: #f7fbf9;
  border: 1px solid #e5efe9;
}

.energy-label {
  display: block;
  font-size: 12px;
  color: #6b7280;
}

.energy-value {
  display: block;
  margin-top: 6px;
  font-size: 24px;
  font-weight: 800;
  line-height: 1.2;
  color: #1f6f4a;
}

.energy-unit {
  display: block;
  margin-top: 2px;
  font-size: 11px;
  color: #9ca3af;
}

.recommended-box {
  margin-top: 12px;
  padding: 12px;
  border-radius: 14px;
  background: #f0f9f4;
}

.recommended-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
}

.recommended-label {
  font-size: 13px;
  color: #4b5563;
}

.recommended-value {
  font-size: 16px;
  font-weight: 700;
  color: #1f6f4a;
}

.energy-macro-row {
  display: flex;
  flex-wrap: wrap;
  gap: 8px 12px;
  margin-top: 8px;
}

.energy-macro {
  font-size: 12px;
  color: #4b5563;
}

.floor-hint {
  display: block;
  margin-top: 8px;
  font-size: 11px;
  line-height: 1.5;
  color: #b07b2c;
}

.energy-note {
  display: block;
  margin-top: 12px;
  font-size: 11px;
  line-height: 1.6;
  color: #9ca3af;
}

.energy-empty {
  margin-top: 14px;
  padding: 14px;
  border-radius: 14px;
  background: #f7fbf9;
}

.energy-empty-title {
  display: block;
  font-size: 13px;
  font-weight: 600;
  color: #374151;
}

.energy-empty-sub {
  display: block;
  margin-top: 4px;
  font-size: 12px;
  line-height: 1.5;
  color: #6b7280;
}

.info-card {
  margin-top: 14px;
  padding: 6px 18px;
}

.info-row {
  display: flex;
  justify-content: space-between;
  padding: 14px 0;
  border-bottom: 1px solid #eef5f1;
}

.info-row:last-child {
  border-bottom: none;
}

.info-label {
  font-size: 14px;
  color: #4b5563;
}

.info-value {
  font-size: 14px;
  color: #1f2933;
}

.info-value.muted {
  color: #9ca3af;
}

.action-card {
  margin-top: 14px;
  padding: 18px;
}

.action-title {
  display: block;
  font-size: 14px;
  font-weight: 700;
  color: #1f6f4a;
}

.action-text {
  display: block;
  margin-top: 8px;
  font-size: 12px;
  line-height: 1.7;
  color: #6b7280;
}

.feedback-card {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  margin-top: 14px;
  padding: 18px;
}

.feedback-copy {
  flex: 1;
  min-width: 0;
}

.feedback-title {
  display: block;
  font-size: 14px;
  font-weight: 700;
  color: #1f6f4a;
}

.feedback-sub {
  display: block;
  margin-top: 8px;
  font-size: 12px;
  line-height: 1.7;
  color: #6b7280;
}

.feedback-arrow {
  flex: 0 0 auto;
  color: #2f9e6e;
  font-size: 18px;
}

.logout-button {
  width: 100%;
  height: 46px;
  margin-top: 22px;
  border-radius: 999px;
  background: #ffffff;
  color: #d9534f;
  border: 1px solid #f3d4d2;
  font-size: 15px;
  line-height: 46px;
}

.avatar {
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

.profile-hint {
  display: block;
  margin-top: 4px;
  font-size: 11px;
  color: #2f9e6e;
}
</style>
