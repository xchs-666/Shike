package com.shike.profile;

import com.shike.common.api.ErrorCode;
import com.shike.common.exception.ApiException;
import com.shike.profile.dto.ProfileData;
import com.shike.profile.dto.ProfileUpsertRequest;
import com.shike.user.AppUserMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.ZoneOffset;

@Service
@RequiredArgsConstructor
public class ProfileService {

    private final UserProfileMapper userProfileMapper;
    private final AppUserMapper appUserMapper;

    public ProfileData get(Long userId) {
        requireUser(userId);
        UserProfile profile = userProfileMapper.selectById(userId);
        if (profile == null) {
            return defaultProfile();
        }
        return toData(profile);
    }

    @Transactional
    public ProfileData save(Long userId, ProfileUpsertRequest request) {
        requireUser(userId);
        LocalDateTime now = LocalDateTime.now(ZoneOffset.UTC);
        UserProfile profile = userProfileMapper.selectById(userId);
        boolean creating = profile == null;
        if (creating) {
            profile = new UserProfile();
            profile.setUserId(userId);
            profile.setCreatedAt(now);
        }

        profile.setGender(request.gender().dbValue());
        profile.setBirthDate(request.birthDate());
        profile.setHeightCm(scale(request.heightCm()));
        profile.setWeightKg(scale(request.weightKg()));
        profile.setActivityLevel(request.activityLevel());
        profile.setGoalType(request.goalType().dbValue());
        profile.setUpdatedAt(now);

        if (creating) {
            userProfileMapper.insert(profile);
        } else {
            userProfileMapper.updateById(profile);
        }
        return toData(profile);
    }

    private ProfileData defaultProfile() {
        return new ProfileData(Gender.UNKNOWN, null, null, null, 1, GoalType.MAINTAIN, false);
    }

    private void requireUser(Long userId) {
        if (appUserMapper.selectById(userId) == null) {
            throw new ApiException(ErrorCode.NOT_FOUND, "用户不存在");
        }
    }

    private BigDecimal scale(BigDecimal value) {
        return value.setScale(1, RoundingMode.HALF_UP);
    }

    private ProfileData toData(UserProfile profile) {
        Gender gender = Gender.fromDb(profile.getGender());
        GoalType goalType = GoalType.fromDb(profile.getGoalType());
        boolean complete = gender != Gender.UNKNOWN
                && profile.getBirthDate() != null
                && profile.getHeightCm() != null
                && profile.getWeightKg() != null
                && profile.getActivityLevel() != null
                && profile.getGoalType() != null;
        return new ProfileData(
                gender,
                profile.getBirthDate(),
                profile.getHeightCm(),
                profile.getWeightKg(),
                profile.getActivityLevel() == null ? 1 : profile.getActivityLevel(),
                goalType,
                complete
        );
    }
}
