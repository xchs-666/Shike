<template>
  <view class="page">
    <view class="page-head">
      <text class="page-sub">把每天的真实记录，变成看得懂的趋势</text>
    </view>

    <view class="card ai-card" @click="goConsult">
      <view class="ai-icon">AI</view>
      <view class="ai-main">
        <text class="ai-title">AI 营养师</text>
        <text class="ai-desc">按今日摄入与基础代谢，查看维持 / 减肥 / 增肌运动方案</text>
      </view>
      <text class="ai-arrow">→</text>
    </view>

    <view class="card placeholder-card">
      <view class="circle-icon">温</view>
      <text class="placeholder-title">分析模块将在 v0.5 上线</text>
      <text class="placeholder-sub">
        每日热量环、三大营养素进度、最近 7 天周报会在这里展示。当前可以先使用上方 AI 营养师查看今日运动建议。
      </text>
    </view>

    <view class="card note-card">
      <text class="note-title">数据口径提示</text>
      <text class="note-text">
        热量由后端按每 100g 数据和克数计算。百度菜品识别目前不提供蛋白质、碳水、脂肪，缺失时页面会明确标注，不会编造数值。
      </text>
    </view>
  </view>
</template>

<script setup lang="ts">
import { onShow } from '@dcloudio/uni-app';
import { useAuthStore } from '@/stores/auth';

const auth = useAuthStore();

onShow(() => {
  if (!auth.token) {
    uni.reLaunch({ url: '/pages/login/login' });
  }
});

function goConsult() {
  uni.navigateTo({ url: '/pages/consult/consult' });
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

.ai-card {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-bottom: 14px;
  padding: 16px;
}

.ai-icon {
  width: 44px;
  height: 44px;
  border-radius: 14px;
  background: #e8f5ee;
  color: #1f6f4a;
  font-size: 15px;
  font-weight: 800;
  display: flex;
  align-items: center;
  justify-content: center;
}

.ai-main {
  flex: 1;
  min-width: 0;
}

.ai-title {
  display: block;
  font-size: 15px;
  font-weight: 700;
  color: #1f2933;
}

.ai-desc {
  display: block;
  margin-top: 4px;
  font-size: 12px;
  line-height: 1.5;
  color: #6b7280;
}

.ai-arrow {
  flex-shrink: 0;
  font-size: 18px;
  color: #2f9e6e;
}

.placeholder-card {
  padding: 32px 24px;
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 12px;
  text-align: center;
}

.circle-icon {
  width: 62px;
  height: 62px;
  border-radius: 50%;
  background: #e8f5ee;
  color: #1f6f4a;
  font-size: 22px;
  font-weight: 800;
  display: flex;
  align-items: center;
  justify-content: center;
}

.placeholder-title {
  font-size: 16px;
  font-weight: 700;
  color: #1f2933;
}

.placeholder-sub {
  font-size: 13px;
  line-height: 1.7;
  color: #6b7280;
}

.note-card {
  margin-top: 14px;
  padding: 18px;
}

.note-title {
  display: block;
  font-size: 13px;
  font-weight: 700;
  color: #1f6f4a;
}

.note-text {
  display: block;
  margin-top: 8px;
  font-size: 12px;
  line-height: 1.7;
  color: #6b7280;
}
</style>
