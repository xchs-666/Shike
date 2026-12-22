<template>
  <view class="page login-page">
    <view class="brand">
      <view class="brand-mark">食</view>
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

    <text class="footer-note">AI 建议仅供参考，不能替代医生或注册营养师。</text>
  </view>
</template>

<script setup lang="ts">
import { onShow } from '@dcloudio/uni-app';
import { ref } from 'vue';
import { useAuthStore } from '@/stores/auth';

const auth = useAuthStore();
const mode = ref<'login' | 'register'>('login');
const username = ref('');
const password = ref('');
const nickname = ref('');
const submitting = ref(false);
const errorMessage = ref('');

onShow(() => {
  if (auth.isLoggedIn) {
    uni.switchTab({ url: '/pages/index/index' });
  }
});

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
  width: 64px;
  height: 64px;
  border-radius: 22px;
  background: linear-gradient(135deg, #2f9e6e, #1f6f4a);
  color: #ffffff;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 30px;
  font-weight: 700;
  box-shadow: 0 12px 26px rgba(31, 111, 74, 0.2);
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
</style>
