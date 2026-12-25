import { del, get, post, put } from '@/api/http';
import type {
  ChangelogItem,
  ChangelogPayload,
  ConfigListData,
  FeedbackItem,
  FeedbackStatus,
  LoginResult,
  OnlineListData,
  OperationLogItem,
  OverviewStats,
  PageResult,
  SegmentsData,
  TrendsData,
  UserDetail,
  UserItem,
  UserRole,
} from '@/types/api';

export const authApi = {
  login: (payload: { username: string; password: string }): Promise<LoginResult> =>
    post<LoginResult>('/auth/login', payload),
};

export const userApi = {
  list: (params: Record<string, unknown>): Promise<PageResult<UserItem>> =>
    get<PageResult<UserItem>>('/admin/users', params),
  detail: (id: number): Promise<UserDetail> => get<UserDetail>(`/admin/users/${id}`),
  online: (): Promise<OnlineListData> => get<OnlineListData>('/admin/users/online'),
  updateStatus: (id: number, status: number): Promise<{ id: number; status: number }> =>
    put<{ id: number; status: number }>(`/admin/users/${id}/status`, { status }),
  updateRole: (id: number, role: UserRole): Promise<{ id: number; role: UserRole }> =>
    put<{ id: number; role: UserRole }>(`/admin/users/${id}/role`, { role }),
  resetPassword: (id: number, password: string): Promise<{ id: number }> =>
    put<{ id: number }>(`/admin/users/${id}/password`, { password }),
};

export const logApi = {
  list: (params: Record<string, unknown>): Promise<PageResult<OperationLogItem>> =>
    get<PageResult<OperationLogItem>>('/admin/operation-logs', params),
};

export const statsApi = {
  overview: (): Promise<OverviewStats> => get<OverviewStats>('/admin/stats/overview'),
  trends: (days = 30): Promise<TrendsData> => get<TrendsData>('/admin/stats/trends', { days }),
  segments: (): Promise<SegmentsData> => get<SegmentsData>('/admin/stats/segments'),
};

export const feedbackApi = {
  list: (params: Record<string, unknown>): Promise<PageResult<FeedbackItem>> =>
    get<PageResult<FeedbackItem>>('/admin/feedback', params),
  detail: (id: number): Promise<FeedbackItem> => get<FeedbackItem>(`/admin/feedback/${id}`),
  reply: (id: number, reply: string): Promise<{ id: number }> =>
    put<{ id: number }>(`/admin/feedback/${id}/reply`, { reply }),
  updateStatus: (id: number, status: FeedbackStatus): Promise<{ id: number; status: FeedbackStatus }> =>
    put<{ id: number; status: FeedbackStatus }>(`/admin/feedback/${id}/status`, { status }),
};

export const changelogApi = {
  list: (params: Record<string, unknown>): Promise<PageResult<ChangelogItem>> =>
    get<PageResult<ChangelogItem>>('/admin/changelogs', params),
  create: (payload: ChangelogPayload): Promise<ChangelogItem> =>
    post<ChangelogItem>('/admin/changelogs', payload),
  update: (id: number, payload: ChangelogPayload): Promise<ChangelogItem> =>
    put<ChangelogItem>(`/admin/changelogs/${id}`, payload),
  publish: (id: number, published: number): Promise<{ id: number; published: number }> =>
    put<{ id: number; published: number }>(`/admin/changelogs/${id}/publish`, { published }),
  remove: (id: number): Promise<{ id: number }> => del<{ id: number }>(`/admin/changelogs/${id}`),
};

export const configApi = {
  list: (): Promise<ConfigListData> => get<ConfigListData>('/admin/configs'),
  update: (key: string, value: string): Promise<{ key: string }> =>
    put<{ key: string }>(`/admin/configs/${encodeURIComponent(key)}`, { value }),
};
