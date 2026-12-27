import { request } from '@/utils/http';
import type {
  ConsultAdvice,
  ConsultData,
  ConsultHistoryData,
  ConsultQuotaData,
} from '@/types/api';

export const consultApi = {
  /** 获取“今日建议”：摄入 − 基础代谢 + 三种目标的运动方案。 */
  advice() {
    return request<ConsultAdvice>({
      url: '/api/consult/advice',
      method: 'GET',
    });
  },

  /** 向 AI 营养师提一个单轮问题；后端会带入今日记录并调用 DeepSeek。 */
  ask(question: string) {
    return request<ConsultData>({
      url: '/api/consult',
      method: 'POST',
      data: { question },
    });
  },

  /** 膳食指南技能：结合今日摄入分析营养缺口并推荐具体食物。 */
  nutritionGaps() {
    return request<ConsultData>({
      url: '/api/consult/nutrition-gaps',
      method: 'POST',
    });
  },

  quota() {
    return request<ConsultQuotaData>({
      url: '/api/consult/quota',
      method: 'GET',
    });
  },

  history(page = 1, size = 20) {
    return request<ConsultHistoryData>({
      url: '/api/consult/history',
      method: 'GET',
      data: { page, size },
    });
  },
};
