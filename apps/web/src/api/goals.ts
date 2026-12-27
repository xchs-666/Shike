import { request } from '@/utils/http';
import type { GoalData, GoalUpsertRequest } from '@/types/api';

export const goalsApi = {
  get() {
    return request<GoalData>({
      url: '/api/goals',
      method: 'GET',
    });
  },

  save(data: GoalUpsertRequest) {
    return request<GoalData>({
      url: '/api/goals',
      method: 'PUT',
      data: { ...data },
    });
  },
};
