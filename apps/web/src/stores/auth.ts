import { computed, ref } from 'vue';
import { defineStore } from 'pinia';
import { authApi } from '@/api/auth';
import type { AuthData, User } from '@/types/api';
import {
  clearStoredSession,
  getStoredToken,
  getStoredUser,
  onSessionExpired,
  saveStoredSession,
  saveStoredUser,
} from '@/utils/session';

export const useAuthStore = defineStore('auth', () => {
  const token = ref<string>(getStoredToken());
  const user = ref<User | null>(getStoredUser());
  const isLoggedIn = computed(() => Boolean(token.value));

  // http 层收到 401 后会调用 expireSession()，这里同步清空内存状态，
  // 避免 uni.reLaunch 到登录页后仍被判定为“已登录”而跳回首页形成死循环。
  onSessionExpired(() => {
    token.value = '';
    user.value = null;
  });

  function setSession(data: AuthData) {
    token.value = data.token;
    user.value = data.user;
    saveStoredSession(data.token, data.user);
  }

  function clear() {
    token.value = '';
    user.value = null;
    clearStoredSession();
  }

  async function login(username: string, password: string) {
    const data = await authApi.login(username, password);
    setSession(data);
    return data;
  }

  async function register(username: string, password: string, nickname?: string) {
    const data = await authApi.register(username, password, nickname);
    setSession(data);
    return data;
  }

  async function fetchMe() {
    const data = await authApi.me();
    user.value = data;
    saveStoredUser(data);
    return data;
  }

  function setUser(data: User) {
    user.value = data;
    saveStoredUser(data);
  }

  async function logout() {
    try {
      await authApi.logout();
    } finally {
      clear();
    }
  }

  return {
    token,
    user,
    isLoggedIn,
    login,
    register,
    fetchMe,
    setUser,
    logout,
    clear,
  };
});
