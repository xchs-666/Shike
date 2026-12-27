package com.shike.goal;

import com.shike.analysis.EnergyCalculator;
import com.shike.analysis.EnergyResult;
import com.shike.common.api.ErrorCode;
import com.shike.common.exception.ApiException;
import com.shike.goal.dto.GoalData;
import com.shike.goal.dto.GoalUpsertRequest;
import com.shike.goal.dto.NutritionTargets;
import com.shike.profile.ProfileService;
import com.shike.profile.dto.ProfileData;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.ZoneOffset;

@Service
@RequiredArgsConstructor
public class GoalService {

    private final ProfileService profileService;
    private final EnergyCalculator energyCalculator;
    private final UserGoalMapper userGoalMapper;

    public GoalData get(Long userId) {
        ProfileData profile = profileService.get(userId);
        EnergyResult energy = energyCalculator.calculate(profile);

        NutritionTargets recommended = energy.profileComplete()
                ? new NutritionTargets(
                        energy.recommendedCalories(),
                        energy.proteinGrams(),
                        energy.carbsGrams(),
                        energy.fatGrams()
                )
                : null;

        UserGoal userGoal = userGoalMapper.selectById(userId);
        boolean manual = userGoal != null
                && TargetMode.MANUAL.name().equals(userGoal.getTargetMode())
                && completeManualTargets(userGoal);
        NutritionTargets manualTargets = manual
                ? new NutritionTargets(
                        userGoal.getDailyCalorieTarget(),
                        userGoal.getProteinTarget(),
                        userGoal.getCarbsTarget(),
                        userGoal.getFatTarget()
                )
                : null;

        return new GoalData(
                manual ? TargetMode.MANUAL : TargetMode.AUTO,
                manual ? manualTargets : recommended,
                recommended,
                energy.bmr(),
                energy.tdee(),
                energy.profileComplete(),
                energy.calorieFloorApplied()
        );
    }

    public GoalData save(Long userId, GoalUpsertRequest request) {
        profileService.get(userId);
        if (request == null || request.targetMode() == null) {
            throw new ApiException(ErrorCode.VALIDATION_ERROR, "目标模式不能为空");
        }
        LocalDateTime now = LocalDateTime.now(ZoneOffset.UTC);
        UserGoal existing = userGoalMapper.selectById(userId);
        boolean creating = existing == null;
        UserGoal goal = creating ? new UserGoal() : existing;
        goal.setUserId(userId);
        goal.setTargetMode(request.targetMode().name());
        if (request.targetMode() == TargetMode.MANUAL) {
            validateManualTargets(request);
            goal.setDailyCalorieTarget(request.dailyCalorieTarget());
            goal.setProteinTarget(scale(request.proteinTarget()));
            goal.setCarbsTarget(scale(request.carbsTarget()));
            goal.setFatTarget(scale(request.fatTarget()));
        } else {
            goal.setDailyCalorieTarget(null);
            goal.setProteinTarget(null);
            goal.setCarbsTarget(null);
            goal.setFatTarget(null);
        }
        goal.setUpdatedAt(now);
        if (creating) {
            goal.setCreatedAt(now);
            userGoalMapper.insert(goal);
        } else {
            userGoalMapper.updateById(goal);
        }
        return get(userId);
    }

    private void validateManualTargets(GoalUpsertRequest request) {
        if (request.dailyCalorieTarget() == null
                || request.proteinTarget() == null
                || request.carbsTarget() == null
                || request.fatTarget() == null) {
            throw new ApiException(ErrorCode.VALIDATION_ERROR, "请完整填写每日热量、蛋白质、碳水和脂肪目标");
        }
        if (request.dailyCalorieTarget() < 800 || request.dailyCalorieTarget() > 6000) {
            throw new ApiException(ErrorCode.VALIDATION_ERROR, "每日热量目标应在 800-6000 kcal 之间");
        }
        validateMacro(request.proteinTarget(), "蛋白质");
        validateMacro(request.carbsTarget(), "碳水");
        validateMacro(request.fatTarget(), "脂肪");
    }

    private void validateMacro(BigDecimal value, String name) {
        if (value.compareTo(new BigDecimal("0.1")) < 0 || value.compareTo(new BigDecimal("1000.0")) > 0) {
            throw new ApiException(ErrorCode.VALIDATION_ERROR, name + "目标应在 0.1-1000g 之间");
        }
    }

    private boolean completeManualTargets(UserGoal goal) {
        return goal.getDailyCalorieTarget() != null
                && goal.getProteinTarget() != null
                && goal.getCarbsTarget() != null
                && goal.getFatTarget() != null;
    }

    private BigDecimal scale(BigDecimal value) {
        return value == null ? null : value.setScale(1, RoundingMode.HALF_UP);
    }
}
