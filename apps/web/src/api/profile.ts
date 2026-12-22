import { request } from '@/utils/http';
import type { ProfileData, ProfileUpsertRequest } from '@/types/api';

export const profileApi = {
  get() {
    return request<ProfileData>({
      url: '/api/profile',
      method: 'GET',
    });
  },

  save(data: ProfileUpsertRequest) {
    return request<ProfileData>({
      url: '/api/profile',
      method: 'PUT',
      data: { ...data },
    });
  },
};
