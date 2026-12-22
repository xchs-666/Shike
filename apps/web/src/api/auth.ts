import { request } from '@/utils/http';
import type { AuthData, User } from '@/types/api';

export const authApi = {
  login(username: string, password: string) {
    return request<AuthData>({
      url: '/api/auth/login',
      method: 'POST',
      data: { username, password },
      auth: false,
    });
  },

  register(username: string, password: string, nickname?: string) {
    return request<AuthData>({
      url: '/api/auth/register',
      method: 'POST',
      data: { username, password, nickname },
      auth: false,
    });
  },

  me() {
    return request<User>({ url: '/api/auth/me' });
  },

  logout() {
    return request<null>({ url: '/api/auth/logout', method: 'POST' });
  },
};
