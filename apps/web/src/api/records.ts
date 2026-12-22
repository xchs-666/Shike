import { request } from '@/utils/http';
import type { RecordCreateRequest, RecordItem, RecordListData } from '@/types/api';

export const recordsApi = {
  list(date?: string) {
    return request<RecordListData>({
      url: '/api/records',
      method: 'GET',
      data: date ? { date } : undefined,
    });
  },
  create(payload: RecordCreateRequest) {
    return request<RecordItem>({
      url: '/api/records',
      method: 'POST',
      data: payload as unknown as Record<string, unknown>,
    });
  },
};
