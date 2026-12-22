<template>
  <view class="page">
    <view class="page-head">
      <text class="page-sub">账号与个人设置</text>
    </view>

    <view class="card profile-card">
      <view class="avatar">{{ avatarText }}</view>
      <view class="profile-main">
        <text class="profile-name">{{ displayName }}</text>
        <text class="profile-username">@{{ auth.user?.username || '—' }}</text>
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
        <text class="info-label">资料与目标</text>
        <text class="info-value muted">v0.5 接入</text>
      </view>
    </view>

    <view class="card action-card">
      <text class="action-title">后续功能</text>
      <text class="action-text">个人资料、BMR/TDEE、营养目标和微信登录将在后续迭代接入。</text>
    </view>

    <button class="logout-button" @click="handleLogout">退出登录</button>
  </view>
</template>

<script setup lang="ts">
import { computed } from 'vue';
import { onShow } from '@dcloudio/uni-app';
import { useAuthStore } from '@/stores/auth';
import { formatDate } from '@/utils/format';

const auth = useAuthStore();

const displayName = computed(() => auth.user?.nickname || auth.user?.username || '同学');
const avatarText = computed(() => displayName.value.slice(0, 1));
const createdAt = computed(() => auth.user?.createdAt || '');

onShow(async () => {
  if (!auth.token) {
    uni.reLaunch({ url: '/pages/login/login' });
    return;
  }
  if (!auth.user) {
    try {
      await auth.fetchMe();
    } catch (error) {
      console.warn('fetchMe failed', error);
    }
  }
});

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
</style>
