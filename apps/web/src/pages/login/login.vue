<template>
  <view class="page login-page">
    <view class="brand">
      <image class="brand-mark" src="/static/images/logo.png" mode="aspectFill" />
      <view class="brand-text">
        <text class="brand-title">食刻</text>
        <text class="brand-subtitle">拍一张食物照片，完成一次有依据的营养记录。</text>
      </view>
    </view>

    <view class="card auth-card">
      <view class="auth-tabs">
        <view class="auth-tab" :class="{ active: mode === 'login' }" @click="mode = 'login'">登录</view>
        <view class="auth-tab" :class="{ active: mode === 'register' }" @click="mode = 'register'">注册</view>
      </view>

      <view class="field">
        <text class="field-label">用户名</text>
        <input
          class="field-input"
          v-model="username"
          placeholder="3-32 位字母 / 数字 / 下划线"
        />
      </view>

      <view class="field" v-if="mode === 'register'">
        <text class="field-label">昵称（可选）</text>
        <input class="field-input" v-model="nickname" placeholder="怎么称呼你" />
      </view>

      <view class="field">
        <text class="field-label">密码</text>
        <input class="field-input" v-model="password" password placeholder="至少 8 位" />
      </view>

      <text class="error-text" v-if="errorMessage">{{ errorMessage }}</text>

      <button
        class="primary-button"
        :loading="submitting"
        :disabled="submitting"
        @click="handleSubmit"
      >
        {{ mode === 'login' ? '登录' : '注册并进入' }}
      </button>

      <view class="demo-row" v-if="mode === 'login'">
        <text class="quiet-text">演示账号：demo / ShikeDemo#2026</text>
        <text class="link-text" @click="fillDemo">填入</text>
      </view>
    </view>

    <view v-if="allowServerSettings" class="server-bar">
      <text class="quiet-text server-display">服务器：{{ serverDisplay }}</text>
      <text class="link-text" @click="toggleServerEditor">{{ serverEditorOpen ? '收起' : '修改' }}</text>
    </view>

    <view v-if="allowServerSettings && serverEditorOpen" class="server-editor">
      <input
        class="server-input"
        v-model="serverInput"
        placeholder="例如 http://192.168.1.10:8081"
      />
      <view class="server-editor-actions">
        <button class="server-save" @click="saveServer">保存地址</button>
        <text class="link-text" @click="resetServer">恢复默认</text>
      </view>
      <text class="server-message">{{ serverMessage }}</text>
      <text class="quiet-text">手机和电脑连接同一个 Wi-Fi，填写电脑的局域网 IP 和端口。</text>
    </view>

    <text class="footer-note">AI 建议仅供参考，不能替代医生或注册营养师。</text>
  </view>
</template>

<script setup lang="ts">
import { onShow } from '@dcloudio/uni-app';
import { ref } from 'vue';
import { useAuthStore } from '@/stores/auth';
import { getApiBaseUrl, getStoredApiBaseUrl, normalizeApiBaseUrl, setApiBaseUrl } from '@/utils/http';

const auth = useAuthStore();
const mode = ref<'login' | 'register'>('login');
const username = ref('');
const password = ref('');
const nickname = ref('');
const submitting = ref(false);
const errorMessage = ref('');
const allowServerSettings = import.meta.env.VITE_ALLOW_SERVER_OVERRIDE === 'true';
const serverEditorOpen = ref(false);
const serverDisplay = ref(getApiBaseUrl());
const serverInput = ref(getStoredApiBaseUrl() || getApiBaseUrl());
const serverMessage = ref('');

onShow(() => {
  serverDisplay.value = getApiBaseUrl();
  if (auth.isLoggedIn) {
    uni.switchTab({ url: '/pages/index/index' });
  }
});

function toggleServerEditor() {
  serverEditorOpen.value = !serverEditorOpen.value;
  if (serverEditorOpen.value) {
    serverInput.value = getStoredApiBaseUrl() || getApiBaseUrl();
    serverMessage.value = '';
  }
}

function saveServer() {
  try {
    const normalized = normalizeApiBaseUrl(serverInput.value);
    if (!normalized) {
      serverMessage.value = '请输入服务器地址';
      return;
    }
    setApiBaseUrl(normalized);
    serverDisplay.value = normalized;
    serverInput.value = normalized;
    serverMessage.value = '';
    serverEditorOpen.value = false;
    uni.showToast({ title: '服务器地址已保存', icon: 'success' });
  } catch (error) {
    serverMessage.value = error instanceof Error ? error.message : '服务器地址格式不正确';
  }
}

function resetServer() {
  setApiBaseUrl('');
  serverDisplay.value = getApiBaseUrl();
  serverInput.value = serverDisplay.value;
  serverMessage.value = '已恢复默认服务器地址';
}

function fillDemo() {
  mode.value = 'login';
  username.value = 'demo';
  password.value = 'ShikeDemo#2026';
  errorMessage.value = '';
}

async function handleSubmit() {
  if (submitting.value) {
    return;
  }
  errorMessage.value = '';

  const trimmedUsername = username.value.trim();
  if (!trimmedUsername || !password.value) {
    errorMessage.value = '请输入用户名和密码';
    return;
  }
  if (mode.value === 'register' && password.value.length < 8) {
    errorMessage.value = '密码至少 8 位';
    return;
  }

  submitting.value = true;
  try {
    if (mode.value === 'login') {
      await auth.login(trimmedUsername, password.value);
    } else {
      await auth.register(trimmedUsername, password.value, nickname.value.trim() || undefined);
    }
    uni.switchTab({ url: '/pages/index/index' });
  } catch (error) {
    errorMessage.value = error instanceof Error ? error.message : '操作失败，请稍后再试';
  } finally {
    submitting.value = false;
  }
}
</script>

<style>
.page {
  max-width: 480px;
  margin: 0 auto;
  padding: 18px 16px 32px;
}

.brand {
  display: flex;
  align-items: center;
  gap: 14px;
  padding: 36px 4px 26px;
}

.brand-mark {
  width: 68px;
  height: 68px;
  flex-shrink: 0;
  border-radius: 22px;
  display: block;
  box-shadow: 0 12px 26px rgba(31, 111, 74, 0.18);
}

.brand-text {
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.brand-title {
  font-size: 32px;
  font-weight: 800;
  color: #1f6f4a;
  letter-spacing: 1px;
}

.brand-subtitle {
  font-size: 13px;
  line-height: 1.5;
  color: #6b7280;
}

.card {
  background: #ffffff;
  border-radius: 24px;
  box-shadow: 0 8px 24px rgba(31, 111, 74, 0.06);
}

.auth-card {
  padding: 22px 20px 20px;
}

.auth-tabs {
  display: flex;
  gap: 8px;
  margin-bottom: 22px;
  padding: 4px;
  border-radius: 14px;
  background: #f1f8f4;
}

.auth-tab {
  flex: 1;
  text-align: center;
  padding: 10px 0;
  border-radius: 11px;
  font-size: 15px;
  color: #6b7280;
}

.auth-tab.active {
  color: #1f6f4a;
  font-weight: 700;
  background: #ffffff;
  box-shadow: 0 4px 12px rgba(31, 111, 74, 0.08);
}

.field {
  margin-bottom: 16px;
}

.field-label {
  display: block;
  margin-bottom: 7px;
  font-size: 13px;
  color: #4b5563;
}

.field-input {
  height: 46px;
  padding: 0 14px;
  border-radius: 13px;
  background: #f7fbf9;
  border: 1px solid #e5efe9;
  font-size: 15px;
  color: #1f2933;
}

.error-text {
  display: block;
  margin: 2px 0 8px;
  color: #d9534f;
  font-size: 13px;
  line-height: 1.5;
}

.primary-button {
  width: 100%;
  height: 48px;
  margin-top: 10px;
  border-radius: 999px;
  background: #2f9e6e;
  color: #ffffff;
  font-size: 16px;
  font-weight: 600;
  line-height: 48px;
}

.demo-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-top: 16px;
}

.quiet-text {
  font-size: 12px;
  color: #6b7280;
}

.link-text {
  font-size: 13px;
  color: #2f9e6e;
  font-weight: 600;
}

.footer-note {
  display: block;
  margin-top: 24px;
  text-align: center;
  font-size: 11px;
  color: #9ca3af;
}

.server-bar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
  margin: 14px 8px 0;
}

.server-display {
  flex: 1;
  min-width: 0;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.server-editor {
  margin-top: 10px;
  padding: 14px;
  border-radius: 16px;
  background: #ffffff;
  box-shadow: 0 8px 24px rgba(31, 111, 74, 0.06);
}

.server-input {
  width: 100%;
  height: 42px;
  padding: 0 12px;
  box-sizing: border-box;
  border: 1px solid #d6eee0;
  border-radius: 12px;
  background: #f6fbf8;
  font-size: 13px;
  color: #1f2933;
}

.server-editor-actions {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin: 10px 0 6px;
}

.server-save {
  height: 36px;
  margin: 0;
  padding: 0 16px;
  border-radius: 999px;
  background: #2f9e6e;
  color: #ffffff;
  font-size: 12px;
  line-height: 36px;
}

.server-message {
  display: block;
  min-height: 0;
  margin: 4px 0;
  font-size: 12px;
  color: #b07b2c;
}
</style>
