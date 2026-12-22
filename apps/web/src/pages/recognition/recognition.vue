<template>
  <view class="page">
    <view class="intro">
      <text class="intro-title">导入照片识别</text>
      <text class="intro-sub">从相册选择一张菜品照片，AI 给出候选菜品，由你确认克数和餐次后再保存。</text>
    </view>

    <view class="import-card" @click="choosePhoto">
      <image v-if="imagePath" class="preview" :src="imagePath" mode="aspectFill" />
      <view v-else class="placeholder">
        <text class="placeholder-icon">＋</text>
        <text class="placeholder-title">从相册导入照片</text>
        <text class="placeholder-sub">支持 JPEG / PNG / WebP，不超过 5 MB</text>
      </view>
    </view>

    <view class="action-row">
      <view class="ghost-button" @click="choosePhoto">{{ imagePath ? '重新选择照片' : '选择照片' }}</view>
      <view class="primary-button" :class="{ disabled: !imagePath || analyzing }" @click="analyze">
        {{ analyzing ? '识别中…' : '开始识别' }}
      </view>
    </view>
    <text v-if="imagePath" class="file-tip">{{ imageTip }}</text>

    <view v-if="errorMessage" class="message-card error-card">
      <text class="message-text">{{ errorMessage }}</text>
    </view>

    <view v-if="analyzing" class="message-card loading-card">
      <text class="message-text">AI 正在识别照片中的菜品，请稍候…</text>
    </view>

    <template v-if="result && !analyzing">
      <view v-if="result.demo" class="message-card demo-card">
        <text class="message-text">演示模式：尚未配置百度识别密钥，当前返回的是示例候选，不是真实识别结果。</text>
      </view>

      <view class="section-head">
        <text class="section-title">识别结果</text>
        <text class="section-hint" v-if="result.cached">缓存命中</text>
        <text class="section-hint" v-else-if="result.fallback">未识别</text>
      </view>

      <view v-if="result.fallback || result.candidates.length === 0" class="message-card fallback-card">
        <text class="fallback-title">暂时无法识别这张照片</text>
        <text class="message-text">{{ result.fallbackReason || '没有匹配到菜品，请换一张更清晰的照片。' }}</text>
        <text class="fallback-note">可以换一张更清晰的照片重新导入。</text>
      </view>

      <template v-else>
        <view class="candidate-list">
          <view
            v-for="candidate in result.candidates"
            :key="candidate.index"
            class="candidate-card"
            :class="{ selected: selectedIndex === candidate.index, unavailable: candidate.caloriePer100g === null }"
            @click="selectCandidate(candidate)"
          >
            <view class="candidate-main">
              <view class="candidate-title-row">
                <text class="candidate-name">{{ candidate.name }}</text>
                <text class="candidate-badge" v-if="candidate.matched">食物库</text>
              </view>
              <text class="candidate-meta">{{ candidateMeta(candidate) }}</text>
              <text class="candidate-macros">{{ candidateMacroText(candidate) }}</text>
            </view>
            <view class="radio" :class="{ checked: selectedIndex === candidate.index }"></view>
          </view>
        </view>

        <view class="form-card">
          <text class="form-title">确认并记录</text>
          <view class="form-row">
            <text class="form-label">克数</text>
            <input class="form-input" type="digit" v-model="gramsInput" placeholder="例如 200" />
            <text class="form-unit">g</text>
          </view>
          <view class="form-row">
            <text class="form-label">餐次</text>
            <picker class="form-picker" mode="selector" :range="mealOptions" :value="mealIndex" @change="onMealChange">
              <view class="picker-value">{{ mealOptions[mealIndex] }} ▾</view>
            </picker>
          </view>
          <view class="form-row">
            <text class="form-label">日期</text>
            <picker class="form-picker" mode="date" :value="recordDate" @change="onDateChange">
              <view class="picker-value">{{ recordDate }} ▾</view>
            </picker>
          </view>
          <view class="form-row">
            <text class="form-label">时间</text>
            <picker class="form-picker" mode="time" :value="recordTime" @change="onTimeChange">
              <view class="picker-value">{{ recordTime }} ▾</view>
            </picker>
          </view>
          <text class="form-note">热量与营养素由后端按每 100g 数据重新计算；缺失的宏量营养素不会补造。</text>
          <view class="primary-button save-button" :class="{ disabled: !canSave }" @click="saveRecord">
            {{ saving ? '保存中…' : '确认并记录' }}
          </view>
        </view>

        <text class="disclaimer">识别结果需确认，克数由你填写；AI 只提供候选，不直接生成营养数值。</text>
      </template>
    </template>
  </view>
</template>

<script setup lang="ts">
import { computed, ref } from 'vue';
import { onShow } from '@dcloudio/uni-app';
import { recognitionApi } from '@/api/recognition';
import { recordsApi } from '@/api/records';
import { useAuthStore } from '@/stores/auth';
import type { MealType, RecognitionCandidate, RecognitionData } from '@/types/api';
import { formatNumber, todayDateString } from '@/utils/format';

const MAX_IMAGE_BYTES = 5 * 1024 * 1024;
const mealTypes: MealType[] = ['BREAKFAST', 'LUNCH', 'DINNER', 'SNACK'];
const mealOptions = ['早餐', '午餐', '晚餐', '加餐'];

const auth = useAuthStore();
const imagePath = ref('');
const imageSize = ref(0);
const analyzing = ref(false);
const saving = ref(false);
const errorMessage = ref('');
const result = ref<RecognitionData | null>(null);
const selectedIndex = ref<number | null>(null);
const gramsInput = ref('200');

function defaultMealIndex(): number {
  const hour = new Date().getHours();
  if (hour < 10) {
    return 0;
  }
  if (hour < 14) {
    return 1;
  }
  if (hour < 21) {
    return 2;
  }
  return 3;
}

const now = new Date();
const mealIndex = ref(defaultMealIndex());
const recordDate = ref(todayDateString(now));
const recordTime = ref(
  `${String(now.getHours()).padStart(2, '0')}:${String(now.getMinutes()).padStart(2, '0')}`,
);

const imageTip = computed(() => {
  if (imageSize.value <= 0) {
    return '已选择照片';
  }
  return `已选择照片（${Math.max(1, Math.round(imageSize.value / 1024))} KB）`;
});

const selectedCandidate = computed(() => {
  if (!result.value || selectedIndex.value === null) {
    return null;
  }
  return result.value.candidates.find((candidate) => candidate.index === selectedIndex.value) || null;
});

const gramsNumber = computed(() => {
  const value = Number(gramsInput.value);
  return Number.isFinite(value) ? value : NaN;
});

const canSave = computed(
  () =>
    Boolean(
      result.value &&
        !result.value.fallback &&
        selectedCandidate.value &&
        selectedCandidate.value.caloriePer100g !== null &&
        gramsNumber.value >= 0.1 &&
        gramsNumber.value <= 5000,
    ) && !saving.value,
);

function choosePhoto() {
  uni.chooseImage({
    count: 1,
    sizeType: ['compressed'],
    sourceType: ['album'],
    success: (res) => {
      const files = Array.isArray(res.tempFiles) ? res.tempFiles : [res.tempFiles];
      const paths = Array.isArray(res.tempFilePaths) ? res.tempFilePaths : [res.tempFilePaths];
      const file = files[0];
      if (file && file.size > MAX_IMAGE_BYTES) {
        errorMessage.value = '图片不能超过 5 MB，请重新选择';
        return;
      }
      imagePath.value = paths[0] || '';
      imageSize.value = file?.size || 0;
      result.value = null;
      selectedIndex.value = null;
      errorMessage.value = '';
    },
    fail: (error) => {
      if (error?.errMsg && error.errMsg.toLowerCase().includes('cancel')) {
        return;
      }
      errorMessage.value = '选择照片失败，请重试';
    },
  });
}

async function analyze() {
  if (!imagePath.value || analyzing.value) {
    return;
  }
  analyzing.value = true;
  errorMessage.value = '';
  result.value = null;
  selectedIndex.value = null;
  try {
    const data = await recognitionApi.analyze(imagePath.value, 5);
    result.value = data;
    const firstSelectable =
      data.candidates.find((candidate) => candidate.caloriePer100g !== null) || data.candidates[0];
    selectedIndex.value = firstSelectable ? firstSelectable.index : null;
  } catch (error) {
    errorMessage.value = error instanceof Error ? error.message : '识别失败，请稍后重试';
  } finally {
    analyzing.value = false;
  }
}

function selectCandidate(candidate: RecognitionCandidate) {
  if (candidate.caloriePer100g === null) {
    uni.showToast({ title: '该候选缺少热量数据，暂不能记录', icon: 'none' });
    return;
  }
  selectedIndex.value = candidate.index;
}

function formatPercent(value: number): string {
  const number = Number(value);
  if (!Number.isFinite(number)) {
    return '—';
  }
  return `${Math.round(number * 100)}%`;
}

function candidateMeta(candidate: RecognitionCandidate): string {
  const parts = [`置信度 ${formatPercent(candidate.probability)}`];
  if (candidate.caloriePer100g !== null) {
    parts.push(`${formatNumber(candidate.caloriePer100g, 0)} kcal / 100g`);
  } else {
    parts.push('暂无热量数据');
  }
  return parts.join(' · ');
}

function candidateMacroText(candidate: RecognitionCandidate): string {
  const values = [candidate.proteinPer100g, candidate.carbsPer100g, candidate.fatPer100g];
  if (values.every((value) => value === null)) {
    return '蛋白质 / 碳水 / 脂肪暂无可靠数据';
  }
  const part = (label: string, value: number | null) =>
    `${label} ${value === null ? '—' : formatNumber(value, 1)} g`;
  return [
    part('蛋白质', candidate.proteinPer100g),
    part('碳水', candidate.carbsPer100g),
    part('脂肪', candidate.fatPer100g),
  ].join(' · ');
}

function onMealChange(event: { detail: { value: string | number } }) {
  mealIndex.value = Number(event.detail.value);
}

function onDateChange(event: { detail: { value: string } }) {
  recordDate.value = event.detail.value;
}

function onTimeChange(event: { detail: { value: string } }) {
  recordTime.value = event.detail.value;
}

function toIsoDateTime(date: string, time: string): string {
  const [year, month, day] = date.split('-').map(Number);
  const [hour, minute] = time.split(':').map(Number);
  return new Date(year || 1970, (month || 1) - 1, day || 1, hour || 0, minute || 0, 0).toISOString();
}

function createUuid(): string {
  return 'xxxxxxxx-xxxx-4xxx-yxxx-xxxxxxxxxxxx'.replace(/[xy]/g, (char) => {
    const random = (Math.random() * 16) | 0;
    const value = char === 'x' ? random : (random & 0x3) | 0x8;
    return value.toString(16);
  });
}

async function saveRecord() {
  if (!canSave.value || !result.value || !selectedCandidate.value) {
    return;
  }
  saving.value = true;
  errorMessage.value = '';
  try {
    await recordsApi.create({
      clientRequestId: createUuid(),
      recognitionId: result.value.recognitionId,
      candidateIndex: selectedCandidate.value.index,
      grams: gramsNumber.value,
      mealType: mealTypes[mealIndex.value],
      recordedAt: toIsoDateTime(recordDate.value, recordTime.value),
    });
    uni.showToast({ title: '已添加到今日记录', icon: 'success' });
    setTimeout(() => {
      uni.switchTab({ url: '/pages/index/index' });
    }, 800);
  } catch (error) {
    errorMessage.value = error instanceof Error ? error.message : '保存失败，请稍后重试';
  } finally {
    saving.value = false;
  }
}

onShow(() => {
  if (!auth.token) {
    uni.reLaunch({ url: '/pages/login/login' });
  }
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
  font-size: 20px;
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

.import-card {
  border-radius: 18px;
  background: #ffffff;
  border: 1px dashed #bfe0cf;
  padding: 16px;
  min-height: 190px;
  display: flex;
  align-items: center;
  justify-content: center;
  overflow: hidden;
}

.preview {
  width: 100%;
  height: 220px;
  border-radius: 12px;
}

.placeholder {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 8px;
  padding: 20px 0;
}

.placeholder-icon {
  width: 48px;
  height: 48px;
  line-height: 48px;
  text-align: center;
  border-radius: 50%;
  background: #e8f5ee;
  color: #1f6f4a;
  font-size: 26px;
}

.placeholder-title {
  font-size: 15px;
  font-weight: 600;
  color: #1f2933;
}

.placeholder-sub {
  font-size: 11px;
  color: #6b7280;
}

.action-row {
  display: flex;
  gap: 10px;
  margin-top: 12px;
}

.ghost-button,
.primary-button {
  flex: 1;
  height: 44px;
  display: flex;
  align-items: center;
  justify-content: center;
  border-radius: 12px;
  font-size: 14px;
  font-weight: 600;
}

.ghost-button {
  background: #ffffff;
  border: 1px solid #cfe8da;
  color: #1f6f4a;
}

.primary-button {
  background: #2f9e6e;
  color: #ffffff;
}

.primary-button.disabled {
  opacity: 0.45;
}

.file-tip {
  display: block;
  margin-top: 8px;
  text-align: center;
  font-size: 11px;
  color: #6b7280;
}

.message-card {
  margin-top: 12px;
  padding: 14px 16px;
  border-radius: 14px;
}

.error-card {
  background: #fff4f2;
  border: 1px solid #f6cfc9;
}

.demo-card {
  background: #fffaf0;
  border: 1px solid #f2dfb6;
}

.loading-card {
  background: #f0f9f4;
  border: 1px solid #cfe8da;
}

.message-text {
  display: block;
  font-size: 12px;
  line-height: 1.6;
  color: #6b7280;
}

.error-card .message-text {
  color: #b5483c;
}

.demo-card .message-text {
  color: #8a5a12;
}

.section-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin: 20px 2px 10px;
}

.section-title {
  font-size: 17px;
  font-weight: 700;
  color: #1f2933;
}

.section-hint {
  font-size: 11px;
  color: #6b7280;
}

.fallback-title {
  display: block;
  margin-bottom: 6px;
  font-size: 14px;
  font-weight: 600;
  color: #374151;
}

.fallback-note {
  display: block;
  margin-top: 6px;
  font-size: 11px;
  color: #9ca3af;
}

.candidate-list {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.candidate-card {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 14px;
  border-radius: 16px;
  background: #ffffff;
  border: 1px solid #e5efe9;
}

.candidate-card.selected {
  border-color: #2f9e6e;
  background: #f0f9f4;
}

.candidate-card.unavailable {
  opacity: 0.65;
}

.candidate-main {
  flex: 1;
  min-width: 0;
}

.candidate-title-row {
  display: flex;
  align-items: center;
  gap: 8px;
}

.candidate-name {
  font-size: 15px;
  font-weight: 600;
  color: #1f2933;
}

.candidate-badge {
  padding: 2px 6px;
  border-radius: 6px;
  background: #e8f5ee;
  color: #1f6f4a;
  font-size: 10px;
}

.candidate-meta {
  display: block;
  margin-top: 5px;
  font-size: 11px;
  color: #6b7280;
}

.candidate-macros {
  display: block;
  margin-top: 4px;
  font-size: 11px;
  color: #9ca3af;
}

.radio {
  width: 18px;
  height: 18px;
  border-radius: 50%;
  border: 2px solid #cbd5e1;
  flex-shrink: 0;
}

.radio.checked {
  border-color: #2f9e6e;
  background: #2f9e6e;
  box-shadow: inset 0 0 0 3px #ffffff;
}

.form-card {
  margin-top: 16px;
  padding: 16px;
  border-radius: 18px;
  background: #ffffff;
  box-shadow: 0 8px 24px rgba(31, 111, 74, 0.06);
}

.form-title {
  display: block;
  margin-bottom: 6px;
  font-size: 15px;
  font-weight: 700;
  color: #1f2933;
}

.form-row {
  display: flex;
  align-items: center;
  gap: 10px;
  min-height: 44px;
  border-bottom: 1px solid #f1f5f3;
}

.form-label {
  width: 44px;
  font-size: 13px;
  color: #6b7280;
}

.form-input {
  flex: 1;
  font-size: 14px;
  color: #1f2933;
}

.form-unit {
  font-size: 13px;
  color: #6b7280;
}

.form-picker {
  flex: 1;
}

.picker-value {
  padding: 10px 0;
  font-size: 14px;
  color: #1f2933;
}

.form-note {
  display: block;
  margin-top: 10px;
  font-size: 11px;
  line-height: 1.6;
  color: #9ca3af;
}

.save-button {
  margin-top: 14px;
}

.disclaimer {
  display: block;
  margin-top: 16px;
  text-align: center;
  font-size: 11px;
  line-height: 1.6;
  color: #9ca3af;
}
</style>
