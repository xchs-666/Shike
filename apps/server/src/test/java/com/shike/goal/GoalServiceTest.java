package com.shike.goal;

import com.shike.analysis.EnergyCalculator;
import com.shike.analysis.EnergyResult;
import com.shike.common.api.ErrorCode;
import com.shike.common.exception.ApiException;
import com.shike.goal.dto.GoalData;
import com.shike.goal.dto.GoalUpsertRequest;
import com.shike.goal.dto.NutritionTargets;
import com.shike.profile.Gender;
import com.shike.profile.GoalType;
import com.shike.profile.ProfileService;
import com.shike.profile.dto.ProfileData;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class GoalServiceTest {

    @Mock
    private ProfileService profileService;

    @Mock
    private EnergyCalculator energyCalculator;

    @Mock
    private UserGoalMapper userGoalMapper;

    @InjectMocks
    private GoalService goalService;

    @Test
    void buildsAutoTargetsFromEnergyEstimate() {
        ProfileData profile = profile(true);
        EnergyResult energy = new EnergyResult(
                new BigDecimal("1688.8"),
                new BigDecimal("2617.6"),
                2618,
                new BigDecimal("130.9"),
                new BigDecimal("327.3"),
                new BigDecimal("87.3"),
                true,
                false
        );
        when(profileService.get(1L)).thenReturn(profile);
        when(energyCalculator.calculate(profile)).thenReturn(energy);

        GoalData data = goalService.get(1L);

        assertEquals(TargetMode.AUTO, data.targetMode());
        assertNotNull(data.recommended());
        assertEquals(2618, data.recommended().calories());
        assertEquals(new BigDecimal("130.9"), data.recommended().protein());
        assertEquals(new BigDecimal("327.3"), data.recommended().carbs());
        assertEquals(new BigDecimal("87.3"), data.recommended().fat());
        assertEquals(data.recommended(), data.targets());
        assertEquals(new BigDecimal("1688.8"), data.bmr());
        assertEquals(new BigDecimal("2617.6"), data.tdee());
        assertTrue(data.profileComplete());
        assertFalse(data.calorieFloorApplied());
    }

    @Test
    void returnsEmptyGoalsWhenProfileIsIncomplete() {
        ProfileData profile = profile(false);
        when(profileService.get(1L)).thenReturn(profile);
        when(energyCalculator.calculate(profile)).thenReturn(EnergyResult.incomplete());

        GoalData data = goalService.get(1L);

        assertEquals(TargetMode.AUTO, data.targetMode());
        assertNull(data.targets());
        assertNull(data.recommended());
        assertNull(data.bmr());
        assertNull(data.tdee());
        assertFalse(data.profileComplete());
        assertFalse(data.calorieFloorApplied());
    }

    @Test
    void carriesCalorieFloorFlag() {
        ProfileData profile = profile(true);
        EnergyResult energy = new EnergyResult(
                new BigDecimal("1051.5"),
                new BigDecimal("1261.8"),
                1200,
                new BigDecimal("60.0"),
                new BigDecimal("150.0"),
                new BigDecimal("40.0"),
                true,
                true
        );
        when(profileService.get(1L)).thenReturn(profile);
        when(energyCalculator.calculate(profile)).thenReturn(energy);

        GoalData data = goalService.get(1L);

        assertTrue(data.calorieFloorApplied());
        assertEquals(new NutritionTargets(1200, new BigDecimal("60.0"),
                new BigDecimal("150.0"), new BigDecimal("40.0")), data.recommended());
    }

    @Test
    void manualTargetOverridesRecommendedWhileKeepingRecommendation() {
        ProfileData profile = profile(true);
        when(profileService.get(1L)).thenReturn(profile);
        when(energyCalculator.calculate(profile)).thenReturn(recommendedEnergy());
        UserGoal goal = new UserGoal();
        goal.setUserId(1L);
        goal.setTargetMode("MANUAL");
        goal.setDailyCalorieTarget(1800);
        goal.setProteinTarget(new BigDecimal("100.0"));
        goal.setCarbsTarget(new BigDecimal("220.0"));
        goal.setFatTarget(new BigDecimal("60.0"));
        when(userGoalMapper.selectById(1L)).thenReturn(goal);

        GoalData data = goalService.get(1L);

        assertEquals(TargetMode.MANUAL, data.targetMode());
        assertEquals(new NutritionTargets(1800, new BigDecimal("100.0"),
                new BigDecimal("220.0"), new BigDecimal("60.0")), data.targets());
        assertEquals(2618, data.recommended().calories());
    }

    @Test
    void savesManualTargetsAndReturnsManualMode() {
        ProfileData profile = profile(true);
        when(profileService.get(1L)).thenReturn(profile);
        when(energyCalculator.calculate(profile)).thenReturn(recommendedEnergy());
        UserGoal saved = new UserGoal();
        saved.setUserId(1L);
        saved.setTargetMode("MANUAL");
        saved.setDailyCalorieTarget(1800);
        saved.setProteinTarget(new BigDecimal("100.0"));
        saved.setCarbsTarget(new BigDecimal("220.0"));
        saved.setFatTarget(new BigDecimal("60.0"));
        when(userGoalMapper.selectById(1L)).thenReturn(null, saved);

        GoalData data = goalService.save(1L, new GoalUpsertRequest(
                TargetMode.MANUAL, 1800,
                new BigDecimal("100"), new BigDecimal("220"), new BigDecimal("60")
        ));

        assertEquals(TargetMode.MANUAL, data.targetMode());
        assertEquals(1800, data.targets().calories());
        verify(userGoalMapper).insert(any(UserGoal.class));
    }

    @Test
    void rejectsIncompleteManualTargets() {
        when(profileService.get(1L)).thenReturn(profile(true));

        ApiException exception = assertThrows(
                ApiException.class,
                () -> goalService.save(1L, new GoalUpsertRequest(TargetMode.MANUAL, 1800, null, null, null))
        );

        assertEquals(ErrorCode.VALIDATION_ERROR, exception.getErrorCode());
    }

    private EnergyResult recommendedEnergy() {
        return new EnergyResult(
                new BigDecimal("1688.8"),
                new BigDecimal("2617.6"),
                2618,
                new BigDecimal("130.9"),
                new BigDecimal("327.3"),
                new BigDecimal("87.3"),
                true,
                false
        );
    }

    private ProfileData profile(boolean complete) {
        return new ProfileData(
                complete ? Gender.FEMALE : Gender.UNKNOWN,
                complete ? LocalDate.of(2004, 1, 1) : null,
                complete ? new BigDecimal("165.0") : null,
                complete ? new BigDecimal("55.0") : null,
                2,
                GoalType.MAINTAIN,
                complete
        );
    }
}
