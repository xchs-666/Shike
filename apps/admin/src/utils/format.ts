function pad(value: number): string {
  return String(value).padStart(2, '0');
}

export function formatDateTime(value?: string | null): string {
  if (!value) return '-';
  const date = new Date(value);
  if (Number.isNaN(date.getTime())) return value;
  return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())} ${pad(date.getHours())}:${pad(date.getMinutes())}:${pad(date.getSeconds())}`;
}

export function genderText(gender?: number | null): string {
  if (gender === 1) return '男';
  if (gender === 2) return '女';
  return '未知';
}

export function goalTypeText(goalType?: number | null): string {
  if (goalType === 1) return '减重';
  if (goalType === 2) return '维持';
  if (goalType === 3) return '增重';
  return '-';
}

const ACTIVITY_LEVEL_TEXT: Record<number, string> = {
  1: '久坐少动',
  2: '轻度活动',
  3: '中度活动',
  4: '高强度活动',
  5: '极高强度活动',
};

export function activityLevelText(level?: number | null): string {
  if (level == null) return '-';
  return ACTIVITY_LEVEL_TEXT[level] || String(level);
}

const FEEDBACK_STATUS_TEXT: Record<string, string> = {
  PENDING: '待处理',
  PROCESSING: '处理中',
  RESOLVED: '已解决',
  CLOSED: '已关闭',
};

export function feedbackStatusText(status?: string | null): string {
  if (!status) return '-';
  return FEEDBACK_STATUS_TEXT[status] || status;
}

const FEEDBACK_CATEGORY_TEXT: Record<string, string> = {
  BUG: '缺陷反馈',
  FEATURE: '功能建议',
  CONTENT: '内容问题',
  ACCOUNT: '账号问题',
  OTHER: '其他',
};

export function feedbackCategoryText(category?: string | null): string {
  if (!category) return '-';
  return FEEDBACK_CATEGORY_TEXT[category] || category;
}

export function prettyJson(value?: string | null): string {
  if (!value) return '-';
  try {
    const parsed: unknown = JSON.parse(value);
    return JSON.stringify(parsed, null, 2);
  } catch {
    return value;
  }
}
