<template>
  <view class="page">
    <view class="page-head">
      <text class="page-title">中国居民膳食指南（2022）</text>
      <text class="page-sub">平衡膳食宝塔 · 每天怎么吃更均衡</text>
    </view>

    <view class="card pagoda-card">
      <image class="pagoda-image" :src="pagodaImage" mode="widthFix" />
      <text class="image-caption">依据《中国居民膳食指南（2022）》平衡膳食宝塔整理</text>
    </view>

    <view class="section-head">
      <text class="section-title">今日摄入概览</text>
      <text class="section-link" @click="goRecords">查看记录 →</text>
    </view>

    <view v-if="contextLoading" class="card state-card">
      <text class="state-text">正在读取今日饮食记录…</text>
    </view>

    <view v-else-if="contextError" class="card state-card">
      <text class="error-text">{{ contextError }}</text>
      <text class="retry-text" @click="loadContext">重试</text>
    </view>

    <view v-else class="card intake-card">
      <view v-if="records.length === 0" class="empty-intake">
        <text class="empty-title">今天还没有饮食记录</text>
        <text class="empty-sub">记录一餐后，这里会按今日摄入与目标对比，AI 营养师才能分析营养缺口。</text>
        <view class="small-button" @click="goRecords">去记录一餐</view>
      </view>
      <template v-else>
        <view class="intake-top">
          <view>
            <text class="intake-label">今日已摄入</text>
            <view class="intake-number-row">
              <text class="intake-number">{{ formatNumber(totalCalories, 0) }}</text>
              <text class="intake-unit">kcal</text>
            </view>
          </view>
          <view class="intake-target">
            <text class="intake-label">目标</text>
            <text class="intake-target-value">
              {{ targetCalories !== null ? `${formatNumber(targetCalories, 0)} kcal` : '未设置' }}
            </text>
          </view>
        </view>

        <view v-if="targetCalories !== null" class="progress-wrap">
          <view class="progress-track">
            <view class="progress-fill" :style="{ width: progressPercent + '%' }"></view>
          </view>
          <text class="progress-caption">
            {{
              totalCalories > targetCalories
                ? `已超出目标 ${formatNumber(totalCalories - targetCalories, 0)} kcal`
                : `距离目标还差 ${formatNumber(targetCalories - totalCalories, 0)} kcal`
            }}
          </text>
        </view>
        <text v-else class="target-tip" @click="goGoals">还没有营养目标，点击去设置 →</text>

        <view class="macro-list">
          <view class="macro-row">
            <text class="macro-name">蛋白质</text>
            <text class="macro-value" :class="{ missing: proteinTotal === null }">
              {{ macroText(proteinTotal, 'protein') }}
            </text>
          </view>
          <view class="macro-row">
            <text class="macro-name">碳水</text>
            <text class="macro-value" :class="{ missing: carbsTotal === null }">
              {{ macroText(carbsTotal, 'carbs') }}
            </text>
          </view>
          <view class="macro-row">
            <text class="macro-name">脂肪</text>
            <text class="macro-value" :class="{ missing: fatTotal === null }">
              {{ macroText(fatTotal, 'fat') }}
            </text>
          </view>
        </view>
        <text class="intake-note">
          已记录 {{ records.length }} 条。部分照片识别记录只有热量、没有宏量营养数据；缺失项会明确标注，不会自动补造。
        </text>
      </template>
    </view>

    <view class="section-head">
      <text class="section-title">今日营养补充建议</text>
      <text class="ai-pill">AI 营养师</text>
    </view>

    <view class="card ai-card">
      <text class="ai-intro">
        让 AI 结合今日摄入和膳食宝塔，先分析可能不足的营养素，再推荐具体食物（不是菜名）。
      </text>

      <view v-if="records.length === 0" class="ai-empty">
        <text class="ai-empty-text">今天还没有饮食记录，先记录一餐，才能生成个性化的营养补充建议。</text>
      </view>

      <view v-else-if="analysisLoading" class="ai-loading">
        <text class="ai-loading-title">AI 营养师正在分析…</text>
        <text class="ai-loading-sub">正在结合今日食物、摄入量与膳食宝塔结构，请稍候。</text>
      </view>

      <view v-else-if="analysisError" class="ai-error">
        <text class="error-text">{{ analysisError }}</text>
        <view class="small-button" @click="runAnalysis">重试分析</view>
      </view>

      <view v-else-if="analysis" class="ai-result">
        <view class="answer-box">
          <text class="answer-text" user-select>{{ analysis.answer }}</text>
        </view>
        <view class="answer-meta">
          <text class="answer-source">{{ analysisMeta }}</text>
          <text class="answer-date">{{ analysis.date }}</text>
        </view>
        <view class="ai-actions">
          <view
            class="small-button"
            :class="{ disabled: analysisLoading || quotaExhausted }"
            @click="runAnalysis"
          >
            重新分析
          </view>
          <text class="link-text" @click="goAnalysis">继续问 AI 营养师 →</text>
        </view>
      </view>

      <view v-else class="ai-empty">
        <text class="ai-empty-text">点击下方按钮，让 AI 营养师生成今日营养补充建议。</text>
        <view class="small-button" @click="runAnalysis">开始分析</view>
      </view>

      <text class="quota-note">
        {{ quotaNote }}
      </text>
      <text class="ai-disclaimer">
        AI 会根据今日记录和通用营养知识进行估算；记录数据不完整时会说明局限。建议仅供饮食参考，不能替代医生或注册营养师。
      </text>
    </view>

    <view class="card ref-card">
      <text class="ref-title">膳食宝塔要点</text>
      <text class="ref-line" user-select>谷类为主，粗细搭配：全谷物、杂豆和薯类都要有。</text>
      <text class="ref-line" user-select>餐餐有蔬菜，天天吃水果：蔬菜 300–500 克，水果 200–350 克。</text>
      <text class="ref-line" user-select>奶类、大豆、坚果要常吃；鱼、禽、蛋、瘦肉要适量。</text>
      <text class="ref-line" user-select>少盐少油、控糖限酒，每天足量饮水。</text>
      <text class="ref-source">参考来源：中国营养学会《中国居民膳食指南（2022）》平衡膳食宝塔（本页为科普整理）。</text>
    </view>
  </view>
</template>

<script setup lang="ts">
import { computed, ref } from 'vue';
import { onShow } from '@dcloudio/uni-app';
import { consultApi } from '@/api/consult';
import { goalsApi } from '@/api/goals';
import { recordsApi } from '@/api/records';
import { useAuthStore } from '@/stores/auth';
import type { ConsultData, ConsultQuotaData, GoalData, RecordItem } from '@/types/api';
import { formatNumber, todayDateString } from '@/utils/format';

interface CachedAnalysis {
  signature: string;
  data: ConsultData;
}

const pagodaImage = '/static/images/dietary-pagoda.png';
const CACHE_PREFIX = 'shike_nutrition_gaps_';

const auth = useAuthStore();
const today = todayDateString();
const records = ref<RecordItem[]>([]);
const goal = ref<GoalData | null>(null);
const quota = ref<ConsultQuotaData | null>(null);
const contextLoading = ref(false);
const contextError = ref('');
const analysis = ref<ConsultData | null>(null);
const analysisLoading = ref(false);
const analysisError = ref('');

const totalCalories = computed(() =>
  records.value.reduce((sum, record) => sum + Number(record.calories || 0), 0),
);

function sumMacro(getter: (record: RecordItem) => number | null | undefined): number | null {
  if (records.value.length === 0) {
    return null;
  }
  let total = 0;
  for (const record of records.value) {
    const value = getter(record);
    if (value === null || value === undefined || Number.isNaN(Number(value))) {
      return null;
    }
    total += Number(value);
  }
  return Math.round(total * 10) / 10;
}

const proteinTotal = computed(() => sumMacro((record) => record.proteinG));
const carbsTotal = computed(() => sumMacro((record) => record.carbsG));
const fatTotal = computed(() => sumMacro((record) => record.fatG));

const targets = computed(() => goal.value?.targets || null);
const targetCalories = computed<number | null>(() => {
  const value = targets.value?.calories;
  return value === null || value === undefined ? null : Number(value);
});

const progressPercent = computed(() => {
  if (targetCalories.value === null || targetCalories.value <= 0) {
    return 0;
  }
  return Math.min(100, Math.max(0, Math.round((totalCalories.value / targetCalories.value) * 100)));
});

const quotaExhausted = computed(
  () => quota.value !== null && !quota.value.unlimited && quota.value.remaining <= 0,
);

const quotaNote = computed(() => {
  if (!quota.value) {
    return 'AI 分析会结合今日记录，需要联网调用 AI 服务。';
  }
  if (quota.value.unlimited) {
    return '管理员 · AI 营养咨询不限次';
  }
  return `今日 AI 营养咨询剩余 ${quota.value.remaining} 次；每次生成或重新分析占用 1 次额度，记录不变时再次进入会复用已生成结果。`;
});

const analysisMeta = computed(() => {
  if (!analysis.value) {
    return '';
  }
  return analysis.value.model === 'mock' ? '演示模式 · 模拟回答' : '由 AI 营养师生成 · 仅供参考';
});

const signature = computed(() => {
  const ids = records.value
    .map((record) => record.id)
    .sort((left, right) => left - right)
    .join(',');
  const targetText = targets.value
    ? `${targets.value.calories}:${targets.value.protein}:${targets.value.carbs}:${targets.value.fat}`
    : 'none';
  return `${ids}|${targetText}`;
});

function cacheKey(): string {
  return `${CACHE_PREFIX}${auth.user?.id ?? 'anon'}_${today}`;
}

function readCachedAnalysis(): CachedAnalysis | null {
  const raw = uni.getStorageSync(cacheKey()) as CachedAnalysis | '' | null;
  if (raw && typeof raw === 'object' && raw.signature && raw.data) {
    return raw;
  }
  return null;
}

function saveCachedAnalysis(data: ConsultData): void {
  uni.setStorageSync(cacheKey(), { signature: signature.value, data } as CachedAnalysis);
}

function macroText(
  total: number | null,
  key: 'protein' | 'carbs' | 'fat',
): string {
  const target = targets.value?.[key];
  const targetText = target === null || target === undefined
    ? ''
    : ` / 目标 ${formatNumber(target, 1)} g`;
  if (total === null) {
    return '摄入数据缺失，无法精确计算';
  }
  return `已摄入 ${formatNumber(total, 1)} g${targetText}`;
}

async function loadContext(): Promise<void> {
  if (contextLoading.value) {
    return;
  }
  contextLoading.value = true;
  contextError.value = '';
  try {
    const [recordList, goalData, quotaData] = await Promise.all([
      recordsApi.listAll(today),
      goalsApi.get(),
      consultApi.quota().catch(() => null),
    ]);
    records.value = recordList;
    goal.value = goalData;
    quota.value = quotaData;
  } catch (error) {
    contextError.value = error instanceof Error ? error.message : '今日摄入加载失败';
    return;
  } finally {
    contextLoading.value = false;
  }
  await maybeAnalyze();
}

async function maybeAnalyze(): Promise<void> {
  if (records.value.length === 0) {
    analysis.value = null;
    analysisError.value = '';
    return;
  }
  const cached = readCachedAnalysis();
  if (cached && cached.signature === signature.value) {
    analysis.value = cached.data;
    analysisError.value = '';
    return;
  }
  if (quotaExhausted.value) {
    analysis.value = null;
    analysisError.value = '今日 AI 营养咨询次数已用完，明天再来查看新的分析；膳食宝塔图片仍可正常查看。';
    return;
  }
  analysis.value = null;
  await runAnalysis();
}

async function runAnalysis(): Promise<void> {
  if (analysisLoading.value) {
    return;
  }
  analysisLoading.value = true;
  analysisError.value = '';
  try {
    const data = await consultApi.nutritionGaps();
    analysis.value = data;
    saveCachedAnalysis(data);
    if (quota.value && !quota.value.unlimited) {
      quota.value = {
        ...quota.value,
        remaining: data.remainingQuota,
        used: Math.max(0, quota.value.limit - data.remainingQuota),
      };
    }
  } catch (error) {
    analysisError.value = error instanceof Error ? error.message : 'AI 营养分析失败，请稍后重试';
  } finally {
    analysisLoading.value = false;
  }
}

onShow(async () => {
  if (!auth.token) {
    uni.reLaunch({ url: '/pages/login/login' });
    return;
  }
  await loadContext();
});

function goRecords(): void {
  uni.switchTab({ url: '/pages/records/records' });
}

function goGoals(): void {
  uni.navigateTo({ url: '/pages/goals/goals' });
}

function goAnalysis(): void {
  uni.switchTab({ url: '/pages/analysis/analysis' });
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

.page-title {
  display: block;
  font-size: 22px;
  font-weight: 800;
  color: #1f2933;
}

.page-sub {
  display: block;
  margin-top: 5px;
  font-size: 12px;
  color: #2f7d58;
}

.card {
  background: #ffffff;
  border-radius: 20px;
  box-shadow: 0 8px 24px rgba(31, 111, 74, 0.06);
}

.pagoda-card {
  padding: 12px 12px 10px;
}

.pagoda-image {
  display: block;
  width: 100%;
  border-radius: 14px;
}

.image-caption {
  display: block;
  padding: 9px 4px 0;
  text-align: center;
  font-size: 10px;
  line-height: 1.6;
  color: #8b9b91;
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
  font-size: 12px;
  color: #2f9e6e;
}

.ai-pill {
  padding: 3px 9px;
  border-radius: 999px;
  background: #e8f5ee;
  color: #1f6f4a;
  font-size: 10px;
  font-weight: 600;
}

.state-card {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 8px;
  padding: 22px 18px;
}

.state-text {
  font-size: 13px;
  color: #6b7280;
}

.error-text {
  font-size: 12px;
  line-height: 1.6;
  color: #b03a35;
}

.retry-text,
.link-text {
  font-size: 12px;
  font-weight: 600;
  color: #2f9e6e;
}

.intake-card {
  padding: 18px;
}

.intake-top {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  gap: 10px;
}

.intake-label {
  display: block;
  font-size: 11px;
  color: #6b7280;
}

.intake-number-row {
  display: flex;
  align-items: baseline;
  gap: 5px;
  margin-top: 3px;
}

.intake-number {
  font-size: 32px;
  font-weight: 800;
  line-height: 1.1;
  color: #1f6f4a;
}

.intake-unit {
  font-size: 12px;
  color: #6b7280;
}

.intake-target {
  text-align: right;
}

.intake-target-value {
  display: block;
  margin-top: 5px;
  font-size: 14px;
  font-weight: 700;
  color: #1f2933;
}

.progress-wrap {
  margin-top: 14px;
}

.progress-track {
  height: 8px;
  border-radius: 999px;
  background: #e8f2ec;
  overflow: hidden;
}

.progress-fill {
  height: 100%;
  border-radius: 999px;
  background: linear-gradient(90deg, #6cc59a, #2f9e6e);
}

.progress-caption {
  display: block;
  margin-top: 7px;
  font-size: 11px;
  color: #6b7280;
}

.target-tip {
  display: block;
  margin-top: 13px;
  font-size: 12px;
  color: #2f9e6e;
}

.macro-list {
  margin-top: 14px;
  padding-top: 4px;
  border-top: 1px solid #eef5f1;
}

.macro-row {
  display: flex;
  justify-content: space-between;
  gap: 12px;
  padding: 10px 0;
  border-bottom: 1px solid #f1f7f3;
}

.macro-row:last-child {
  border-bottom: none;
}

.macro-name {
  flex-shrink: 0;
  font-size: 12px;
  color: #4b5563;
}

.macro-value {
  text-align: right;
  font-size: 12px;
  color: #1f2933;
}

.macro-value.missing {
  color: #b07b2c;
}

.intake-note {
  display: block;
  margin-top: 4px;
  font-size: 11px;
  line-height: 1.6;
  color: #9ca3af;
}

.empty-intake {
  padding: 6px 0 2px;
}

.empty-title {
  display: block;
  font-size: 15px;
  font-weight: 600;
  color: #374151;
}

.empty-sub {
  display: block;
  margin-top: 6px;
  font-size: 12px;
  line-height: 1.6;
  color: #6b7280;
}

.small-button {
  display: inline-block;
  margin-top: 12px;
  padding: 8px 16px;
  border-radius: 999px;
  background: #2f9e6e;
  color: #ffffff;
  font-size: 12px;
  font-weight: 600;
}

.small-button.disabled {
  opacity: 0.55;
}

.ai-card {
  padding: 18px;
}

.ai-intro {
  display: block;
  font-size: 12px;
  line-height: 1.7;
  color: #4b5563;
}

.ai-empty,
.ai-loading,
.ai-error {
  margin-top: 14px;
  padding: 14px;
  border-radius: 14px;
  background: #f6fbf8;
}

.ai-empty-text,
.ai-loading-sub {
  display: block;
  font-size: 12px;
  line-height: 1.6;
  color: #6b7280;
}

.ai-loading-title {
  display: block;
  font-size: 14px;
  font-weight: 600;
  color: #1f6f4a;
}

.ai-loading-sub {
  margin-top: 4px;
}

.ai-result {
  margin-top: 14px;
}

.answer-box {
  padding: 14px;
  border-radius: 14px;
  background: #f0f9f4;
  border: 1px solid #e0f0e6;
}

.answer-text {
  display: block;
  font-size: 13px;
  line-height: 1.85;
  color: #1f2933;
  white-space: pre-wrap;
}

.answer-meta {
  display: flex;
  justify-content: space-between;
  gap: 8px;
  margin-top: 8px;
}

.answer-source,
.answer-date {
  font-size: 10px;
  color: #9ca3af;
}

.ai-actions {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
  margin-top: 4px;
}

.quota-note {
  display: block;
  margin-top: 14px;
  font-size: 11px;
  line-height: 1.6;
  color: #6b7280;
}

.ai-disclaimer {
  display: block;
  margin-top: 5px;
  font-size: 10px;
  line-height: 1.6;
  color: #9ca3af;
}

.ref-card {
  margin-top: 16px;
  padding: 18px;
}

.ref-title {
  display: block;
  margin-bottom: 8px;
  font-size: 14px;
  font-weight: 700;
  color: #1f6f4a;
}

.ref-line {
  display: block;
  margin-top: 5px;
  font-size: 12px;
  line-height: 1.7;
  color: #4b5563;
}

.ref-source {
  display: block;
  margin-top: 10px;
  font-size: 10px;
  line-height: 1.6;
  color: #9ca3af;
}
</style>
