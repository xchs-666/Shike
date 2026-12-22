export interface ApiResponse<T> {
  code: string;
  message: string;
  data: T;
  traceId?: string | null;
}

export interface User {
  id: number;
  username: string | null;
  nickname: string;
  avatarUrl: string | null;
  createdAt: string;
}

export interface AuthData {
  token: string;
  expiresAt: string;
  user: User;
}

export type MealType = 'BREAKFAST' | 'LUNCH' | 'DINNER' | 'SNACK';

export interface RecordItem {
  id: number;
  foodId: number | null;
  recognitionId: string | null;
  foodName: string;
  grams: number;
  mealType: MealType;
  recordedAt: string;
  recordedDate: string;
  caloriePer100g: number;
  proteinPer100g: number | null;
  carbsPer100g: number | null;
  fatPer100g: number | null;
  calories: number;
  proteinG: number | null;
  carbsG: number | null;
  fatG: number | null;
  createdAt: string;
}

export interface RecordListData {
  items: RecordItem[];
  total: number;
  page: number;
  size: number;
}

export interface RecognitionCandidate {
  index: number;
  name: string;
  probability: number;
  caloriePer100g: number | null;
  proteinPer100g: number | null;
  carbsPer100g: number | null;
  fatPer100g: number | null;
  foodId: number | null;
  matched: boolean;
}

export interface RecognitionData {
  recognitionId: string;
  cached: boolean;
  fallback: boolean;
  fallbackReason: string | null;
  candidates: RecognitionCandidate[];
  demo: boolean;
}

export interface RecordCreateRequest {
  clientRequestId: string;
  foodId?: number | null;
  recognitionId?: string | null;
  candidateIndex?: number | null;
  grams: number;
  mealType: MealType;
  recordedAt: string;
}
