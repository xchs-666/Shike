import { request } from '@/utils/http';
import type { FeedbackItem, FeedbackListData, FeedbackSubmitRequest } from '@/types/api';

export const feedbackApi = {
  submit(payload: FeedbackSubmitRequest) {
    return request<FeedbackItem>({
      url: '/api/feedback',
      method: 'POST',
      data: payload as unknown as Record<string, unknown>,
    });
  },

  my(page = 1, size = 20) {
    return request<FeedbackListData>({
      url: '/api/feedback/my',
      method: 'GET',
      data: { page, size },
    });
  },
};
