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
  role?: 'USER' | 'ADMIN' | string;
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

export type Gender = 'UNKNOWN' | 'MALE' | 'FEMALE';

export type GoalType = 'LOSE' | 'MAINTAIN' | 'GAIN';

export interface ProfileData {
  gender: Gender;
  birthDate: string | null;
  heightCm: number | null;
  weightKg: number | null;
  activityLevel: number;
  goalType: GoalType;
  profileComplete: boolean;
}

export interface ProfileUpsertRequest {
  gender: Gender;
  birthDate: string | null;
  heightCm: number;
  weightKg: number;
  activityLevel: number;
  goalType: GoalType;
}

export interface NutritionTargets {
  calories: number;
  protein: number;
  carbs: number;
  fat: number;
}

export type TargetMode = 'AUTO' | 'MANUAL';

export interface GoalData {
  targetMode: TargetMode;
  targets: NutritionTargets | null;
  recommended: NutritionTargets | null;
  bmr: number | null;
  tdee: number | null;
  profileComplete: boolean;
  calorieFloorApplied: boolean;
}

export interface GoalUpsertRequest {
  targetMode: TargetMode;
  dailyCalorieTarget: number | null;
  proteinTarget: number | null;
  carbsTarget: number | null;
  fatTarget: number | null;
}

export type ExerciseKind = 'CARDIO' | 'STRENGTH' | 'MOBILITY';

export type ExerciseIntensity = 'LOW' | 'MODERATE' | 'HIGH';

export interface ExerciseRecommendation {
  name: string;
  kind: ExerciseKind;
  intensity: ExerciseIntensity;
  durationMinutes: number;
  estimatedBurnKcal: number;
  frequency: string;
  description: string;
}

export interface ConsultModeAdvice {
  mode: GoalType;
  title: string;
  available: boolean;
  targetCalories: number | null;
  intakeGapKcal: number | null;
  overTargetKcal: number | null;
  exerciseBurnTargetKcal: number | null;
  summary: string;
  weeklyPlan: string | null;
  exercises: ExerciseRecommendation[];
}

export interface ConsultAdvice {
  date: string;
  defaultMode: GoalType;
  profileComplete: boolean;
  hasRecords: boolean;
  message: string;
  recordCount: number;
  intakeCalories: number;
  bmr: number | null;
  tdee: number | null;
  weightKg: number | null;
  intakeMinusBmr: number | null;
  modes: ConsultModeAdvice[];
  disclaimer: string;
}

export interface ConsultData {
  answer: string;
  date: string;
  remainingQuota: number;
  model: string | null;
}

export interface ConsultQuotaData {
  date: string;
  limit: number;
  used: number;
  remaining: number;
  unlimited: boolean;
}

export interface ConsultItem {
  id: number;
  question: string;
  answer: string | null;
  status: 'SUCCESS' | 'FAILED';
  createdAt: string;
}

export interface ConsultHistoryData {
  items: ConsultItem[];
  total: number;
  page: number;
  size: number;
}

export type FeedbackStatus = 'PENDING' | 'PROCESSING' | 'RESOLVED' | 'CLOSED';

export type FeedbackCategory = 'BUG' | 'FEATURE' | 'CONTENT' | 'ACCOUNT' | 'OTHER';

export interface FeedbackSubmitRequest {
  category: FeedbackCategory;
  content: string;
  contact?: string;
  images?: string[];
}

export interface FeedbackItem {
  id: number;
  category: FeedbackCategory;
  content: string;
  contact: string | null;
  images: string[] | null;
  status: FeedbackStatus;
  reply: string | null;
  createdAt: string;
  repliedAt: string | null;
}

export interface FeedbackListData {
  items: FeedbackItem[];
  total: number;
  page: number;
  size: number;
}
