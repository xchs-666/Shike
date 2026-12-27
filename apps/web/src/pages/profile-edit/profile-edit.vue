<template>
  <view class="page">
    <view class="page-head">
      <text class="page-sub">头像、昵称与健康资料</text>
    </view>

    <view class="card account-card">
      <view class="account-top">
        <view class="account-avatar-wrap" @click="chooseAvatar">
          <view class="avatar account-avatar">
            <image
              v-if="auth.user?.avatarUrl"
              class="avatar-image"
              :src="auth.user.avatarUrl"
              mode="aspectFill"
            />
            <text v-else>{{ avatarText }}</text>
          </view>
          <view class="avatar-camera">+</view>
        </view>
        <view class="account-info">
          <text class="account-title">自定义头像</text>
          <text class="account-sub">
            {{ avatarUploading ? '头像上传中…' : '点击头像更换，支持 JPEG / PNG / WebP，最大 5 MB' }}
          </text>
          <text v-if="accountError" class="account-error">{{ accountError }}</text>
        </view>
      </view>
      <view class="nickname-row">
        <text class="nickname-label">昵称</text>
        <input
          class="nickname-input"
          v-model="nicknameInput"
          maxlength="32"
          placeholder="输入你的昵称"
        />
        <button
          class="nickname-save"
          :loading="nicknameSaving"
          :disabled="nicknameSaving || avatarUploading"
          @click="saveNickname"
        >
          保存
        </button>
      </view>
    </view>

    <view class="card form-card">
      <view class="form-head">
        <view>
          <text class="form-title">个人资料</text>
          <text class="form-sub">用于计算 BMR / TDEE 与推荐营养目标</text>
        </view>
        <text class="status-badge" :class="{ complete: profile.profileComplete }">
          {{ profileLoading ? '加载中' : profile.profileComplete ? '已完善' : '待完善' }}
        </text>
      </view>

      <view v-if="profileError" class="profile-error">
        <text class="error-text">{{ profileError }}</text>
        <text class="link-text" @click="loadProfile(true)">重试</text>
      </view>

      <view class="field-row">
        <text class="field-label">性别</text>
        <view class="field-control">
          <picker
            class="field-picker"
            mode="selector"
            :range="genderLabels"
            :value="genderIndex"
            @change="onGenderChange"
          >
            <view class="picker-box">
              <text class="picker-text" :class="{ placeholder: form.gender === 'UNKNOWN' }">
                {{ genderLabels[genderIndex] }}
              </text>
              <text class="picker-arrow">▾</text>
            </view>
          </picker>
        </view>
      </view>

      <view class="field-row">
        <text class="field-label">出生日期</text>
        <view class="field-control date-field">
          <picker
            class="field-picker"
            mode="date"
            start="1900-01-01"
            :end="todayDateString()"
            :value="form.birthDate || todayDateString()"
            @change="onBirthDateChange"
          >
            <view class="picker-box">
              <text class="picker-text" :class="{ placeholder: !form.birthDate }">
                {{ form.birthDate || '请选择' }}
              </text>
              <text class="picker-arrow">▾</text>
            </view>
          </picker>
          <text v-if="form.birthDate" class="clear-link" @click="clearBirthDate">清除</text>
        </view>
      </view>

      <view class="field-row">
        <text class="field-label">身高（cm）</text>
        <view class="field-control">
          <input
            class="input-box"
            type="digit"
            :maxlength="5"
            v-model="form.heightCm"
            placeholder="例如 175"
          />
        </view>
      </view>

      <view class="field-row">
        <text class="field-label">体重（kg）</text>
        <view class="field-control">
          <input
            class="input-box"
            type="digit"
            :maxlength="5"
            v-model="form.weightKg"
            placeholder="例如 65"
          />
        </view>
      </view>

      <view class="field-row">
        <text class="field-label">活动水平</text>
        <view class="field-control">
          <picker
            class="field-picker"
            mode="selector"
            :range="activityLabels"
            :value="activityIndex"
            @change="onActivityChange"
          >
            <view class="picker-box">
              <text class="picker-text">{{ activityLabels[activityIndex] }}</text>
              <text class="picker-arrow">▾</text>
            </view>
          </picker>
        </view>
      </view>

      <view class="field-row">
        <text class="field-label">目标</text>
        <view class="field-control">
          <picker
            class="field-picker"
            mode="selector"
            :range="goalLabels"
            :value="goalIndex"
            @change="onGoalChange"
          >
            <view class="picker-box">
              <text class="picker-text">{{ goalLabels[goalIndex] }}</text>
              <text class="picker-arrow">▾</text>
            </view>
          </picker>
        </view>
      </view>

      <text class="form-hint" v-if="!profile.profileComplete">
        补全性别和出生日期后，即可计算 BMR / TDEE 与推荐摄入。
      </text>

      <button class="save-button" :loading="saving" :disabled="saving" @click="handleSaveProfile">
        保存个人资料
      </button>
    </view>

    <view class="card energy-card">
      <view class="form-head">
        <view>
          <text class="form-title">能量估算</text>
          <text class="form-sub">Mifflin-St Jeor 公式 · 修改资料后点击刷新</text>
        </view>
        <view class="energy-actions">
          <text class="status-badge" :class="{ complete: energyReady }">
            {{ energyLoading ? '计算中' : energyError ? '加载失败' : energyReady ? '已计算' : '待补全' }}
          </text>
          <view
            class="refresh-button"
            :class="{ disabled: energyLoading || saving }"
            @click="handleRefreshEnergy"
          >
            <text class="refresh-icon">↻</text>
            <text class="refresh-text">{{ energyLoading ? '刷新中' : '刷新' }}</text>
          </view>
        </view>
      </view>

      <view v-if="energyError" class="profile-error">
        <text class="error-text">{{ energyError }}</text>
        <text class="link-text" @click="handleRefreshEnergy">重试</text>
      </view>

      <view v-else-if="energyLoading" class="energy-loading">正在计算...</view>

      <view v-else-if="energy && energy.profileComplete" class="energy-body">
        <view class="energy-grid">
          <view class="energy-item">
            <text class="energy-label">基础代谢 BMR</text>
            <text class="energy-value">{{ formatNumber(energy.bmr, 0) }}</text>
            <text class="energy-unit">kcal / 天</text>
          </view>
          <view class="energy-item">
            <text class="energy-label">每日总消耗 TDEE</text>
            <text class="energy-value">{{ formatNumber(energy.tdee, 0) }}</text>
            <text class="energy-unit">kcal / 天</text>
          </view>
        </view>

        <view class="recommended-box" v-if="energy.recommended">
          <view class="recommended-row">
            <text class="recommended-label">推荐每日摄入</text>
            <text class="recommended-value">
              {{ formatNumber(energy.recommended.calories, 0) }} kcal
            </text>
          </view>
          <view class="energy-macro-row">
            <text class="energy-macro">蛋白质 {{ formatNumber(energy.recommended.protein, 1) }} g</text>
            <text class="energy-macro">碳水 {{ formatNumber(energy.recommended.carbs, 1) }} g</text>
            <text class="energy-macro">脂肪 {{ formatNumber(energy.recommended.fat, 1) }} g</text>
          </view>
          <text class="floor-hint" v-if="energy.calorieFloorApplied">
            推荐摄入已按保护下限调整（女性 1200 kcal / 男性 1500 kcal）。
          </text>
        </view>

        <text class="energy-note">
          BMR 使用 Mifflin-St Jeor 公式估算，TDEE = BMR × 活动系数。结果仅作健康参考，不构成医疗建议。
        </text>
      </view>

      <view v-else class="energy-empty">
        <text class="energy-empty-title">资料不完整，暂无法计算</text>
        <text class="energy-empty-sub">请先补全性别、出生日期、身高和体重并保存。</text>
      </view>
    </view>

    <view class="card info-card">
      <view class="info-row">
        <text class="info-label">账号 ID</text>
        <text class="info-value">{{ auth.user?.id ?? '—' }}</text>
      </view>
      <view class="info-row">
        <text class="info-label">加入时间</text>
        <text class="info-value">{{ createdAt ? formatDate(createdAt) : '—' }}</text>
      </view>
      <view class="info-row">
        <text class="info-label">资料状态</text>
        <text class="info-value" :class="{ muted: !profile.profileComplete }">
          {{ profileLoading ? '加载中' : profile.profileComplete ? '已完善' : '待完善' }}
        </text>
      </view>
    </view>

    <view class="card action-card">
      <text class="action-title">后续功能</text>
      <text class="action-text">每日分析和微信登录将在后续迭代接入。</text>
    </view>

    <view class="card feedback-card" @click="goFeedback">
      <view class="feedback-copy">
        <text class="feedback-title">意见反馈</text>
        <text class="feedback-sub">遇到问题或有建议？告诉我们，我们会及时处理。</text>
      </view>
      <text class="feedback-arrow">→</text>
    </view>

    <button class="logout-button" @click="handleLogout">退出登录</button>
  </view>
</template>

<script setup lang="ts">
import { computed, reactive, ref } from 'vue';
import { onShow } from '@dcloudio/uni-app';
import { goalsApi } from '@/api/goals';
import { profileApi } from '@/api/profile';
import { userApi } from '@/api/user';
import { useAuthStore } from '@/stores/auth';
import type { Gender, GoalData, GoalType, ProfileData, ProfileUpsertRequest } from '@/types/api';
import { formatDate, formatNumber, todayDateString } from '@/utils/format';

const auth = useAuthStore();
const nicknameInput = ref('');
const avatarUploading = ref(false);
const nicknameSaving = ref(false);
const accountError = ref('');
const MAX_AVATAR_BYTES = 5 * 1024 * 1024;

const genderOptions: { label: string; value: Gender }[] = [
  { label: '未填写', value: 'UNKNOWN' },
  { label: '男', value: 'MALE' },
  { label: '女', value: 'FEMALE' },
];
const activityOptions: { label: string; value: number }[] = [
  { label: '久坐（几乎不运动）', value: 1 },
  { label: '轻度活动（每周运动 1-3 天）', value: 2 },
  { label: '中度活动（每周运动 3-5 天）', value: 3 },
  { label: '较高活动（每周运动 6-7 天）', value: 4 },
  { label: '很高活动（体力劳动或高强度训练）', value: 5 },
];
const goalOptions: { label: string; value: GoalType }[] = [
  { label: '减重', value: 'LOSE' },
  { label: '维持', value: 'MAINTAIN' },
  { label: '增重', value: 'GAIN' },
];
const genderLabels = genderOptions.map((option) => option.label);
const activityLabels = activityOptions.map((option) => option.label);
const goalLabels = goalOptions.map((option) => option.label);

const profile = ref<ProfileData>({
  gender: 'UNKNOWN',
  birthDate: null,
  heightCm: null,
  weightKg: null,
  activityLevel: 1,
  goalType: 'MAINTAIN',
  profileComplete: false,
});
const form = reactive({
  gender: 'UNKNOWN' as Gender,
  birthDate: '',
  heightCm: '',
  weightKg: '',
  activityLevel: 1,
  goalType: 'MAINTAIN' as GoalType,
});

const profileLoading = ref(false);
const profileLoaded = ref(false);
const profileError = ref('');
const saving = ref(false);
const energy = ref<GoalData | null>(null);
const energyLoading = ref(false);
const energyLoaded = ref(false);
const energyError = ref('');

const displayName = computed(() => auth.user?.nickname || auth.user?.username || '同学');
const avatarText = computed(() => displayName.value.slice(0, 1));
const createdAt = computed(() => auth.user?.createdAt || '');
const energyReady = computed(() => Boolean(energy.value?.profileComplete));
const genderIndex = computed(() =>
  Math.max(0, genderOptions.findIndex((option) => option.value === form.gender)),
);
const activityIndex = computed(() =>
  Math.max(0, activityOptions.findIndex((option) => option.value === form.activityLevel)),
);
const goalIndex = computed(() =>
  Math.max(0, goalOptions.findIndex((option) => option.value === form.goalType)),
);

function applyProfileToForm(data: ProfileData) {
  form.gender = data.gender;
  form.birthDate = data.birthDate || '';
  form.heightCm = data.heightCm === null || data.heightCm === undefined ? '' : String(data.heightCm);
  form.weightKg = data.weightKg === null || data.weightKg === undefined ? '' : String(data.weightKg);
  form.activityLevel = data.activityLevel ?? 1;
  form.goalType = data.goalType;
}

async function loadProfile(force = false) {
  if (profileLoading.value || (profileLoaded.value && !force)) {
    return;
  }
  profileLoading.value = true;
  profileError.value = '';
  try {
    const data = await profileApi.get();
    profile.value = data;
    applyProfileToForm(data);
    profileLoaded.value = true;
  } catch (error) {
    profileError.value = error instanceof Error ? error.message : '资料加载失败';
  } finally {
    profileLoading.value = false;
  }
}

async function loadEnergy() {
  if (energyLoading.value) {
    return;
  }
  energyLoading.value = true;
  energyError.value = '';
  try {
    energy.value = await goalsApi.get();
    energyLoaded.value = true;
  } catch (error) {
    energyError.value = error instanceof Error ? error.message : '能量估算加载失败';
  } finally {
    energyLoading.value = false;
  }
}

onShow(async () => {
  if (!auth.token) {
    uni.reLaunch({ url: '/pages/login/login' });
    return;
  }
  try {
    await auth.fetchMe();
  } catch (error) {
    console.warn('fetchMe failed', error);
    if (!auth.user) {
      return;
    }
  }
  nicknameInput.value = auth.user?.nickname || '';
  await loadProfile(true);
  await loadEnergy();
});

function chooseAvatar() {
  if (avatarUploading.value) {
    return;
  }
  accountError.value = '';
  uni.chooseImage({
    count: 1,
    sizeType: ['compressed'],
    sourceType: ['album', 'camera'],
    success: async (result) => {
      const filePath = result.tempFilePaths[0];
      if (!filePath) {
        return;
      }
      const tempFiles = result.tempFiles as unknown as
        | { size?: number }
        | Array<{ size?: number }>
        | undefined;
      const tempFile = Array.isArray(tempFiles) ? tempFiles[0] : tempFiles;
      if (tempFile?.size && tempFile.size > MAX_AVATAR_BYTES) {
        accountError.value = '头像图片不能超过 5 MB';
        uni.showToast({ title: accountError.value, icon: 'none' });
        return;
      }
      avatarUploading.value = true;
      try {
        const user = await userApi.uploadAvatar(filePath);
        auth.setUser(user);
        uni.showToast({ title: '头像已更新', icon: 'success' });
      } catch (error) {
        accountError.value = error instanceof Error ? error.message : '头像上传失败，请稍后再试';
        uni.showToast({ title: accountError.value, icon: 'none' });
      } finally {
        avatarUploading.value = false;
      }
    },
    fail: (error) => {
      if (error?.errMsg && !error.errMsg.includes('cancel')) {
        accountError.value = '选择图片失败，请重试';
      }
    },
  });
}

async function saveNickname() {
  if (nicknameSaving.value) {
    return;
  }
  accountError.value = '';
  const nickname = nicknameInput.value.trim();
  if (!nickname) {
    accountError.value = '昵称不能为空';
    uni.showToast({ title: accountError.value, icon: 'none' });
    return;
  }
  if (nickname.length > 32) {
    accountError.value = '昵称最多 32 个字符';
    uni.showToast({ title: accountError.value, icon: 'none' });
    return;
  }
  nicknameSaving.value = true;
  try {
    const user = await userApi.updateNickname(nickname);
    auth.setUser(user);
    nicknameInput.value = user.nickname;
    uni.showToast({ title: '昵称已更新', icon: 'success' });
  } catch (error) {
    accountError.value = error instanceof Error ? error.message : '昵称保存失败，请稍后再试';
    uni.showToast({ title: accountError.value, icon: 'none' });
  } finally {
    nicknameSaving.value = false;
  }
}

function onGenderChange(event: { detail: { value: string | number } }) {
  const index = Number(event.detail.value);
  form.gender = genderOptions[index]?.value ?? 'UNKNOWN';
}

function onBirthDateChange(event: { detail: { value: string } }) {
  form.birthDate = event.detail.value;
}

function clearBirthDate() {
  form.birthDate = '';
}

function onActivityChange(event: { detail: { value: string | number } }) {
  const index = Number(event.detail.value);
  form.activityLevel = activityOptions[index]?.value ?? 1;
}

function onGoalChange(event: { detail: { value: string | number } }) {
  const index = Number(event.detail.value);
  form.goalType = goalOptions[index]?.value ?? 'MAINTAIN';
}

function validateProfileForm(): string {
  const heightText = form.heightCm.trim();
  if (!heightText) {
    return '请填写身高';
  }
  const height = Number(heightText);
  if (!Number.isFinite(height) || height < 50 || height > 250) {
    return '身高请输入 50-250 之间的数值';
  }

  const weightText = form.weightKg.trim();
  if (!weightText) {
    return '请填写体重';
  }
  const weight = Number(weightText);
  if (!Number.isFinite(weight) || weight < 20 || weight > 300) {
    return '体重请输入 20-300 之间的数值';
  }
  return '';
}

function hasUnsavedProfileChanges(): boolean {
  const height = form.heightCm.trim() === '' ? null : Number(form.heightCm);
  const weight = form.weightKg.trim() === '' ? null : Number(form.weightKg);
  return (
    form.gender !== profile.value.gender ||
    (form.birthDate || null) !== profile.value.birthDate ||
    height !== profile.value.heightCm ||
    weight !== profile.value.weightKg ||
    form.activityLevel !== profile.value.activityLevel ||
    form.goalType !== profile.value.goalType
  );
}

async function persistProfile(showSuccessToast: boolean): Promise<boolean> {
  if (saving.value) {
    return false;
  }
  const validationMessage = validateProfileForm();
  if (validationMessage) {
    uni.showToast({ title: validationMessage, icon: 'none' });
    return false;
  }

  const payload: ProfileUpsertRequest = {
    gender: form.gender,
    birthDate: form.birthDate || null,
    heightCm: Number(form.heightCm),
    weightKg: Number(form.weightKg),
    activityLevel: form.activityLevel,
    goalType: form.goalType,
  };

  saving.value = true;
  try {
    const data = await profileApi.save(payload);
    profile.value = data;
    applyProfileToForm(data);
    profileLoaded.value = true;
    profileError.value = '';
    if (showSuccessToast) {
      uni.showToast({ title: '个人资料已保存', icon: 'success' });
    }
    return true;
  } catch (error) {
    uni.showToast({
      title: error instanceof Error ? error.message : '保存失败，请稍后再试',
      icon: 'none',
    });
    return false;
  } finally {
    saving.value = false;
  }
}

async function handleSaveProfile() {
  await persistProfile(true);
}

async function handleRefreshEnergy() {
  if (energyLoading.value || saving.value) {
    return;
  }
  if (hasUnsavedProfileChanges()) {
    const saved = await persistProfile(false);
    if (!saved) {
      return;
    }
  }
  await loadEnergy();
  if (!energyError.value) {
    uni.showToast({ title: '已刷新', icon: 'none' });
  }
}

function goFeedback() {
  uni.navigateTo({ url: '/pages/feedback/feedback' });
}

function handleLogout() {
  uni.showModal({
    title: '退出登录',
    content: '确定要退出当前账号吗？',
    success: async (result) => {
      if (!result.confirm) {
        return;
      }
      try {
        await auth.logout();
      } finally {
        uni.reLaunch({ url: '/pages/login/login' });
      }
    },
  });
}
</script>

<style>
.page {
  max-width: 480px;
  margin: 0 auto;
  padding: 16px 16px 32px;
}

.page-head {
  padding: 4px 2px 18px;
}

.page-sub {
  display: block;
  font-size: 13px;
  color: #6b7280;
}

.card {
  background: #ffffff;
  border-radius: 20px;
  box-shadow: 0 8px 24px rgba(31, 111, 74, 0.06);
}

.account-card {
  padding: 18px;
}

.account-top {
  display: flex;
  align-items: center;
  gap: 14px;
}

.account-avatar-wrap {
  position: relative;
  width: 76px;
  height: 76px;
  flex-shrink: 0;
}

.account-avatar {
  width: 76px;
  height: 76px;
  font-size: 28px;
}

.avatar-image {
  width: 100%;
  height: 100%;
  display: block;
  border-radius: 50%;
}

.avatar-camera {
  position: absolute;
  right: -2px;
  bottom: -2px;
  width: 24px;
  height: 24px;
  border: 2px solid #ffffff;
  border-radius: 50%;
  background: #2f9e6e;
  color: #ffffff;
  font-size: 16px;
  font-weight: 700;
  line-height: 20px;
  text-align: center;
}

.account-info {
  flex: 1;
  min-width: 0;
}

.account-title {
  display: block;
  font-size: 15px;
  font-weight: 700;
  color: #1f2933;
}

.account-sub {
  display: block;
  margin-top: 5px;
  font-size: 11px;
  line-height: 1.6;
  color: #6b7280;
}

.account-error {
  display: block;
  margin-top: 4px;
  font-size: 11px;
  line-height: 1.5;
  color: #d9534f;
}

.nickname-row {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-top: 16px;
}

.nickname-label {
  flex-shrink: 0;
  font-size: 13px;
  font-weight: 600;
  color: #1f2933;
}

.nickname-input {
  flex: 1;
  min-width: 0;
  height: 40px;
  padding: 0 12px;
  border: 1px solid #d6eee0;
  border-radius: 12px;
  background: #f6fbf8;
  font-size: 14px;
  color: #1f2933;
}

.nickname-save {
  flex-shrink: 0;
  height: 40px;
  margin: 0;
  padding: 0 16px;
  border-radius: 999px;
  background: #2f9e6e;
  color: #ffffff;
  font-size: 13px;
  line-height: 40px;
}

.profile-card {
  display: flex;
  align-items: center;
  gap: 16px;
  padding: 22px 18px;
}

.avatar {
  width: 62px;
  height: 62px;
  border-radius: 50%;
  background: linear-gradient(135deg, #e8f5ee, #cdebd9);
  color: #1f6f4a;
  font-size: 24px;
  font-weight: 800;
  display: flex;
  align-items: center;
  justify-content: center;
  overflow: hidden;
  flex-shrink: 0;
}

.profile-main {
  display: flex;
  flex-direction: column;
  gap: 5px;
}

.profile-name {
  font-size: 20px;
  font-weight: 700;
  color: #1f2933;
}

.profile-username {
  font-size: 13px;
  color: #6b7280;
}

.form-card {
  margin-top: 14px;
  padding: 18px;
}

.form-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 12px;
}

.form-title {
  display: block;
  font-size: 16px;
  font-weight: 700;
  color: #1f2933;
}

.form-sub {
  display: block;
  margin-top: 4px;
  font-size: 12px;
  line-height: 1.5;
  color: #6b7280;
}

.status-badge {
  flex-shrink: 0;
  padding: 5px 10px;
  border-radius: 999px;
  background: #f3f4f6;
  color: #6b7280;
  font-size: 11px;
  font-weight: 600;
}

.status-badge.complete {
  background: #e8f5ee;
  color: #1f6f4a;
}

.profile-error {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
  margin-top: 12px;
  padding: 10px 12px;
  border-radius: 12px;
  background: #fdf3f2;
}

.error-text {
  font-size: 13px;
  color: #b03a35;
}

.link-text {
  font-size: 12px;
  font-weight: 600;
  color: #2f9e6e;
}

.field-row {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 12px 0;
  border-bottom: 1px solid #eef5f1;
}

.field-row:last-of-type {
  border-bottom: none;
}

.field-label {
  width: 86px;
  flex-shrink: 0;
  font-size: 14px;
  color: #4b5563;
}

.field-control {
  flex: 1;
  min-width: 0;
  display: flex;
  justify-content: flex-end;
}

.date-field {
  align-items: center;
  gap: 8px;
}

.field-picker {
  display: block;
  width: 100%;
  min-width: 0;
}

.date-field .field-picker {
  flex: 1;
}

.picker-box {
  width: 100%;
  height: 42px;
  padding: 0 12px;
  box-sizing: border-box;
  border-radius: 12px;
  background: #f7fbf9;
  border: 1px solid #e5efe9;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
}

.picker-text {
  flex: 1;
  min-width: 0;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  font-size: 14px;
  color: #1f2933;
}

.picker-text.placeholder {
  color: #9ca3af;
}

.picker-arrow {
  flex-shrink: 0;
  font-size: 12px;
  color: #6b7280;
}

.input-box {
  width: 100%;
  height: 42px;
  padding: 0 12px;
  box-sizing: border-box;
  border-radius: 12px;
  background: #f7fbf9;
  border: 1px solid #e5efe9;
  font-size: 14px;
  color: #1f2933;
}

.clear-link {
  flex-shrink: 0;
  font-size: 12px;
  font-weight: 600;
  color: #2f9e6e;
}

.form-hint {
  display: block;
  margin: 10px 0 0;
  font-size: 12px;
  line-height: 1.6;
  color: #6b7280;
}

.save-button {
  width: 100%;
  height: 46px;
  margin: 16px 0 0;
  padding: 0;
  border-radius: 999px;
  background: #2f9e6e;
  color: #ffffff;
  font-size: 15px;
  font-weight: 600;
  line-height: 46px;
}

.save-button[disabled] {
  opacity: 0.7;
}

.energy-card {
  margin-top: 14px;
  padding: 18px;
}

.energy-actions {
  flex-shrink: 0;
  display: flex;
  align-items: center;
  gap: 8px;
}

.refresh-button {
  display: flex;
  align-items: center;
  gap: 4px;
  padding: 6px 10px;
  border-radius: 999px;
  background: #f0f9f4;
  border: 1px solid #cfe8da;
  color: #1f6f4a;
  font-size: 11px;
  font-weight: 600;
  line-height: 1;
  cursor: pointer;
}

.refresh-button.disabled {
  opacity: 0.6;
}

.refresh-icon {
  font-size: 14px;
  line-height: 1;
}

.refresh-text {
  line-height: 1;
}

.energy-loading {
  margin-top: 14px;
  font-size: 13px;
  color: #6b7280;
}

.energy-body {
  margin-top: 14px;
}

.energy-grid {
  display: flex;
  gap: 12px;
}

.energy-item {
  flex: 1;
  min-width: 0;
  padding: 14px 12px;
  border-radius: 14px;
  background: #f7fbf9;
  border: 1px solid #e5efe9;
}

.energy-label {
  display: block;
  font-size: 12px;
  color: #6b7280;
}

.energy-value {
  display: block;
  margin-top: 6px;
  font-size: 24px;
  font-weight: 800;
  line-height: 1.2;
  color: #1f6f4a;
}

.energy-unit {
  display: block;
  margin-top: 2px;
  font-size: 11px;
  color: #9ca3af;
}

.recommended-box {
  margin-top: 12px;
  padding: 12px;
  border-radius: 14px;
  background: #f0f9f4;
}

.recommended-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
}

.recommended-label {
  font-size: 13px;
  color: #4b5563;
}

.recommended-value {
  font-size: 16px;
  font-weight: 700;
  color: #1f6f4a;
}

.energy-macro-row {
  display: flex;
  flex-wrap: wrap;
  gap: 8px 12px;
  margin-top: 8px;
}

.energy-macro {
  font-size: 12px;
  color: #4b5563;
}

.floor-hint {
  display: block;
  margin-top: 8px;
  font-size: 11px;
  line-height: 1.5;
  color: #b07b2c;
}

.energy-note {
  display: block;
  margin-top: 12px;
  font-size: 11px;
  line-height: 1.6;
  color: #9ca3af;
}

.energy-empty {
  margin-top: 14px;
  padding: 14px;
  border-radius: 14px;
  background: #f7fbf9;
}

.energy-empty-title {
  display: block;
  font-size: 13px;
  font-weight: 600;
  color: #374151;
}

.energy-empty-sub {
  display: block;
  margin-top: 4px;
  font-size: 12px;
  line-height: 1.5;
  color: #6b7280;
}

.info-card {
  margin-top: 14px;
  padding: 6px 18px;
}

.info-row {
  display: flex;
  justify-content: space-between;
  padding: 14px 0;
  border-bottom: 1px solid #eef5f1;
}

.info-row:last-child {
  border-bottom: none;
}

.info-label {
  font-size: 14px;
  color: #4b5563;
}

.info-value {
  font-size: 14px;
  color: #1f2933;
}

.info-value.muted {
  color: #9ca3af;
}

.action-card {
  margin-top: 14px;
  padding: 18px;
}

.action-title {
  display: block;
  font-size: 14px;
  font-weight: 700;
  color: #1f6f4a;
}

.action-text {
  display: block;
  margin-top: 8px;
  font-size: 12px;
  line-height: 1.7;
  color: #6b7280;
}

.feedback-card {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  margin-top: 14px;
  padding: 18px;
}

.feedback-copy {
  flex: 1;
  min-width: 0;
}

.feedback-title {
  display: block;
  font-size: 14px;
  font-weight: 700;
  color: #1f6f4a;
}

.feedback-sub {
  display: block;
  margin-top: 8px;
  font-size: 12px;
  line-height: 1.7;
  color: #6b7280;
}

.feedback-arrow {
  flex: 0 0 auto;
  color: #2f9e6e;
  font-size: 18px;
}

.logout-button {
  width: 100%;
  height: 46px;
  margin-top: 22px;
  border-radius: 999px;
  background: #ffffff;
  color: #d9534f;
  border: 1px solid #f3d4d2;
  font-size: 15px;
  line-height: 46px;
}
</style>
