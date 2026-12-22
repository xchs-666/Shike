import { request } from '@/utils/http';
import type { RecordListData } from '@/types/api';

export const recordsApi = {
  list(date?: string) {
    return request<RecordListData>({
      url: '/api/records',
      method: 'GET',
      data: date ? { date } : undefined,
    });
  },
};
