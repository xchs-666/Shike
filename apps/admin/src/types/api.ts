export interface ApiResponse<T = any> {
  code: string;
  message: string;
  data: T;
  traceId?: string | null;
}

export interface PageResult<T> {
  items: T[];
  total: number;
  page: number;
  size: number;
}

export type UserRole = 'USER' | 'ADMIN';

export interface AdminUser {
  id: number;
  username: string | null;
  nickname: string;
  avatarUrl: string | null;
  role?: UserRole;
  createdAt?: string;
}

export interface LoginResult {
  token: string;
  expiresAt?: string;
  user: AdminUser;
}

export interface UserItem {
  id: number;
  username: string;
  nickname: string;
  avatarUrl: string | null;
  role: UserRole;
  status: number;
  gender: number;
  goalType: number;
  birthDate: string | null;
  recordCount: number;
  feedbackCount: number;
  online: boolean;
  lastSeen: string | null;
  lastLoginAt: string | null;
  createdAt: string;
}

export interface UserDetail extends UserItem {
  heightCm?: number | null;
  weightKg?: number | null;
  activityLevel?: number | null;
  consultCount?: number;
}

export interface OnlineUser {
  userId: number;
  username: string;
  nickname: string;
  avatarUrl: string | null;
  role: UserRole;
  lastSeen: string;
}

export interface OnlineListData {
  items: OnlineUser[];
  total: number;
}

export interface OverviewStats {
  totalUsers: number;
  newToday: number;
  activeToday: number;
  onlineNow: number;
  totalRecords: number;
  totalConsult: number;
  recognitionToday: number;
  consultToday: number;
  pendingFeedback: number;
}

export interface TrendPoint {
  date: string;
  count: number;
}

export interface TrendsData {
  registration: TrendPoint[];
  activeUsers: TrendPoint[];
  records: TrendPoint[];
  recognition: TrendPoint[];
  consult: TrendPoint[];
}

export interface SegmentItem {
  name: string;
  value: number;
}

export interface SegmentsData {
  gender: SegmentItem[];
  age: SegmentItem[];
  goal: SegmentItem[];
  feedbackStatus: SegmentItem[];
}

export interface OperationLogItem {
  id: number;
  operatorId: number;
  operatorName: string;
  module: string;
  action: string;
  method: string;
  path: string;
  ip: string;
  params: string | null;
  status: 'SUCCESS' | 'FAILED';
  errorMessage: string | null;
  costMs: number;
  createdAt: string;
}

export type FeedbackStatus = 'PENDING' | 'PROCESSING' | 'RESOLVED' | 'CLOSED';

export type FeedbackCategory = 'BUG' | 'FEATURE' | 'CONTENT' | 'ACCOUNT' | 'OTHER';

export interface FeedbackItem {
  id: number;
  userId: number;
  username: string;
  nickname: string;
  category: FeedbackCategory;
  content: string;
  contact: string | null;
  images: string[] | null;
  status: FeedbackStatus;
  reply: string | null;
  repliedByName: string | null;
  createdAt: string;
  repliedAt: string | null;
  updatedAt?: string | null;
}

export interface ChangelogItem {
  id: number;
  version: string;
  title: string;
  content: string;
  tags: string | null;
  published: number;
  createdAt: string;
}

export interface ChangelogPayload {
  version: string;
  title: string;
  content: string;
  tags?: string;
  published: number;
}

export interface ConfigItem {
  key: string;
  category: string;
  description: string;
  isSecret: boolean;
  value: string | null;
  masked: string | null;
  restartRequired: boolean;
  updatedAt: string | null;
}

export interface ConfigListData {
  items: ConfigItem[];
  categories: string[];
}
