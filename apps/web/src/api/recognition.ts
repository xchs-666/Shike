import type { ApiResponse, RecognitionData } from '@/types/api';
import { getApiBaseUrl } from '@/utils/http';

export const recognitionApi = {
  analyze(filePath: string, topNum = 5) {
    const token = uni.getStorageSync('shike_token') as string | undefined;
    const header: Record<string, string> = {};
    if (token) {
      header.Authorization = `Bearer ${token}`;
    }

    return new Promise<RecognitionData>((resolve, reject) => {
      uni.uploadFile({
        url: `${getApiBaseUrl()}/api/recognition/analyze`,
        filePath,
        name: 'image',
        formData: { topNum: String(topNum) },
        header,
        success: (response) => {
          let body: ApiResponse<RecognitionData> | undefined;
          try {
            body = JSON.parse(response.data) as ApiResponse<RecognitionData>;
          } catch {
            body = undefined;
          }

          if (response.statusCode >= 200 && response.statusCode < 300 && body?.code === 'OK') {
            resolve(body.data);
            return;
          }
          if (response.statusCode === 401) {
            uni.removeStorageSync('shike_token');
            uni.removeStorageSync('shike_user');
            uni.reLaunch({ url: '/pages/login/login' });
          }
          reject(new Error(body?.message || `识别失败（HTTP ${response.statusCode}）`));
        },
        fail: (error) => {
          reject(new Error(error.errMsg || '上传失败，请检查网络和后端服务'));
        },
      });
    });
  },
};
