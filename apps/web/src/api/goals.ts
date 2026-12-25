import { request } from '@/utils/http';
import type { GoalData } from '@/types/api';

export const goalsApi = {
  get() {
    return request<GoalData>({
      url: '/api/goals',
      method: 'GET',
    });
  },
};
