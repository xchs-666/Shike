<template>
  <view class="page">
    <view class="page-head">
      <text class="page-sub">设定每日摄入目标，AI 营养师会参考你的目标给出建议。</text>
    </view>

    <view v-if="loading" class="card state-card">
      <text class="state-text">正在读取营养目标…</text>
    </view>

    <view v-else-if="errorMessage" class="card state-card">
      <text class="error-text">{{ errorMessage }}</text>
      <text class="retry-text" @click="loadGoal">重试</text>
    </view>

    <template v-else-if="goal">
      <view class="card current-card">
        <view class="current-head">
          <text class="current-label">当前生效目标</text>
          <text class="mode-badge">{{ goal.targetMode === 'MANUAL' ? '手动目标' : '系统推荐' }}</text>
        </view>
        <view class="current-calorie-row">
          <text class="current-calorie">{{ goal.targets ? formatNumber(goal.targets.calories, 0) : '—' }}</text>
          <text class="current-unit">kcal / 天</text>
        </view>
        <view v-if="goal.targets" class="macro-row">
          <text class="macro-item">蛋白质 {{ formatNumber(goal.targets.protein, 1) }} g</text>
          <text class="macro-item">碳水 {{ formatNumber(goal.targets.carbs, 1) }} g</text>
          <text class="macro-item">脂肪 {{ formatNumber(goal.targets.fat, 1) }} g</text>
        </view>
        <text v-else class="current-empty">还没有可用的目标，请先完善个人资料或手动填写。</text>
      </view>

      <view class="mode-tabs">
        <view class="mode-tab" :class="{ active: mode === 'MANUAL' }" @click="switchMode('MANUAL')">
          手动设置
        </view>
        <view class="mode-tab" :class="{ active: mode === 'AUTO' }" @click="switchMode('AUTO')">
          系统推荐
        </view>
      </view>

      <view v-if="mode === 'MANUAL'" class="card form-card">
        <text class="form-title">填写每日营养目标</text>
        <text class="form-sub">可以按自己的饮食计划调整，保存后立即生效。</text>

        <view class="field-grid">
          <view class="field-item full">
            <text class="field-label">每日热量</text>
            <view class="input-row">
              <input class="number-input" type="number" v-model="calorieInput" maxlength="5" placeholder="例如 1800" />
              <text class="input-unit">kcal</text>
            </view>
          </view>
          <view class="field-item">
            <text class="field-label">蛋白质</text>
            <view class="input-row">
              <input class="number-input" type="digit" v-model="proteinInput" maxlength="6" placeholder="例如 100" />
              <text class="input-unit">g</text>
            </view>
          </view>
          <view class="field-item">
            <text class="field-label">碳水</text>
            <view class="input-row">
              <input class="number-input" type="digit" v-model="carbsInput" maxlength="6" placeholder="例如 220" />
              <text class="input-unit">g</text>
            </view>
          </view>
          <view class="field-item full">
            <text class="field-label">脂肪</text>
            <view class="input-row">
              <input class="number-input" type="digit" v-model="fatInput" maxlength="6" placeholder="例如 60" />
              <text class="input-unit">g</text>
            </view>
          </view>
        </view>

        <text class="form-hint">建议范围：热量 800–6000 kcal；三大营养素 0.1–1000 g。</text>
        <button class="save-button" :loading="saving" :disabled="saving" @click="saveManual">
          保存手动目标
        </button>
      </view>

      <view v-else class="card form-card">
        <text class="form-title">系统推荐目标</text>
        <text class="form-sub">根据你的性别、出生日期、身高、体重、活动水平和目标类型计算。</text>

        <view v-if="goal.recommended" class="recommended-card">
          <view class="recommended-calorie-row">
            <text class="recommended-calorie">{{ goal.recommended.calories }}</text>
            <text class="recommended-unit">kcal / 天</text>
          </view>
          <view class="macro-row">
            <text class="macro-item">蛋白质 {{ formatNumber(goal.recommended.protein, 1) }} g</text>
            <text class="macro-item">碳水 {{ formatNumber(goal.recommended.carbs, 1) }} g</text>
            <text class="macro-item">脂肪 {{ formatNumber(goal.recommended.fat, 1) }} g</text>
          </view>
          <text v-if="goal.calorieFloorApplied" class="form-hint">
            推荐摄入已按保护下限调整（女性 1200 kcal / 男性 1500 kcal）。
          </text>
        </view>
        <view v-else class="recommended-empty">
          <text class="recommended-empty-title">暂时无法生成推荐目标</text>
          <text class="recommended-empty-sub">请先完善个人资料中的性别、出生日期、身高、体重和活动水平。</text>
          <text class="link-text" @click="goProfileEdit">去完善个人资料</text>
        </view>

        <button
          class="save-button"
          :loading="saving"
          :disabled="saving || goal.targetMode === 'AUTO'"
          @click="saveAuto"
        >
          {{ goal.targetMode === 'AUTO' ? '已使用系统推荐' : '使用系统推荐目标' }}
        </button>
      </view>

      <text class="page-note">
        手动目标是你的个人计划，不是医疗建议；如果处于孕期、哺乳期或有慢性疾病，请优先遵医嘱。
      </text>
    </template>
  </view>
</template>

<script setup lang="ts">
import { ref } from 'vue';
import { onLoad, onShow } from '@dcloudio/uni-app';
import { goalsApi } from '@/api/goals';
import { useAuthStore } from '@/stores/auth';
import type { GoalData, GoalUpsertRequest, TargetMode } from '@/types/api';
import { formatNumber } from '@/utils/format';

const auth = useAuthStore();
const goal = ref<GoalData | null>(null);
const loading = ref(false);
const saving = ref(false);
const errorMessage = ref('');
const mode = ref<TargetMode>('AUTO');
const calorieInput = ref('');
const proteinInput = ref('');
const carbsInput = ref('');
const fatInput = ref('');
const requestedManual = ref(false);
let initializedMode = false;

onLoad((options) => {
  requestedManual.value = options?.mode === 'manual';
});

function fillInputs(data: GoalData) {
  const source = data.targetMode === 'MANUAL' && data.targets ? data.targets : data.recommended || data.targets || null;
  calorieInput.value = source ? String(source.calories) : '1800';
  proteinInput.value = source ? String(source.protein) : '90';
  carbsInput.value = source ? String(source.carbs) : '225';
  fatInput.value = source ? String(source.fat) : '60';
}

async function loadGoal() {
  if (loading.value) {
    return;
  }
  loading.value = true;
  errorMessage.value = '';
  try {
    const data = await goalsApi.get();
    goal.value = data;
    if (!initializedMode) {
      mode.value = requestedManual.value ? 'MANUAL' : data.targetMode;
      initializedMode = true;
    }
    fillInputs(data);
  } catch (error) {
    errorMessage.value = error instanceof Error ? error.message : '营养目标加载失败';
  } finally {
    loading.value = false;
  }
}

onShow(async () => {
  if (!auth.token) {
    uni.reLaunch({ url: '/pages/login/login' });
    return;
  }
  await loadGoal();
});

function switchMode(nextMode: TargetMode) {
  mode.value = nextMode;
  if (nextMode === 'MANUAL' && goal.value) {
    fillInputs(goal.value);
  }
}

function validateManual(): GoalUpsertRequest | null {
  const calories = Number(calorieInput.value);
  const protein = Number(proteinInput.value);
  const carbs = Number(carbsInput.value);
  const fat = Number(fatInput.value);
  if (!Number.isFinite(calories) || !Number.isInteger(calories) || calories < 800 || calories > 6000) {
    uni.showToast({ title: '每日热量请输入 800-6000 的整数', icon: 'none' });
    return null;
  }
  const macro = (value: number, name: string) => {
    if (!Number.isFinite(value) || value < 0.1 || value > 1000) {
      return `${name}请输入 0.1-1000 之间的数值`;
    }
    return '';
  };
  const macroError = macro(protein, '蛋白质') || macro(carbs, '碳水') || macro(fat, '脂肪');
  if (macroError) {
    uni.showToast({ title: macroError, icon: 'none' });
    return null;
  }
  return {
    targetMode: 'MANUAL',
    dailyCalorieTarget: calories,
    proteinTarget: Math.round(protein * 10) / 10,
    carbsTarget: Math.round(carbs * 10) / 10,
    fatTarget: Math.round(fat * 10) / 10,
  };
}

async function save(payload: GoalUpsertRequest) {
  if (saving.value) {
    return;
  }
  saving.value = true;
  try {
    const data = await goalsApi.save(payload);
    goal.value = data;
    mode.value = data.targetMode;
    fillInputs(data);
    uni.showToast({ title: payload.targetMode === 'MANUAL' ? '手动目标已保存' : '已使用系统推荐', icon: 'success' });
  } catch (error) {
    uni.showToast({ title: error instanceof Error ? error.message : '保存失败，请稍后再试', icon: 'none' });
  } finally {
    saving.value = false;
  }
}

async function saveManual() {
  const payload = validateManual();
  if (payload) {
    await save(payload);
  }
}

async function saveAuto() {
  await save({
    targetMode: 'AUTO',
    dailyCalorieTarget: null,
    proteinTarget: null,
    carbsTarget: null,
    fatTarget: null,
  });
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

.page-head {
  padding: 4px 2px 14px;
}

.page-sub {
  display: block;
  font-size: 13px;
  line-height: 1.6;
  color: #6b7280;
}

.card {
  background: #ffffff;
  border-radius: 20px;
  box-shadow: 0 8px 24px rgba(31, 111, 74, 0.06);
}

.state-card {
  padding: 28px 18px;
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 10px;
}

.state-text {
  font-size: 13px;
  color: #6b7280;
}

.error-text {
  font-size: 13px;
  color: #d9534f;
}

.retry-text,
.link-text {
  font-size: 13px;
  color: #2f9e6e;
  font-weight: 600;
}

.current-card {
  padding: 20px 18px;
}

.current-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.current-label {
  font-size: 12px;
  color: #6b7280;
}

.mode-badge {
  padding: 4px 10px;
  border-radius: 999px;
  background: #e8f5ee;
  color: #1f6f4a;
  font-size: 11px;
  font-weight: 600;
}

.current-calorie-row {
  display: flex;
  align-items: baseline;
  gap: 8px;
  margin-top: 10px;
}

.current-calorie {
  font-size: 38px;
  line-height: 1.1;
  font-weight: 800;
  color: #1f6f4a;
}

.current-unit {
  font-size: 13px;
  color: #6b7280;
}

.macro-row {
  display: flex;
  flex-wrap: wrap;
  gap: 8px 14px;
  margin-top: 12px;
}

.macro-item {
  font-size: 12px;
  color: #374151;
}

.current-empty {
  display: block;
  margin-top: 10px;
  font-size: 12px;
  line-height: 1.6;
  color: #9ca3af;
}

.mode-tabs {
  display: flex;
  gap: 8px;
  margin: 16px 0 0;
  padding: 4px;
  border-radius: 14px;
  background: #eaf4ee;
}

.mode-tab {
  flex: 1;
  padding: 9px 0;
  border-radius: 11px;
  text-align: center;
  font-size: 13px;
  color: #4b5563;
}

.mode-tab.active {
  background: #ffffff;
  color: #1f6f4a;
  font-weight: 700;
  box-shadow: 0 2px 6px rgba(31, 111, 74, 0.08);
}

.form-card {
  margin-top: 14px;
  padding: 18px;
}

.form-title {
  display: block;
  font-size: 16px;
  font-weight: 700;
  color: #1f2933;
}

.form-sub {
  display: block;
  margin-top: 6px;
  font-size: 12px;
  line-height: 1.6;
  color: #6b7280;
}

.field-grid {
  display: flex;
  flex-wrap: wrap;
  gap: 14px 12px;
  margin-top: 18px;
}

.field-item {
  width: calc(50% - 6px);
}

.field-item.full {
  width: 100%;
}

.field-label {
  display: block;
  margin-bottom: 7px;
  font-size: 13px;
  font-weight: 600;
  color: #1f2933;
}

.input-row {
  display: flex;
  align-items: center;
  gap: 8px;
  height: 44px;
  padding: 0 12px;
  border: 1px solid #d6eee0;
  border-radius: 12px;
  background: #f6fbf8;
}

.number-input {
  flex: 1;
  min-width: 0;
  height: 42px;
  font-size: 15px;
  color: #1f2933;
}

.input-unit {
  font-size: 12px;
  color: #6b7280;
  flex-shrink: 0;
}

.form-hint {
  display: block;
  margin-top: 14px;
  font-size: 11px;
  line-height: 1.6;
  color: #9ca3af;
}

.save-button {
  width: 100%;
  height: 46px;
  margin-top: 18px;
  border-radius: 999px;
  background: #2f9e6e;
  color: #ffffff;
  font-size: 15px;
  line-height: 46px;
}

.recommended-card {
  margin-top: 16px;
  padding: 16px;
  border-radius: 16px;
  background: #f0f9f4;
  border: 1px solid #d6eee0;
}

.recommended-calorie-row {
  display: flex;
  align-items: baseline;
  gap: 8px;
}

.recommended-calorie {
  font-size: 32px;
  font-weight: 800;
  color: #1f6f4a;
}

.recommended-unit {
  font-size: 12px;
  color: #6b7280;
}

.recommended-empty {
  margin-top: 16px;
  padding: 16px;
  border-radius: 16px;
  background: #f6fbf8;
}

.recommended-empty-title {
  display: block;
  font-size: 14px;
  font-weight: 600;
  color: #374151;
}

.recommended-empty-sub {
  display: block;
  margin: 6px 0 10px;
  font-size: 12px;
  line-height: 1.6;
  color: #6b7280;
}

.page-note {
  display: block;
  margin: 18px 4px 0;
  text-align: center;
  font-size: 11px;
  line-height: 1.7;
  color: #9ca3af;
}
</style>
