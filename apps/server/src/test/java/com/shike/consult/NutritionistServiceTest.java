package com.shike.consult;

import com.shike.analysis.EnergyCalculator;
import com.shike.consult.dto.ConsultAdvice;
import com.shike.consult.dto.ConsultModeAdvice;
import com.shike.record.DietRecord;
import com.shike.record.DietRecordMapper;
import com.shike.profile.Gender;
import com.shike.profile.GoalType;
import com.shike.profile.ProfileService;
import com.shike.profile.dto.ProfileData;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class NutritionistServiceTest {

    private static final Long USER_ID = 1L;
    private static final LocalDate TODAY = LocalDate.of(2026, 12, 25);

    @Mock
    private ProfileService profileService;

    @Mock
    private DietRecordMapper dietRecordMapper;

    private NutritionistService service;

    @BeforeEach
    void setUp() {
        service = new NutritionistService(profileService, new EnergyCalculator(), dietRecordMapper);
    }

    @Test
    void computesIntakeMinusBmrAndThreeExerciseModes() {
        when(profileService.get(USER_ID)).thenReturn(profile(true));
        when(dietRecordMapper.selectList(any())).thenReturn(List.of(
                record("早餐", "600"),
                record("午餐", "1100")
        ));

        ConsultAdvice advice = service.getAdvice(USER_ID, TODAY);

        assertTrue(advice.profileComplete());
        assertTrue(advice.hasRecords());
        assertEquals(2, advice.recordCount());
        assertEquals(new BigDecimal("1700.0"), advice.intakeCalories());
        assertEquals(new BigDecimal("1688.8"), advice.bmr());
        assertEquals(new BigDecimal("2617.6"), advice.tdee());
        assertEquals(new BigDecimal("11.2"), advice.intakeMinusBmr());
        assertEquals(GoalType.MAINTAIN, advice.defaultMode());

        assertEquals(3, advice.modes().size());
        ConsultModeAdvice maintain = advice.modes().get(0);
        ConsultModeAdvice lose = advice.modes().get(1);
        ConsultModeAdvice gain = advice.modes().get(2);

        assertEquals(GoalType.MAINTAIN, maintain.mode());
        assertEquals("维持身材", maintain.title());
        assertEquals(2618, maintain.targetCalories());
        assertEquals(918, maintain.intakeGapKcal());
        assertEquals(0, maintain.overTargetKcal());
        assertEquals(150, maintain.exerciseBurnTargetKcal());
        assertFalse(maintain.exercises().isEmpty());
        assertNotNull(maintain.weeklyPlan());

        assertEquals(GoalType.LOSE, lose.mode());
        assertEquals("减肥", lose.title());
        assertEquals(2318, lose.targetCalories());
        assertEquals(618, lose.intakeGapKcal());
        assertEquals(4, lose.exercises().size());
        assertTrue(lose.exercises().stream().allMatch(item -> item.durationMinutes() > 0));
        assertTrue(lose.exercises().stream().allMatch(item -> item.estimatedBurnKcal() > 0));

        assertEquals(GoalType.GAIN, gain.mode());
        assertEquals("增肌", gain.title());
        assertEquals(2918, gain.targetCalories());
        assertEquals(1218, gain.intakeGapKcal());
        assertEquals(0, gain.exerciseBurnTargetKcal());
        assertTrue(gain.exercises().stream().anyMatch(item -> item.kind() == ExerciseKind.STRENGTH));
    }

    @Test
    void capsExerciseBurnAndMarksOverTargetCalories() {
        when(profileService.get(USER_ID)).thenReturn(profile(true));
        when(dietRecordMapper.selectList(any())).thenReturn(List.of(record("大餐", "3500")));

        ConsultAdvice advice = service.getAdvice(USER_ID, TODAY);

        ConsultModeAdvice maintain = advice.modes().get(0);
        ConsultModeAdvice lose = advice.modes().get(1);
        ConsultModeAdvice gain = advice.modes().get(2);

        assertEquals(882, maintain.overTargetKcal());
        assertEquals(600, maintain.exerciseBurnTargetKcal());
        assertTrue(maintain.summary().contains("不建议只靠加大运动量"));

        assertEquals(1182, lose.overTargetKcal());
        assertEquals(600, lose.exerciseBurnTargetKcal());
        assertTrue(lose.summary().contains("不建议只靠运动"));

        assertEquals(582, gain.overTargetKcal());
        assertEquals(300, gain.exerciseBurnTargetKcal());
        assertTrue(gain.exercises().stream().anyMatch(item -> item.name().equals("慢跑")));
    }

    @Test
    void returnsGuidingAdviceWhenThereAreNoRecords() {
        when(profileService.get(USER_ID)).thenReturn(profile(true));
        when(dietRecordMapper.selectList(any())).thenReturn(List.of());

        ConsultAdvice advice = service.getAdvice(USER_ID, TODAY);

        assertFalse(advice.hasRecords());
        assertNull(advice.intakeMinusBmr());
        assertTrue(advice.message().contains("还没有饮食记录"));
        assertEquals(3, advice.modes().size());
        assertTrue(advice.modes().stream().noneMatch(ConsultModeAdvice::available));
        assertTrue(advice.modes().stream().allMatch(item -> item.exercises().isEmpty()));
        assertEquals(2618, advice.modes().get(0).targetCalories());
    }

    @Test
    void requiresCompleteProfileBeforeCalculatingBmr() {
        when(profileService.get(USER_ID)).thenReturn(profile(false));
        when(dietRecordMapper.selectList(any())).thenReturn(List.of(record("早餐", "300")));

        ConsultAdvice advice = service.getAdvice(USER_ID, TODAY);

        assertFalse(advice.profileComplete());
        assertTrue(advice.hasRecords());
        assertNull(advice.bmr());
        assertNull(advice.tdee());
        assertNull(advice.intakeMinusBmr());
        assertTrue(advice.message().contains("补全"));
        assertTrue(advice.modes().stream().allMatch(item -> item.targetCalories() == null));
        assertTrue(advice.modes().stream().allMatch(item -> item.exercises().isEmpty()));
    }

    @Test
    void usesGentleActivityWhenIntakeIsBelowBmr() {
        when(profileService.get(USER_ID)).thenReturn(profile(true));
        when(dietRecordMapper.selectList(any())).thenReturn(List.of(record("早餐", "1000")));

        ConsultAdvice advice = service.getAdvice(USER_ID, TODAY);

        assertEquals(new BigDecimal("-688.8"), advice.intakeMinusBmr());
        ConsultModeAdvice maintain = advice.modes().get(0);
        ConsultModeAdvice lose = advice.modes().get(1);
        ConsultModeAdvice gain = advice.modes().get(2);

        assertEquals(100, maintain.exerciseBurnTargetKcal());
        assertTrue(maintain.summary().contains("低于基础代谢"));
        assertTrue(maintain.exercises().stream().allMatch(item -> item.intensity() == ExerciseIntensity.LOW));

        assertEquals(100, lose.exerciseBurnTargetKcal());
        assertTrue(lose.summary().contains("低于基础代谢"));

        assertTrue(gain.summary().contains("低于基础代谢"));
    }

    private ProfileData profile(boolean complete) {
        return new ProfileData(
                complete ? Gender.MALE : Gender.UNKNOWN,
                complete ? LocalDate.of(2004, 1, 1) : null,
                complete ? new BigDecimal("175.0") : null,
                complete ? new BigDecimal("70.0") : null,
                complete ? 3 : 1,
                GoalType.MAINTAIN,
                complete
        );
    }

    private DietRecord record(String foodName, String calories) {
        DietRecord record = new DietRecord();
        record.setFoodName(foodName);
        record.setCalories(new BigDecimal(calories));
        return record;
    }
}
