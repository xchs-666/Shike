import { request } from '@/utils/http';
import type { RecordCreateRequest, RecordItem, RecordListData } from '@/types/api';

const ALL_PAGE_SIZE = 100;

function list(date?: string, page = 1, size = 20) {
  return request<RecordListData>({
    url: '/api/records',
    method: 'GET',
    data: {
      ...(date ? { date } : {}),
      page,
      size,
    },
  });
}

export const recordsApi = {
  list,

  /** 拉取某一天的全部记录，保证首页/记录页的热量合计不是只统计第一页。 */
  async listAll(date?: string): Promise<RecordItem[]> {
    const first = await list(date, 1, ALL_PAGE_SIZE);
    if (first.items.length >= first.total) {
      return first.items;
    }

    const items = [...first.items];
    const pageCount = Math.ceil(first.total / ALL_PAGE_SIZE);
    for (let page = 2; page <= pageCount; page += 1) {
      const next = await list(date, page, ALL_PAGE_SIZE);
      if (next.items.length === 0) {
        break;
      }
      items.push(...next.items);
    }
    return items;
  },

  create(payload: RecordCreateRequest) {
    return request<RecordItem>({
      url: '/api/records',
      method: 'POST',
      data: payload as unknown as Record<string, unknown>,
    });
  },
};
