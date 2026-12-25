import { request } from '@/utils/http';
import type { ConsultAdvice } from '@/types/api';

export const consultApi = {
  /** 获取今日 AI 营养师建议：摄入 − 基础代谢 + 三种目标的运动方案。 */
  advice() {
    return request<ConsultAdvice>({
      url: '/api/consult/advice',
      method: 'GET',
    });
  },
};
