import type { User } from '@/types/api';

export const TOKEN_KEY = 'shike_token';
export const USER_KEY = 'shike_user';

type SessionExpiredListener = () => void;
const sessionExpiredListeners = new Set<SessionExpiredListener>();

export function getStoredToken(): string {
  return (uni.getStorageSync(TOKEN_KEY) as string) || '';
}

export function getStoredUser(): User | null {
  return (uni.getStorageSync(USER_KEY) as User) || null;
}

export function saveStoredSession(token: string, user: User): void {
  uni.setStorageSync(TOKEN_KEY, token);
  uni.setStorageSync(USER_KEY, user);
}

export function saveStoredUser(user: User): void {
  uni.setStorageSync(USER_KEY, user);
}

export function clearStoredSession(): void {
  uni.removeStorageSync(TOKEN_KEY);
  uni.removeStorageSync(USER_KEY);
}

export function onSessionExpired(listener: SessionExpiredListener): void {
  sessionExpiredListeners.add(listener);
}

/**
 * 清空持久化会话并通知内存中的状态（例如 Pinia store）同步失效。
 * 由 http 层在收到 401 时调用，避免只清 storage 导致内存 token 残留。
 */
export function expireSession(): void {
  clearStoredSession();
  sessionExpiredListeners.forEach((listener) => listener());
}
