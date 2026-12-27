import type { ApiResponse, User } from '@/types/api';
import { getApiBaseUrl, request } from '@/utils/http';
import { expireSession } from '@/utils/session';

export const userApi = {
  updateNickname(nickname: string) {
    return request<User>({
      url: '/api/users/me',
      method: 'PUT',
      data: { nickname },
    });
  },

  uploadAvatar(filePath: string) {
    const token = uni.getStorageSync('shike_token') as string | undefined;
    const header: Record<string, string> = {};
    if (token) {
      header.Authorization = `Bearer ${token}`;
    }

    return new Promise<User>((resolve, reject) => {
      uni.uploadFile({
        url: `${getApiBaseUrl()}/api/users/me/avatar`,
        filePath,
        name: 'avatar',
        header,
        success: (response) => {
          let body: ApiResponse<User> | undefined;
          try {
            body = JSON.parse(response.data) as ApiResponse<User>;
          } catch {
            body = undefined;
          }
          if (response.statusCode >= 200 && response.statusCode < 300 && body?.code === 'OK') {
            resolve(body.data);
            return;
          }
          if (response.statusCode === 401) {
            expireSession();
            uni.reLaunch({ url: '/pages/login/login' });
          }
          reject(new Error(body?.message || `头像上传失败（HTTP ${response.statusCode}）`));
        },
        fail: (error) => {
          reject(new Error(error.errMsg || '头像上传失败，请检查网络和后端服务'));
        },
      });
    });
  },
};
