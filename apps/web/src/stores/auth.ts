import { computed, ref } from 'vue';
import { defineStore } from 'pinia';
import { authApi } from '@/api/auth';
import type { AuthData, User } from '@/types/api';

const TOKEN_KEY = 'shike_token';
const USER_KEY = 'shike_user';

export const useAuthStore = defineStore('auth', () => {
  const token = ref<string>((uni.getStorageSync(TOKEN_KEY) as string) || '');
  const user = ref<User | null>((uni.getStorageSync(USER_KEY) as User) || null);
  const isLoggedIn = computed(() => Boolean(token.value));

  function setSession(data: AuthData) {
    token.value = data.token;
    user.value = data.user;
    uni.setStorageSync(TOKEN_KEY, data.token);
    uni.setStorageSync(USER_KEY, data.user);
  }

  function clear() {
    token.value = '';
    user.value = null;
    uni.removeStorageSync(TOKEN_KEY);
    uni.removeStorageSync(USER_KEY);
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
    uni.setStorageSync(USER_KEY, data);
    return data;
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
    logout,
    clear,
  };
});
