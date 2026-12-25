<template>
  <view class="page">
    <view class="intro">
      <text class="intro-title">AI 营养师</text>
      <text class="intro-sub">用「今日摄入 − 基础代谢」计算能量差额，再换算成今天可执行的运动方案。</text>
    </view>

    <view v-if="loading" class="card state-card">
      <text class="state-text">正在读取今日饮食记录并计算…</text>
    </view>

    <view v-else-if="errorMessage" class="card state-card error-card">
      <text class="error-text">{{ errorMessage }}</text>
      <text class="retry-text" @click="loadAdvice">重试</text>
    </view>

    <template v-else-if="advice">
      <view class="hero-card">
        <view class="hero-head">
          <text class="hero-title">今日能量</text>
          <text class="hero-date">{{ advice.date }}</text>
        </view>
        <view class="hero-grid">
          <view class="hero-item">
            <text class="hero-label">记录摄入</text>
            <text class="hero-value">
              {{ formatNumber(advice.intakeCalories, 0) }}<text class="hero-unit"> kcal</text>
            </text>
            <text class="hero-sub">{{ advice.recordCount }} 条记录</text>
          </view>
          <view class="hero-item">
            <text class="hero-label">基础代谢 BMR</text>
            <text class="hero-value">
              {{ formatNumber(advice.bmr, 0) }}<text class="hero-unit"> kcal</text>
            </text>
            <text class="hero-sub" v-if="advice.tdee">
              TDEE {{ formatNumber(advice.tdee, 0) }} kcal
            </text>
          </view>
        </view>
        <view class="net-row">
          <text class="net-label">摄入 − 基础代谢</text>
          <text class="net-value">{{ formatNumber(advice.intakeMinusBmr, 0) }} kcal</text>
        </view>
        <text class="hero-note">
          基础代谢是维持呼吸、心跳等生命体征所需的最低热量；运动方案按这一差额与三种目标计算。
        </text>
      </view>

      <view class="mode-tabs">
        <view
          v-for="mode in advice.modes"
          :key="mode.mode"
          class="mode-tab"
          :class="{ active: selectedMode === mode.mode }"
          @click="selectMode(mode.mode)"
        >
          {{ mode.title }}
        </view>
      </view>

      <view v-if="currentMode" class="card mode-card">
        <view class="mode-head">
          <text class="mode-title">{{ currentMode.title }}</text>
          <text class="mode-badge" :class="{ ready: currentMode.available }">
            {{ currentMode.available ? '今日方案' : advice.profileComplete ? '待记录' : '待完善' }}
          </text>
        </view>

        <view v-if="!currentMode.available" class="unavailable-box">
          <text class="mode-summary">{{ currentMode.summary }}</text>
          <view class="notice-button" @click="handleUnavailableAction">
            {{ advice.profileComplete ? '去首页记录一餐' : '去「我的」完善资料' }}
          </view>
        </view>

        <template v-else>
            <view class="stat-grid">
              <view class="stat-box">
                <text class="stat-label">目标摄入</text>
                <text class="stat-value">
                  {{ formatNumber(currentMode.targetCalories, 0) }}<text class="stat-unit"> kcal</text>
                </text>
              </view>
              <view class="stat-box">
                <text class="stat-label">{{ gapLabel }}</text>
                <text class="stat-value" :class="{ over: (currentMode.intakeGapKcal ?? 0) < 0 }">
                  {{ gapAmount }}<text class="stat-unit"> kcal</text>
                </text>
              </view>
              <view class="stat-box" v-if="showBurnTarget">
                <text class="stat-label">
                  {{ currentMode.mode === 'GAIN' ? '额外有氧消耗' : '建议运动消耗' }}
                </text>
                <text class="stat-value">
                  {{ formatNumber(currentMode.exerciseBurnTargetKcal, 0) }}<text class="stat-unit"> kcal</text>
                </text>
              </view>
            </view>

            <text class="mode-summary">{{ currentMode.summary }}</text>
            <text class="weekly-plan" v-if="currentMode.weeklyPlan">{{ currentMode.weeklyPlan }}</text>

            <view class="exercise-list" v-if="currentMode.exercises.length">
              <view
                class="exercise-card"
                v-for="exercise in currentMode.exercises"
                :key="exercise.name"
              >
                <view class="exercise-top">
                  <text class="exercise-name">{{ exercise.name }}</text>
                  <view class="exercise-badges">
                    <text class="badge">{{ kindLabel(exercise.kind) }}</text>
                    <text class="badge" :class="'intensity-' + exercise.intensity.toLowerCase()">
                      {{ intensityLabel(exercise.intensity) }}
                    </text>
                  </view>
                </view>
                <view class="exercise-meta">
                  <text class="meta-pill">约 {{ exercise.durationMinutes }} 分钟</text>
                  <text class="meta-pill">约消耗 {{ exercise.estimatedBurnKcal }} kcal</text>
                  <text class="meta-frequency">{{ exercise.frequency }}</text>
                </view>
                <text class="exercise-desc">{{ exercise.description }}</text>
              </view>
            </view>
        </template>
      </view>

      <view class="card disclaimer-card" v-if="advice.disclaimer">
        <text class="disclaimer-text">{{ advice.disclaimer }}</text>
      </view>
    </template>
  </view>
</template>

<script setup lang="ts">
import { computed, ref } from 'vue';
import { onShow } from '@dcloudio/uni-app';
import { consultApi } from '@/api/consult';
import { useAuthStore } from '@/stores/auth';
import type {
  ConsultAdvice,
  ConsultModeAdvice,
  ExerciseIntensity,
  ExerciseKind,
  GoalType,
} from '@/types/api';
import { formatNumber } from '@/utils/format';

const auth = useAuthStore();
const advice = ref<ConsultAdvice | null>(null);
const loading = ref(false);
const errorMessage = ref('');
const selectedMode = ref<GoalType>('MAINTAIN');

const currentMode = computed<ConsultModeAdvice | null>(() => {
  if (!advice.value) {
    return null;
  }
  return (
    advice.value.modes.find((mode) => mode.mode === selectedMode.value) ||
    advice.value.modes[0] ||
    null
  );
});

const gapLabel = computed(() => ((currentMode.value?.intakeGapKcal ?? 0) >= 0 ? '还可摄入' : '已超出'));
const gapAmount = computed(() => Math.abs(currentMode.value?.intakeGapKcal ?? 0));
const showBurnTarget = computed(() => {
  const mode = currentMode.value;
  return Boolean(
    mode &&
      mode.available &&
      mode.exerciseBurnTargetKcal !== null &&
      mode.exerciseBurnTargetKcal > 0,
  );
});

const kindLabels: Record<ExerciseKind, string> = {
  CARDIO: '有氧',
  STRENGTH: '力量',
  MOBILITY: '恢复',
};

const intensityLabels: Record<ExerciseIntensity, string> = {
  LOW: '低强度',
  MODERATE: '中等强度',
  HIGH: '高强度',
};

function kindLabel(kind: ExerciseKind): string {
  return kindLabels[kind] || kind;
}

function intensityLabel(intensity: ExerciseIntensity): string {
  return intensityLabels[intensity] || intensity;
}

function selectMode(mode: GoalType) {
  selectedMode.value = mode;
}

function goProfile() {
  uni.switchTab({ url: '/pages/profile/profile' });
}

function goHome() {
  uni.switchTab({ url: '/pages/index/index' });
}

function handleUnavailableAction() {
  if (advice.value?.profileComplete) {
    goHome();
    return;
  }
  goProfile();
}

async function loadAdvice() {
  if (loading.value) {
    return;
  }
  if (!auth.token) {
    uni.reLaunch({ url: '/pages/login/login' });
    return;
  }
  loading.value = true;
  errorMessage.value = '';
  try {
    const data = await consultApi.advice();
    advice.value = data;
    selectedMode.value = data.defaultMode;
  } catch (error) {
    errorMessage.value = error instanceof Error ? error.message : '加载 AI 营养师建议失败';
  } finally {
    loading.value = false;
  }
}

onShow(() => {
  loadAdvice();
});
</script>

<style>
.page {
  max-width: 480px;
  margin: 0 auto;
  padding: 16px 16px 32px;
}

.intro {
  padding: 4px 2px 14px;
}

.intro-title {
  display: block;
  font-size: 22px;
  font-weight: 700;
  color: #1f2933;
}

.intro-sub {
  display: block;
  margin-top: 6px;
  font-size: 12px;
  line-height: 1.6;
  color: #6b7280;
}

.card {
  background: #ffffff;
  border-radius: 20px;
  box-shadow: 0 8px 24px rgba(31, 111, 74, 0.06);
}

.state-card {
  padding: 28px 20px;
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 10px;
}

.state-text {
  font-size: 13px;
  color: #6b7280;
}

.error-card {
  background: #fdf3f2;
}

.error-text {
  font-size: 13px;
  color: #b03a35;
}

.retry-text {
  font-size: 13px;
  font-weight: 600;
  color: #2f9e6e;
}

.hero-card {
  margin-top: 0;
  padding: 20px 18px 16px;
  border-radius: 24px;
  background: linear-gradient(135deg, #2f9e6e 0%, #1f6f4a 100%);
  color: #ffffff;
  box-shadow: 0 14px 30px rgba(31, 111, 74, 0.2);
}

.hero-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.hero-title {
  font-size: 14px;
  font-weight: 600;
}

.hero-date {
  font-size: 11px;
  opacity: 0.8;
}

.hero-grid {
  display: flex;
  gap: 12px;
  margin-top: 16px;
}

.hero-item {
  flex: 1;
  min-width: 0;
  padding: 12px;
  border-radius: 16px;
  background: rgba(255, 255, 255, 0.12);
}

.hero-label {
  display: block;
  font-size: 11px;
  opacity: 0.82;
}

.hero-value {
  display: block;
  margin-top: 5px;
  font-size: 24px;
  font-weight: 800;
  line-height: 1.2;
}

.hero-unit {
  font-size: 11px;
  font-weight: 400;
  opacity: 0.85;
}

.hero-sub {
  display: block;
  margin-top: 5px;
  font-size: 10px;
  opacity: 0.75;
}

.net-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-top: 14px;
  padding: 12px 14px;
  border-radius: 14px;
  background: rgba(0, 0, 0, 0.12);
}

.net-label {
  font-size: 12px;
}

.net-value {
  font-size: 17px;
  font-weight: 700;
}

.hero-note {
  display: block;
  margin-top: 12px;
  font-size: 10px;
  line-height: 1.6;
  opacity: 0.78;
}

.notice-card {
  margin-top: 14px;
  padding: 18px;
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.notice-title {
  font-size: 15px;
  font-weight: 700;
  color: #1f2933;
}

.notice-text {
  font-size: 12px;
  line-height: 1.7;
  color: #6b7280;
}

.notice-button {
  align-self: flex-start;
  margin-top: 4px;
  padding: 9px 16px;
  border-radius: 999px;
  background: #2f9e6e;
  color: #ffffff;
  font-size: 13px;
  font-weight: 600;
}

.mode-tabs {
  display: flex;
  gap: 8px;
  margin-top: 14px;
  padding: 4px;
  border-radius: 16px;
  background: #eaf5ef;
}

.mode-tab {
  flex: 1;
  padding: 11px 0;
  border-radius: 12px;
  text-align: center;
  font-size: 14px;
  color: #6b7280;
}

.mode-tab.active {
  background: #ffffff;
  color: #1f6f4a;
  font-weight: 700;
  box-shadow: 0 4px 12px rgba(31, 111, 74, 0.08);
}

.mode-card {
  margin-top: 12px;
  padding: 18px;
}

.mode-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
}

.mode-title {
  font-size: 17px;
  font-weight: 700;
  color: #1f2933;
}

.mode-badge {
  flex-shrink: 0;
  padding: 5px 10px;
  border-radius: 999px;
  background: #f3f4f6;
  color: #6b7280;
  font-size: 11px;
  font-weight: 600;
}

.mode-badge.ready {
  background: #e8f5ee;
  color: #1f6f4a;
}

.unavailable-box {
  margin-top: 14px;
  padding: 14px;
  border-radius: 14px;
  background: #f7fbf9;
}

.stat-grid {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
  margin-top: 14px;
}

.stat-box {
  flex: 1;
  min-width: 96px;
  padding: 12px;
  border-radius: 14px;
  background: #f7fbf9;
  border: 1px solid #e5efe9;
}

.stat-label {
  display: block;
  font-size: 11px;
  color: #6b7280;
}

.stat-value {
  display: block;
  margin-top: 5px;
  font-size: 20px;
  font-weight: 800;
  color: #1f6f4a;
  line-height: 1.2;
}

.stat-value.over {
  color: #c0563e;
}

.stat-unit {
  font-size: 10px;
  font-weight: 400;
  color: #9ca3af;
}

.mode-summary {
  display: block;
  margin-top: 14px;
  font-size: 13px;
  line-height: 1.75;
  color: #374151;
}

.weekly-plan {
  display: block;
  margin-top: 10px;
  padding: 10px 12px;
  border-radius: 12px;
  background: #f0f9f4;
  font-size: 12px;
  line-height: 1.65;
  color: #1f6f4a;
}

.exercise-list {
  display: flex;
  flex-direction: column;
  gap: 10px;
  margin-top: 16px;
  padding-top: 14px;
  border-top: 1px solid #eef5f1;
}

.exercise-card {
  padding: 13px;
  border-radius: 14px;
  border: 1px solid #e5efe9;
  background: #ffffff;
}

.exercise-top {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
}

.exercise-name {
  font-size: 15px;
  font-weight: 700;
  color: #1f2933;
}

.exercise-badges {
  display: flex;
  gap: 6px;
  flex-shrink: 0;
}

.badge {
  padding: 3px 7px;
  border-radius: 6px;
  background: #e8f5ee;
  color: #1f6f4a;
  font-size: 10px;
  font-weight: 600;
}

.intensity-low {
  background: #eef7ff;
  color: #3b6e9a;
}

.intensity-high {
  background: #fff2e8;
  color: #b5652c;
}

.exercise-meta {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 6px 10px;
  margin-top: 9px;
}

.meta-pill {
  padding: 4px 8px;
  border-radius: 999px;
  background: #f5f9f7;
  color: #4b5563;
  font-size: 11px;
}

.meta-frequency {
  font-size: 11px;
  color: #9ca3af;
}

.exercise-desc {
  display: block;
  margin-top: 9px;
  font-size: 12px;
  line-height: 1.65;
  color: #6b7280;
}

.disclaimer-card {
  margin-top: 14px;
  padding: 14px 16px;
  background: #fbfcfc;
}

.disclaimer-text {
  font-size: 11px;
  line-height: 1.65;
  color: #9ca3af;
}
</style>
