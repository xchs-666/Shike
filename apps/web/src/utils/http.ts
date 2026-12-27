import type { ApiResponse } from '@/types/api';
import { expireSession, getStoredToken } from '@/utils/session';

const ENV_API_BASE_URL =
  (import.meta.env.VITE_API_BASE_URL as string | undefined) ||
  (import.meta.env.DEV ? 'http://127.0.0.1:8081' : '');

export const API_BASE_STORAGE_KEY = 'shike_api_base_url';

export function normalizeApiBaseUrl(value: string): string {
  const normalized = value.trim().replace(/\/+$/, '');
  if (!normalized) {
    return '';
  }
  if (!/^https?:\/\/[^\s/]+/i.test(normalized)) {
    throw new Error('服务器地址需要以 http:// 或 https:// 开头');
  }
  return normalized;
}

export function getDefaultApiBaseUrl(): string {
  return normalizeApiBaseUrl(ENV_API_BASE_URL);
}

export function getStoredApiBaseUrl(): string {
  try {
    const stored = uni.getStorageSync(API_BASE_STORAGE_KEY) as string | undefined;
    return stored ? normalizeApiBaseUrl(stored) : '';
  } catch {
    return '';
  }
}

/** 每次请求时读取，支持安装包内切换局域网服务器地址。 */
export function getApiBaseUrl(): string {
  return getStoredApiBaseUrl() || getDefaultApiBaseUrl();
}

export function setApiBaseUrl(value: string): void {
  const normalized = normalizeApiBaseUrl(value);
  if (normalized) {
    uni.setStorageSync(API_BASE_STORAGE_KEY, normalized);
  } else {
    uni.removeStorageSync(API_BASE_STORAGE_KEY);
  }
}

export type HttpMethod = 'GET' | 'POST' | 'PUT' | 'DELETE';

export interface RequestOptions {
  url: string;
  method?: HttpMethod;
  data?: Record<string, unknown>;
  auth?: boolean;
}

export function request<T>(options: RequestOptions): Promise<T> {
  const token = getStoredToken();
  const header: Record<string, string> = {
    'Content-Type': 'application/json',
  };
  if (options.auth !== false && token) {
    header.Authorization = `Bearer ${token}`;
  }

  return new Promise<T>((resolve, reject) => {
    uni.request({
      url: `${getApiBaseUrl()}${options.url}`,
      method: options.method || 'GET',
      data: options.data,
      header,
      success: (response) => {
        const body = response.data as ApiResponse<T> | undefined;
        if (response.statusCode >= 200 && response.statusCode < 300 && body?.code === 'OK') {
          resolve(body.data);
          return;
        }

        if (response.statusCode === 401 && options.auth !== false) {
          // 同时清掉 storage 和 Pinia 中的会话，否则登录页会把已清空的会话误判为已登录。
          expireSession();
          uni.reLaunch({ url: '/pages/login/login' });
        }
        reject(new Error(body?.message || '请求失败，请稍后再试'));
      },
      fail: (error) => {
        reject(new Error(error.errMsg || '网络错误，请检查后端是否启动'));
      },
    });
  });
}
