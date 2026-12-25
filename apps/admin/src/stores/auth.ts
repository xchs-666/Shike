import { computed, ref } from 'vue';
import { defineStore } from 'pinia';
import { post } from '@/api/http';
import type { AdminUser, LoginResult } from '@/types/api';
import router from '@/router';

export const TOKEN_STORAGE_KEY = 'shike_admin_token';
export const USER_STORAGE_KEY = 'shike_admin_user';

function readStoredUser(): AdminUser | null {
  const raw = localStorage.getItem(USER_STORAGE_KEY);
  if (!raw) return null;
  try {
    return JSON.parse(raw) as AdminUser;
  } catch {
    return null;
  }
}

export const useAuthStore = defineStore('auth', () => {
  const token = ref<string | null>(localStorage.getItem(TOKEN_STORAGE_KEY));
  const user = ref<AdminUser | null>(readStoredUser());

  const isLoggedIn = computed(() => Boolean(token.value));
  const isAdmin = computed(() => user.value?.role === 'ADMIN');

  async function login(username: string, password: string): Promise<void> {
    const result = await post<LoginResult>('/auth/login', { username, password });
    token.value = result.token;
    user.value = result.user;
    localStorage.setItem(TOKEN_STORAGE_KEY, result.token);
    localStorage.setItem(USER_STORAGE_KEY, JSON.stringify(result.user));
  }

  function logout(): void {
    token.value = null;
    user.value = null;
    localStorage.removeItem(TOKEN_STORAGE_KEY);
    localStorage.removeItem(USER_STORAGE_KEY);
    void router.replace('/login');
  }

  return { token, user, isLoggedIn, isAdmin, login, logout };
});
