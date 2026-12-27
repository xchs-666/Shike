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
              v-if="avatarSrc"
              class="avatar-image"
              :src="avatarSrc"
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

  </view>
</template>

<script setup lang="ts">
import { computed, reactive, ref } from 'vue';
import { onShow } from '@dcloudio/uni-app';
import { profileApi } from '@/api/profile';
import { userApi } from '@/api/user';
import { useAuthStore } from '@/stores/auth';
import type { Gender, GoalType, ProfileData, ProfileUpsertRequest } from '@/types/api';
import { resolveAvatarUrl } from '@/utils/avatar';
import { todayDateString } from '@/utils/format';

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
const displayName = computed(() => auth.user?.nickname || auth.user?.username || '同学');
const avatarText = computed(() => displayName.value.slice(0, 1));
const avatarSrc = computed(() => resolveAvatarUrl(auth.user?.avatarUrl));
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

</style>
