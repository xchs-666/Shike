<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue';
import { ElMessage } from 'element-plus';
import type { EChartsOption } from 'echarts';
import BaseChart from '@/components/BaseChart.vue';
import { statsApi } from '@/api';
import type { OverviewStats, SegmentItem, SegmentsData, TrendsData } from '@/types/api';

const loading = reactive({
  overview: true,
  trends: true,
  segments: true,
});

const failed = reactive({
  overview: false,
  trends: false,
  segments: false,
});

const overview = ref<OverviewStats | null>(null);
const trends = ref<TrendsData | null>(null);
const segments = ref<SegmentsData | null>(null);

interface StatCard {
  label: string;
  value: number;
  icon: string;
  color: string;
}

const cards = computed<StatCard[]>(() => {
  const data = overview.value;
  if (!data) return [];
  return [
    { label: '总用户', value: data.totalUsers, icon: 'User', color: '#2F9E6E' },
    { label: '今日新增', value: data.newToday, icon: 'UserFilled', color: '#4A90D9' },
    { label: '今日活跃', value: data.activeToday, icon: 'DataLine', color: '#F2A65A' },
    { label: '当前在线', value: data.onlineNow, icon: 'Connection', color: '#8E6BC8' },
    { label: '总记录', value: data.totalRecords, icon: 'Document', color: '#5BB8C4' },
    { label: '今日识别', value: data.recognitionToday, icon: 'Camera', color: '#E07B54' },
    { label: 'AI 咨询', value: data.totalConsult, icon: 'ChatDotRound', color: '#3E8E5A' },
    { label: '待处理反馈', value: data.pendingFeedback, icon: 'Warning', color: '#D9534F' },
  ];
});

async function loadOverview(): Promise<void> {
  loading.overview = true;
  failed.overview = false;
  try {
    overview.value = await statsApi.overview();
  } catch (error) {
    failed.overview = true;
    ElMessage.error(error instanceof Error ? error.message : '总览数据加载失败');
  } finally {
    loading.overview = false;
  }
}

async function loadTrends(): Promise<void> {
  loading.trends = true;
  failed.trends = false;
  try {
    trends.value = await statsApi.trends(30);
  } catch (error) {
    failed.trends = true;
    ElMessage.error(error instanceof Error ? error.message : '趋势数据加载失败');
  } finally {
    loading.trends = false;
  }
}

async function loadSegments(): Promise<void> {
  loading.segments = true;
  failed.segments = false;
  try {
    segments.value = await statsApi.segments();
  } catch (error) {
    failed.segments = true;
    ElMessage.error(error instanceof Error ? error.message : '分类数据加载失败');
  } finally {
    loading.segments = false;
  }
}

const trendChartOption = computed<EChartsOption>(() => {
  const data = trends.value;
  const dates = data ? data.registration.map((item) => item.date) : [];
  return {
    color: ['#2F9E6E', '#F2A65A'],
    tooltip: { trigger: 'axis' },
    legend: { data: ['注册用户', '活跃用户'] },
    grid: { left: 48, right: 24, top: 48, bottom: 32 },
    xAxis: { type: 'category', boundaryGap: false, data: dates },
    yAxis: { type: 'value', minInterval: 1 },
    series: [
      {
        name: '注册用户',
        type: 'line',
        smooth: true,
        showSymbol: false,
        areaStyle: { opacity: 0.1 },
        data: data ? data.registration.map((item) => item.count) : [],
      },
      {
        name: '活跃用户',
        type: 'line',
        smooth: true,
        showSymbol: false,
        areaStyle: { opacity: 0.1 },
        data: data ? data.activeUsers.map((item) => item.count) : [],
      },
    ],
  };
});

const businessChartOption = computed<EChartsOption>(() => {
  const data = trends.value;
  const dates = data ? data.registration.map((item) => item.date) : [];
  return {
    color: ['#2F9E6E', '#4A90D9', '#F2A65A'],
    tooltip: { trigger: 'axis' },
    legend: { data: ['饮食记录', '图片识别', 'AI 咨询'] },
    grid: { left: 48, right: 24, top: 48, bottom: 32 },
    xAxis: { type: 'category', boundaryGap: false, data: dates },
    yAxis: { type: 'value', minInterval: 1 },
    series: [
      {
        name: '饮食记录',
        type: 'line',
        smooth: true,
        showSymbol: false,
        data: data ? data.records.map((item) => item.count) : [],
      },
      {
        name: '图片识别',
        type: 'line',
        smooth: true,
        showSymbol: false,
        data: data ? data.recognition.map((item) => item.count) : [],
      },
      {
        name: 'AI 咨询',
        type: 'line',
        smooth: true,
        showSymbol: false,
        data: data ? data.consult.map((item) => item.count) : [],
      },
    ],
  };
});

const genderPieOption = computed<EChartsOption>(() => {
  const data = segments.value?.gender || [];
  return {
    color: ['#2F9E6E', '#4A90D9', '#B8C4C0'],
    tooltip: { trigger: 'item', formatter: '{b}: {c}（{d}%）' },
    legend: { orient: 'vertical', left: 'left', top: 'center' },
    series: [
      {
        name: '性别分布',
        type: 'pie',
        radius: ['38%', '62%'],
        center: ['60%', '50%'],
        itemStyle: { borderRadius: 4, borderColor: '#ffffff', borderWidth: 2 },
        label: { formatter: '{b}: {d}%' },
        data: data.map((item) => ({ name: item.name, value: item.value })),
      },
    ],
  };
});

interface SummaryRow {
  name: string;
  value: number;
  percent: number;
}

interface SummaryGroup {
  title: string;
  items: SummaryRow[];
}

function toSummary(items: SegmentItem[]): SummaryRow[] {
  const total = items.reduce((sum, item) => sum + item.value, 0);
  return items.map((item) => ({
    name: item.name,
    value: item.value,
    percent: total > 0 ? Math.round((item.value / total) * 100) : 0,
  }));
}

const summaryGroups = computed<SummaryGroup[]>(() => {
  const data = segments.value;
  if (!data) return [];
  return [
    { title: '目标分类', items: toSummary(data.goal) },
    { title: '反馈状态', items: toSummary(data.feedbackStatus) },
  ];
});

onMounted(() => {
  void loadOverview();
  void loadTrends();
  void loadSegments();
});
</script>

<template>
  <div class="page">
    <div v-if="failed.overview" class="error-box overview-box">
      <div class="error-title">总览数据加载失败</div>
      <el-button type="primary" size="small" @click="loadOverview">重试</el-button>
    </div>
    <div v-else v-loading="loading.overview" class="stat-cards">
      <div v-for="card in cards" :key="card.label" class="stat-card">
        <div class="stat-icon" :style="{ backgroundColor: card.color }">
          <el-icon><component :is="card.icon" /></el-icon>
        </div>
        <div class="stat-info">
          <div class="stat-value">{{ card.value }}</div>
          <div class="stat-label">{{ card.label }}</div>
        </div>
      </div>
    </div>

    <div class="charts-row">
      <el-card shadow="never">
        <template #header><span class="card-heading">注册与活跃趋势（近 30 天）</span></template>
        <div v-if="failed.trends" class="error-box">
          <div class="error-title">趋势数据加载失败</div>
          <el-button type="primary" size="small" @click="loadTrends">重试</el-button>
        </div>
        <div v-else v-loading="loading.trends" class="chart-box">
          <BaseChart :option="trendChartOption" height="300px" />
        </div>
      </el-card>
      <el-card shadow="never">
        <template #header><span class="card-heading">记录 / 识别 / 咨询趋势（近 30 天）</span></template>
        <div v-if="failed.trends" class="error-box">
          <div class="error-title">趋势数据加载失败</div>
          <el-button type="primary" size="small" @click="loadTrends">重试</el-button>
        </div>
        <div v-else v-loading="loading.trends" class="chart-box">
          <BaseChart :option="businessChartOption" height="300px" />
        </div>
      </el-card>
    </div>

    <div class="charts-row pie-row">
      <el-card shadow="never">
        <template #header><span class="card-heading">用户性别分布</span></template>
        <div v-if="failed.segments" class="error-box">
          <div class="error-title">分类数据加载失败</div>
          <el-button type="primary" size="small" @click="loadSegments">重试</el-button>
        </div>
        <div v-else v-loading="loading.segments" class="chart-box">
          <BaseChart :option="genderPieOption" height="260px" />
        </div>
      </el-card>
      <el-card shadow="never">
        <template #header><span class="card-heading">目标与反馈概览</span></template>
        <div v-if="failed.segments" class="error-box">
          <div class="error-title">分类数据加载失败</div>
          <el-button type="primary" size="small" @click="loadSegments">重试</el-button>
        </div>
        <div v-else v-loading="loading.segments" class="summary-grid">
          <div v-for="group in summaryGroups" :key="group.title" class="summary-block">
            <div class="summary-title">{{ group.title }}</div>
            <div v-for="item in group.items" :key="item.name" class="summary-row">
              <span class="summary-name">{{ item.name }}</span>
              <el-progress class="summary-progress" :percentage="item.percent" :stroke-width="8" />
              <span class="summary-value">{{ item.value }} · {{ item.percent }}%</span>
            </div>
          </div>
        </div>
      </el-card>
    </div>
  </div>
</template>

<style scoped>
.overview-box {
  background-color: #ffffff;
  border: 1px solid var(--shike-border);
  border-radius: 8px;
}

.stat-cards {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 14px;
}

.stat-card {
  background-color: #ffffff;
  border: 1px solid var(--shike-border);
  border-radius: 8px;
  padding: 18px;
  display: flex;
  align-items: center;
  gap: 14px;
}

.stat-icon {
  width: 46px;
  height: 46px;
  border-radius: 10px;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 22px;
  color: #ffffff;
  flex-shrink: 0;
}

.stat-info {
  min-width: 0;
}

.stat-value {
  font-size: 24px;
  font-weight: 600;
  color: #303133;
  line-height: 1.2;
}

.stat-label {
  font-size: 13px;
  color: #909399;
  margin-top: 2px;
}

.charts-row {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 14px;
}

.pie-row {
  grid-template-columns: 1fr 2fr;
}

.summary-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 12px 24px;
}

.summary-block {
  min-width: 0;
}

.summary-title {
  font-size: 14px;
  font-weight: 600;
  color: #303133;
  margin-bottom: 10px;
}

.summary-row {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-bottom: 10px;
}

.summary-name {
  width: 52px;
  font-size: 13px;
  color: #606266;
  flex-shrink: 0;
}

.summary-progress {
  flex: 1;
}

.summary-value {
  width: 88px;
  text-align: right;
  font-size: 13px;
  color: #303133;
  flex-shrink: 0;
}

@media (max-width: 1200px) {
  .stat-cards {
    grid-template-columns: repeat(2, 1fr);
  }

  .charts-row,
  .pie-row {
    grid-template-columns: 1fr;
  }
}
</style>
