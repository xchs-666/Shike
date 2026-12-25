<script setup lang="ts">
import { computed, onMounted, ref } from 'vue';
import { ElMessage } from 'element-plus';
import type { EChartsOption } from 'echarts';
import BaseChart from '@/components/BaseChart.vue';
import { statsApi } from '@/api';
import type { SegmentItem, SegmentsData } from '@/types/api';

const PIE_COLORS = ['#2F9E6E', '#4A90D9', '#F2A65A', '#8E6BC8', '#5BB8C4', '#E07B54'];

const loading = ref(false);
const failed = ref(false);
const segments = ref<SegmentsData | null>(null);

interface SegmentGroup {
  key: string;
  title: string;
  chartType: 'pie' | 'bar';
  data: SegmentItem[];
}

const groups = computed<SegmentGroup[]>(() => {
  const data = segments.value;
  if (!data) return [];
  return [
    { key: 'gender', title: '性别分布', chartType: 'pie', data: data.gender },
    { key: 'age', title: '年龄分布', chartType: 'bar', data: data.age },
    { key: 'goal', title: '目标分布', chartType: 'pie', data: data.goal },
    { key: 'feedbackStatus', title: '反馈状态分布', chartType: 'pie', data: data.feedbackStatus },
  ];
});

async function load(): Promise<void> {
  loading.value = true;
  failed.value = false;
  try {
    segments.value = await statsApi.segments();
  } catch (error) {
    failed.value = true;
    ElMessage.error(error instanceof Error ? error.message : '分类统计加载失败');
  } finally {
    loading.value = false;
  }
}

function totalOf(data: SegmentItem[]): number {
  return data.reduce((sum, item) => sum + item.value, 0);
}

function percentOf(data: SegmentItem[], item: SegmentItem): string {
  const total = totalOf(data);
  if (total <= 0) return '0.0%';
  return `${((item.value / total) * 100).toFixed(1)}%`;
}

function chartOption(group: SegmentGroup): EChartsOption {
  if (group.chartType === 'bar') {
    return {
      color: PIE_COLORS,
      tooltip: { trigger: 'axis', axisPointer: { type: 'shadow' } },
      grid: { left: 48, right: 24, top: 32, bottom: 32 },
      xAxis: { type: 'category', data: group.data.map((item) => item.name), axisLabel: { interval: 0 } },
      yAxis: { type: 'value', minInterval: 1 },
      series: [
        {
          type: 'bar',
          barWidth: 36,
          data: group.data.map((item) => item.value),
          itemStyle: { borderRadius: [4, 4, 0, 0] },
        },
      ],
    };
  }
  return {
    color: PIE_COLORS,
    tooltip: { trigger: 'item', formatter: '{b}: {c}（{d}%）' },
    legend: { orient: 'vertical', left: 'left', top: 'center' },
    series: [
      {
        type: 'pie',
        radius: ['34%', '60%'],
        center: ['60%', '50%'],
        itemStyle: { borderRadius: 4, borderColor: '#ffffff', borderWidth: 2 },
        label: { formatter: '{b}: {d}%' },
        data: group.data.map((item) => ({ name: item.name, value: item.value })),
      },
    ],
  };
}

onMounted(() => {
  void load();
});
</script>

<template>
  <div class="page">
    <div v-if="failed && !segments" class="error-box segment-error">
      <div class="error-title">分类统计加载失败</div>
      <el-button type="primary" size="small" @click="load">重试</el-button>
    </div>
    <el-row v-else v-loading="loading" :gutter="14">
      <el-col v-for="group in groups" :key="group.key" :xs="24" :sm="12" class="segment-col">
        <el-card shadow="never">
          <template #header><span class="card-heading">{{ group.title }}</span></template>
          <BaseChart :option="chartOption(group)" height="260px" />
          <div class="segment-table">
            <div class="segment-table-head">
              <span>分类</span>
              <span>数量</span>
              <span>占比</span>
            </div>
            <div v-for="item in group.data" :key="item.name" class="segment-table-row">
              <span>{{ item.name }}</span>
              <span>{{ item.value }}</span>
              <span>{{ percentOf(group.data, item) }}</span>
            </div>
            <div v-if="group.data.length === 0" class="segment-table-empty">暂无数据</div>
            <div class="segment-table-row segment-table-total">
              <span>合计</span>
              <span>{{ totalOf(group.data) }}</span>
              <span>100%</span>
            </div>
          </div>
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<style scoped>
.segment-error {
  background-color: #ffffff;
  border: 1px solid var(--shike-border);
  border-radius: 8px;
}

.segment-col {
  margin-bottom: 14px;
}

.segment-table {
  margin-top: 8px;
  border: 1px solid var(--shike-border);
  border-radius: 6px;
  overflow: hidden;
}

.segment-table-head,
.segment-table-row {
  display: grid;
  grid-template-columns: 2fr 1fr 1fr;
  gap: 8px;
  padding: 8px 12px;
  font-size: 13px;
  color: #606266;
}

.segment-table-head {
  background-color: #f5f7f6;
  color: #909399;
}

.segment-table-row {
  border-top: 1px solid var(--shike-border);
}

.segment-table-row span:nth-child(2),
.segment-table-row span:nth-child(3) {
  text-align: right;
}

.segment-table-total {
  background-color: #fafbfa;
  font-weight: 600;
  color: #303133;
}

.segment-table-empty {
  padding: 12px;
  text-align: center;
  font-size: 13px;
  color: #c0c4cc;
  border-top: 1px solid var(--shike-border);
}
</style>
