<template>
  <view class="page">
    <view class="hero-card">
      <view class="hero-head">
        <view class="hero-badge">AI</view>
        <view class="hero-copy">
          <text class="hero-title">AI 营养师</text>
          <text class="hero-subtitle">只基于今天的真实记录，给你具体、可执行的饮食建议</text>
        </view>
      </view>
      <view class="hero-foot">
        <text class="quota-pill">{{ quotaLabel }}</text>
        <view class="advice-link" @click="goAdvice">今日建议 →</view>
      </view>
    </view>

    <view class="notice-card">
      <text class="notice-text">
        每次提问都会重新读取今日记录。当前为单轮咨询：历史会展示，但不会带入下一次回答。
      </text>
    </view>

    <view class="skill-card">
      <view class="skill-copy">
        <text class="skill-badge">膳食指南 · 新技能</text>
        <text class="skill-title">分析今日营养缺口</text>
        <text class="skill-sub">先看可能缺哪些营养素，再推荐苹果、草鱼、鸡腿等具体食物。</text>
      </view>
      <view
        class="skill-action"
        :class="{ disabled: sending || quotaExhausted }"
        @click="useSuggestion(NUTRITION_GAP_QUESTION)"
      >
        {{ sending ? '思考中' : '开始' }}
      </view>
    </view>

    <view class="suggestions" v-if="showSuggestions">
      <text
        v-for="suggestion in suggestions"
        :key="suggestion"
        class="suggestion-chip"
        @click="useSuggestion(suggestion)"
      >
        {{ suggestion }}
      </text>
    </view>

    <view class="chat-list">
      <view
        v-for="message in messages"
        :key="message.id"
        class="message-row"
        :class="message.role"
      >
        <view v-if="message.role === 'assistant'" class="ai-avatar">AI</view>
        <view class="bubble" :class="message.role">
          <text class="bubble-text" user-select>{{ message.content }}</text>
          <text v-if="messageMeta(message)" class="bubble-meta">{{ messageMeta(message) }}</text>
        </view>
      </view>

      <view v-if="sending" class="message-row assistant">
        <view class="ai-avatar">AI</view>
        <view class="bubble assistant">
          <text class="typing-text">正在结合今日记录分析…</text>
        </view>
      </view>
    </view>

    <view v-if="errorMessage" class="error-card">
      <text class="error-text">{{ errorMessage }}</text>
      <text class="retry-text" @click="retry">重试</text>
    </view>

    <view v-if="quotaExhausted" class="limit-card">
      <text class="limit-text">今日咨询次数已用完，明天再来提问吧。</text>
    </view>

    <view class="composer-card">
      <textarea
        class="composer-input"
        v-model="question"
        maxlength="500"
        auto-height
        :disabled="sending"
        placeholder="例如：今天晚餐怎么搭配更合适？"
      />
      <view class="composer-bottom">
        <text class="composer-count">{{ question.length }}/500</text>
        <view class="send-button" :class="{ disabled: !canSend }" @click="sendQuestion">
          {{ sending ? '思考中' : '发送' }}
        </view>
      </view>
    </view>

    <text class="disclaimer">AI 建议仅供参考，不能替代医生或注册营养师。</text>
  </view>
</template>

<script setup lang="ts">
import { computed, nextTick, ref } from 'vue';
import { onShow } from '@dcloudio/uni-app';
import { consultApi } from '@/api/consult';
import { useAuthStore } from '@/stores/auth';
import type { ConsultHistoryData, ConsultQuotaData } from '@/types/api';

interface ChatMessage {
  id: string;
  role: 'user' | 'assistant';
  content: string;
  createdAt?: string;
  model?: string | null;
}

const WELCOME_MESSAGE =
  '你好，我是食刻 AI 营养师。你可以问我今天的饮食搭配、下一餐怎么吃，或者根据今天的记录聊聊具体建议。';
const NUTRITION_GAP_QUESTION =
  '请根据《中国居民膳食指南（2022）》分析我今天的营养缺口，并为每个缺口推荐具体食物，不要推荐菜名或保健品。';
const suggestions = ['今天的营养搭配怎么样？', '下一餐怎么吃更合适？', '今天的热量需要调整吗？'];

const auth = useAuthStore();
const quota = ref<ConsultQuotaData | null>(null);
const messages = ref<ChatMessage[]>([
  { id: 'welcome', role: 'assistant', content: WELCOME_MESSAGE },
]);
const question = ref('');
const sending = ref(false);
const loading = ref(false);
const errorMessage = ref('');
let localId = 0;

const quotaExhausted = computed(
  () => quota.value !== null && !quota.value.unlimited && quota.value.remaining <= 0,
);
const quotaLabel = computed(() =>
  quota.value
    ? quota.value.unlimited
      ? '管理员 · 不限次'
      : `今日还可咨询 ${quota.value.remaining} 次`
    : '正在读取咨询次数',
);
const canSend = computed(
  () => !sending.value && question.value.trim().length > 0 && !quotaExhausted.value,
);
const showSuggestions = computed(
  () =>
    !loading.value &&
    !sending.value &&
    messages.value.filter((message) => message.role === 'user').length === 0,
);

function formatMessageTime(value?: string): string {
  if (!value) {
    return '';
  }
  const date = new Date(value);
  if (Number.isNaN(date.getTime())) {
    return '';
  }
  const now = new Date();
  const time = `${String(date.getHours()).padStart(2, '0')}:${String(date.getMinutes()).padStart(2, '0')}`;
  if (date.toDateString() === now.toDateString()) {
    return time;
  }
  return `${date.getMonth() + 1}月${date.getDate()}日 ${time}`;
}

function messageMeta(message: ChatMessage): string {
  const parts: string[] = [];
  if (message.model === 'mock') {
    parts.push('演示模式');
  }
  const time = formatMessageTime(message.createdAt);
  if (time) {
    parts.push(time);
  }
  return parts.join(' · ');
}

function mapHistory(history: ConsultHistoryData): ChatMessage[] {
  const mapped: ChatMessage[] = [
    { id: 'welcome', role: 'assistant', content: WELCOME_MESSAGE },
  ];
  const items = history.items
    .filter((item) => item.status === 'SUCCESS' && item.answer)
    .slice()
    .reverse();
  for (const item of items) {
    mapped.push({
      id: `history-${item.id}-question`,
      role: 'user',
      content: item.question,
      createdAt: item.createdAt,
    });
    mapped.push({
      id: `history-${item.id}-answer`,
      role: 'assistant',
      content: item.answer || '',
      createdAt: item.createdAt,
    });
  }
  return mapped;
}

async function scrollToBottom(): Promise<void> {
  await nextTick();
  setTimeout(() => {
    uni.pageScrollTo({ scrollTop: 999999, duration: 150 });
  }, 50);
}

async function loadPage(): Promise<void> {
  if (!auth.token) {
    uni.reLaunch({ url: '/pages/login/login' });
    return;
  }
  if (loading.value || sending.value) {
    return;
  }
  loading.value = true;
  errorMessage.value = '';
  try {
    const [quotaData, history] = await Promise.all([
      consultApi.quota(),
      consultApi.history(1, 10),
    ]);
    quota.value = quotaData;
    messages.value = mapHistory(history);
    await scrollToBottom();
  } catch (error) {
    errorMessage.value = error instanceof Error ? error.message : '加载咨询记录失败，请稍后重试';
  } finally {
    loading.value = false;
  }
}

onShow(() => {
  void loadPage();
});

function useSuggestion(suggestion: string): void {
  question.value = suggestion;
  void sendQuestion();
}

async function sendQuestion(): Promise<void> {
  const text = question.value.trim();
  if (!text || sending.value) {
    return;
  }
  if (quotaExhausted.value) {
    errorMessage.value = '今日咨询次数已用完，请明天再试';
    return;
  }

  const userMessage: ChatMessage = {
    id: `local-user-${Date.now()}-${localId++}`,
    role: 'user',
    content: text,
    createdAt: new Date().toISOString(),
  };
  errorMessage.value = '';
  sending.value = true;
  messages.value.push(userMessage);
  question.value = '';
  await scrollToBottom();

  try {
    const data = await consultApi.ask(text);
    messages.value.push({
      id: `local-assistant-${Date.now()}-${localId++}`,
      role: 'assistant',
      content: data.answer,
      createdAt: new Date().toISOString(),
      model: data.model,
    });
    if (quota.value && !quota.value.unlimited) {
      quota.value = {
        ...quota.value,
        remaining: data.remainingQuota,
        used: Math.max(0, quota.value.limit - data.remainingQuota),
      };
    }
  } catch (error) {
    messages.value = messages.value.filter((message) => message.id !== userMessage.id);
    question.value = text;
    errorMessage.value = error instanceof Error ? error.message : 'AI 营养师暂时无法回答，请稍后重试';
  } finally {
    sending.value = false;
    await scrollToBottom();
  }
}

function retry(): void {
  if (question.value.trim()) {
    void sendQuestion();
    return;
  }
  void loadPage();
}

function goAdvice(): void {
  uni.navigateTo({ url: '/pages/consult/consult' });
}
</script>

<style>
.page {
  max-width: 480px;
  margin: 0 auto;
  padding: 16px 16px 32px;
}

.hero-card {
  padding: 20px;
  border-radius: 24px;
  color: #ffffff;
  background: linear-gradient(135deg, #1f6f4a 0%, #2f9e6e 100%);
  box-shadow: 0 12px 30px rgba(31, 111, 74, 0.18);
}

.hero-head {
  display: flex;
  align-items: center;
  gap: 12px;
}

.hero-badge {
  flex: 0 0 auto;
  width: 44px;
  height: 44px;
  border-radius: 14px;
  background: rgba(255, 255, 255, 0.16);
  font-size: 15px;
  font-weight: 800;
  display: flex;
  align-items: center;
  justify-content: center;
}

.hero-copy {
  flex: 1;
  min-width: 0;
}

.hero-title {
  display: block;
  font-size: 21px;
  font-weight: 800;
  color: #ffffff;
}

.hero-subtitle {
  display: block;
  margin-top: 6px;
  font-size: 12px;
  line-height: 1.6;
  color: rgba(255, 255, 255, 0.82);
}

.hero-foot {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 10px;
  margin-top: 18px;
}

.quota-pill {
  padding: 6px 10px;
  border-radius: 999px;
  background: rgba(255, 255, 255, 0.14);
  font-size: 11px;
}

.advice-link {
  flex: 0 0 auto;
  padding: 6px 10px;
  border: 1px solid rgba(255, 255, 255, 0.28);
  border-radius: 999px;
  color: #ffffff;
  font-size: 12px;
  font-weight: 700;
}

.notice-card {
  margin-top: 12px;
  padding: 12px 14px;
  border-radius: 14px;
  background: #e8f5ee;
}

.notice-text {
  font-size: 12px;
  line-height: 1.65;
  color: #1f6f4a;
}

.skill-card {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-top: 12px;
  padding: 14px;
  border-radius: 16px;
  border: 1px solid #f0dfc2;
  background: #fff9ef;
}

.skill-copy {
  flex: 1;
  min-width: 0;
}

.skill-badge {
  display: inline-block;
  padding: 3px 8px;
  border-radius: 999px;
  background: #f7e7c8;
  color: #8a5a15;
  font-size: 10px;
  font-weight: 600;
}

.skill-title {
  display: block;
  margin-top: 5px;
  font-size: 14px;
  font-weight: 700;
  color: #1f2933;
}

.skill-sub {
  display: block;
  margin-top: 3px;
  font-size: 11px;
  line-height: 1.55;
  color: #6b7280;
}

.skill-action {
  flex-shrink: 0;
  padding: 8px 14px;
  border-radius: 999px;
  background: #d99a35;
  color: #ffffff;
  font-size: 12px;
  font-weight: 700;
}

.skill-action.disabled {
  opacity: 0.55;
}

.suggestions {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin: 14px 0 4px;
}

.suggestion-chip {
  padding: 8px 12px;
  border: 1px solid #d6eee0;
  border-radius: 999px;
  background: #ffffff;
  color: #1f6f4a;
  font-size: 12px;
}

.chat-list {
  margin-top: 16px;
}

.message-row {
  display: flex;
  align-items: flex-start;
  gap: 8px;
  margin-bottom: 14px;
}

.message-row.user {
  justify-content: flex-end;
}

.ai-avatar {
  flex: 0 0 32px;
  width: 32px;
  height: 32px;
  border-radius: 11px;
  background: #e8f5ee;
  color: #1f6f4a;
  font-size: 11px;
  font-weight: 800;
  display: flex;
  align-items: center;
  justify-content: center;
}

.bubble {
  max-width: 82%;
  padding: 12px 14px;
  border-radius: 18px;
  background: #ffffff;
  box-shadow: 0 4px 14px rgba(31, 111, 74, 0.05);
}

.bubble.assistant {
  border-top-left-radius: 6px;
}

.bubble.user {
  border-top-right-radius: 6px;
  background: #2f9e6e;
}

.bubble-text {
  display: block;
  white-space: pre-wrap;
  word-break: break-word;
  color: #1f2933;
  font-size: 14px;
  line-height: 1.75;
}

.bubble.user .bubble-text {
  color: #ffffff;
}

.bubble-meta {
  display: block;
  margin-top: 4px;
  text-align: right;
  color: #9ca3af;
  font-size: 10px;
}

.bubble.user .bubble-meta {
  color: rgba(255, 255, 255, 0.72);
}

.typing-text {
  color: #6b7280;
  font-size: 13px;
}

.error-card {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
  margin-top: 8px;
  padding: 12px 14px;
  border-radius: 14px;
  background: #fff3f1;
}

.error-text {
  flex: 1;
  color: #c2412d;
  font-size: 12px;
  line-height: 1.5;
}

.retry-text {
  flex: 0 0 auto;
  color: #1f6f4a;
  font-size: 12px;
  font-weight: 700;
}

.limit-card {
  margin-top: 8px;
  padding: 12px 14px;
  border-radius: 14px;
  background: #fff8e6;
}

.limit-text {
  color: #7a5a00;
  font-size: 12px;
  line-height: 1.5;
}

.composer-card {
  margin-top: 18px;
  padding: 12px 14px;
  border: 1px solid #d6eee0;
  border-radius: 18px;
  background: #ffffff;
  box-shadow: 0 8px 24px rgba(31, 111, 74, 0.06);
}

.composer-input {
  width: 100%;
  min-height: 48px;
  color: #1f2933;
  font-size: 14px;
  line-height: 1.6;
}

.composer-bottom {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-top: 8px;
}

.composer-count {
  color: #9ca3af;
  font-size: 11px;
}

.send-button {
  padding: 7px 18px;
  border-radius: 999px;
  background: #2f9e6e;
  color: #ffffff;
  font-size: 13px;
  font-weight: 700;
}

.send-button.disabled {
  background: #c9d8d1;
}

.disclaimer {
  display: block;
  margin-top: 12px;
  text-align: center;
  color: #9ca3af;
  font-size: 10px;
  line-height: 1.6;
}
</style>
