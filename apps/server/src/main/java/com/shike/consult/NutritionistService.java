package com.shike.consult;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.shike.analysis.EnergyCalculator;
import com.shike.analysis.EnergyResult;
import com.shike.consult.dto.ConsultAdvice;
import com.shike.consult.dto.ConsultModeAdvice;
import com.shike.consult.dto.ExerciseRecommendation;
import com.shike.profile.GoalType;
import com.shike.profile.ProfileService;
import com.shike.profile.dto.ProfileData;
import com.shike.record.DietRecord;
import com.shike.record.DietRecordMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * “今日建议”计算引擎。
 *
 * <p>今天记录的食物热量先求和，再减去基础代谢 BMR，得到“摄入 − 基础代谢”;
 * 然后分别按维持身材、减肥、增肌三个目标，把能量差额换算成可执行的运动方案。
 * 方案不依赖外部 LLM，所有数字都来自饮食记录和个人资料，避免编造数据。</p>
 */
@Service
@RequiredArgsConstructor
public class NutritionistService {

    private static final ZoneId APP_ZONE = ZoneId.of("Asia/Shanghai");
    private static final String DISCLAIMER =
            "运动与营养建议仅供参考，不能替代医生或注册营养师；如有不适请停止运动并及时就医。";

    private static final int BASELINE_EXERCISE_BURN = 150;
    private static final int LOW_INTAKE_EXERCISE_BURN = 100;
    private static final int MAX_EXERCISE_BURN = 600;
    private static final int MAX_GAIN_EXTRA_BURN = 300;

    private static final ExerciseDefinition LEISURE_WALK = new ExerciseDefinition(
            "散步", ExerciseKind.CARDIO, ExerciseIntensity.LOW, 3.0,
            "每天均可",
            "轻松步行，能正常交谈即可；适合恢复日或摄入偏低时。"
    );
    private static final ExerciseDefinition BRISK_WALK = new ExerciseDefinition(
            "快走", ExerciseKind.CARDIO, ExerciseIntensity.LOW, 4.3,
            "每周 3–5 次",
            "保持微微出汗、能说话但不能唱歌的速度；对关节较友好。"
    );
    private static final ExerciseDefinition YOGA = new ExerciseDefinition(
            "瑜伽 / 拉伸", ExerciseKind.MOBILITY, ExerciseIntensity.LOW, 2.5,
            "每天均可",
            "以呼吸配合的舒缓拉伸为主，动作缓慢，避免憋气。"
    );
    private static final ExerciseDefinition JOGGING = new ExerciseDefinition(
            "慢跑", ExerciseKind.CARDIO, ExerciseIntensity.MODERATE, 7.0,
            "每周 3–4 次",
            "中低配速慢跑；跑前热身、跑后拉伸，关节不适时改为快走。"
    );
    private static final ExerciseDefinition CYCLING = new ExerciseDefinition(
            "骑行", ExerciseKind.CARDIO, ExerciseIntensity.MODERATE, 6.8,
            "每周 3–5 次",
            "中等阻力骑行，调整好座椅高度，注意补水。"
    );
    private static final ExerciseDefinition BADMINTON = new ExerciseDefinition(
            "羽毛球", ExerciseKind.CARDIO, ExerciseIntensity.MODERATE, 5.5,
            "每周 2–3 次",
            "中等强度对打或步法练习；运动前充分热身，避免急停急转。"
    );
    private static final ExerciseDefinition JUMP_ROPE = new ExerciseDefinition(
            "跳绳", ExerciseKind.CARDIO, ExerciseIntensity.HIGH, 11.0,
            "每周 2–3 次",
            "前脚掌落地、膝盖微屈；分组进行，组间休息，避免连续猛跳。"
    );
    private static final ExerciseDefinition FULL_BODY_STRENGTH = new ExerciseDefinition(
            "全身自重力量训练", ExerciseKind.STRENGTH, ExerciseIntensity.MODERATE, 5.0,
            "每周 2–4 次",
            "深蹲、俯卧撑、臀桥、平板支撑等复合动作，动作质量优先于次数。"
    );
    private static final ExerciseDefinition SQUAT_PUSHUP = new ExerciseDefinition(
            "深蹲 + 俯卧撑循环", ExerciseKind.STRENGTH, ExerciseIntensity.MODERATE, 4.8,
            "力量训练日",
            "深蹲与俯卧撑交替进行，组间休息 60–90 秒；必要时降低次数或改用跪姿。"
    );

    private static final List<ExerciseDefinition> MAINTAIN_OPTIONS = List.of(
            BRISK_WALK, CYCLING, BADMINTON, JOGGING
    );
    private static final List<ExerciseDefinition> LOSE_OPTIONS = List.of(
            BRISK_WALK, JOGGING, JUMP_ROPE, FULL_BODY_STRENGTH
    );
    private static final List<ExerciseDefinition> LOW_INTENSITY_OPTIONS = List.of(
            LEISURE_WALK, BRISK_WALK, YOGA
    );

    private final ProfileService profileService;
    private final EnergyCalculator energyCalculator;
    private final DietRecordMapper dietRecordMapper;

    public ConsultAdvice getAdvice(Long userId) {
        return getAdvice(userId, LocalDate.now(APP_ZONE));
    }

    public ConsultAdvice getAdvice(Long userId, LocalDate date) {
        ProfileData profile = profileService.get(userId);
        EnergyResult energy = energyCalculator.calculate(profile, date);
        List<DietRecord> records = dietRecordMapper.selectList(
                Wrappers.lambdaQuery(DietRecord.class)
                        .eq(DietRecord::getUserId, userId)
                        .eq(DietRecord::getRecordedDate, date)
        );
        BigDecimal intake = sumCalories(records);
        boolean hasRecords = !records.isEmpty();
        boolean profileComplete = energy.profileComplete();

        List<ConsultModeAdvice> modes = List.of(
                buildMode(GoalType.MAINTAIN, profile, energy, date, intake, hasRecords),
                buildMode(GoalType.LOSE, profile, energy, date, intake, hasRecords),
                buildMode(GoalType.GAIN, profile, energy, date, intake, hasRecords)
        );

        String message;
        if (!profileComplete) {
            message = "请先在「我的」补全性别、出生日期、身高、体重和活动水平，才能计算基础代谢并生成运动建议。";
        } else if (!hasRecords) {
            message = "今天还没有饮食记录，先记录一餐，再生成更准确的运动建议。";
        } else {
            message = "已根据今日记录和基础代谢，生成维持身材、减肥、增肌三套运动建议。";
        }

        BigDecimal intakeMinusBmr = profileComplete && hasRecords
                ? intake.subtract(energy.bmr()).setScale(1, RoundingMode.HALF_UP)
                : null;
        GoalType defaultMode = profile.goalType() == null ? GoalType.MAINTAIN : profile.goalType();

        return new ConsultAdvice(
                date,
                defaultMode,
                profileComplete,
                hasRecords,
                message,
                records.size(),
                intake,
                energy.bmr(),
                energy.tdee(),
                profile.weightKg(),
                intakeMinusBmr,
                modes,
                DISCLAIMER
        );
    }

    private ConsultModeAdvice buildMode(
            GoalType mode,
            ProfileData profile,
            EnergyResult baseEnergy,
            LocalDate date,
            BigDecimal intake,
            boolean hasRecords
    ) {
        String title = title(mode);
        if (!baseEnergy.profileComplete()) {
            return unavailableMode(mode, title, null,
                    "请先补全个人资料，才能按「" + title + "」生成运动建议。");
        }

        Integer target = energyCalculator.calculate(profile, date, mode).recommendedCalories();
        if (!hasRecords) {
            return unavailableMode(mode, title, target,
                    "今天还没有饮食记录，先记录一餐，再按「" + title + "」生成运动建议。");
        }

        int intakeInt = intake.setScale(0, RoundingMode.HALF_UP).intValue();
        int targetInt = target;
        int intakeGap = targetInt - intakeInt;
        int overTarget = Math.max(0, intakeInt - targetInt);
        boolean lowIntake = intake.compareTo(baseEnergy.bmr()) < 0;
        BigDecimal weightKg = profile.weightKg();
        String energySentence = energySentence(intake, baseEnergy.bmr(), intake.subtract(baseEnergy.bmr()));

        return switch (mode) {
            case MAINTAIN -> maintainAdvice(
                    title, targetInt, intakeGap, overTarget, lowIntake, weightKg, energySentence
            );
            case LOSE -> loseAdvice(
                    title, targetInt, intakeGap, overTarget, lowIntake, weightKg, energySentence
            );
            case GAIN -> gainAdvice(
                    title, targetInt, intakeGap, overTarget, lowIntake, weightKg, energySentence
            );
        };
    }

    private ConsultModeAdvice maintainAdvice(
            String title,
            int target,
            int intakeGap,
            int overTarget,
            boolean lowIntake,
            BigDecimal weightKg,
            String energySentence
    ) {
        if (lowIntake) {
            int burnTarget = LOW_INTAKE_EXERCISE_BURN;
            return new ConsultModeAdvice(
                    GoalType.MAINTAIN, title, true, target, intakeGap, overTarget, burnTarget,
                    energySentence + "摄入低于基础代谢，暂不建议额外加大运动量；以下以低强度活动为主，同时优先保证规律进食。",
                    "本周以恢复和规律活动为主：散步、快走或拉伸 20–30 分钟即可，不建议高强度训练。",
                    burnTargetExercises(LOW_INTENSITY_OPTIONS, burnTarget, weightKg)
            );
        }

        if (overTarget > 0) {
            int burnTarget = Math.max(100, Math.min(overTarget, MAX_EXERCISE_BURN));
            String summary;
            if (overTarget > MAX_EXERCISE_BURN) {
                summary = energySentence
                        + "比维持目标（" + target + " kcal）高 " + overTarget + " kcal。运动方案按最多消耗 "
                        + MAX_EXERCISE_BURN + " kcal 设计，其余部分应通过减少高热量食物来调整，不建议只靠加大运动量。";
            } else {
                summary = energySentence
                        + "比维持目标（" + target + " kcal）高 " + overTarget
                        + " kcal；建议用运动额外消耗约 " + burnTarget + " kcal，把热量拉回维持区间。";
            }
            return new ConsultModeAdvice(
                    GoalType.MAINTAIN, title, true, target, intakeGap, overTarget, burnTarget,
                    summary,
                    "每周 3–5 次中等强度有氧，每次 20–40 分钟；可从下列任选一项或组合完成。",
                    burnTargetExercises(MAINTAIN_OPTIONS, burnTarget, weightKg)
            );
        }

        int burnTarget = BASELINE_EXERCISE_BURN;
        return new ConsultModeAdvice(
                GoalType.MAINTAIN, title, true, target, intakeGap, overTarget, burnTarget,
                energySentence + "在维持目标（" + target + " kcal）以内，保持规律的中等强度活动即可；建议每日活动消耗约 "
                        + burnTarget + " kcal。",
                "每周至少 150 分钟中等强度有氧；可从下列任选一项或组合完成。",
                burnTargetExercises(MAINTAIN_OPTIONS, burnTarget, weightKg)
        );
    }

    private ConsultModeAdvice loseAdvice(
            String title,
            int target,
            int intakeGap,
            int overTarget,
            boolean lowIntake,
            BigDecimal weightKg,
            String energySentence
    ) {
        if (lowIntake) {
            int burnTarget = LOW_INTAKE_EXERCISE_BURN;
            return new ConsultModeAdvice(
                    GoalType.LOSE, title, true, target, intakeGap, overTarget, burnTarget,
                    energySentence + "摄入低于基础代谢，不建议再通过加大运动制造更大缺口；以下为低强度活动，请保证规律进食和蛋白质摄入。",
                    "本周先恢复规律饮食，活动以散步或拉伸为主；身体恢复后再逐步增加有氧时间。",
                    burnTargetExercises(LOW_INTENSITY_OPTIONS, burnTarget, weightKg)
            );
        }

        if (overTarget > 0) {
            int burnTarget = Math.max(150, Math.min(overTarget, MAX_EXERCISE_BURN));
            String summary;
            if (overTarget > MAX_EXERCISE_BURN) {
                summary = energySentence
                        + "比减脂目标（" + target + " kcal）高 " + overTarget + " kcal。运动方案按最多消耗 "
                        + MAX_EXERCISE_BURN + " kcal 设计，超出较多时仍需减少高热量食物，不建议只靠运动。";
            } else {
                summary = energySentence
                        + "比减脂目标（" + target + " kcal）高 " + overTarget
                        + " kcal；建议运动额外消耗约 " + burnTarget + " kcal，把摄入拉回目标附近。";
            }
            return new ConsultModeAdvice(
                    GoalType.LOSE, title, true, target, intakeGap, overTarget, burnTarget,
                    summary,
                    "每周 3–5 次有氧（每次 30–45 分钟）＋每周 2 次力量训练；不要连续多天高强度训练。",
                    burnTargetExercises(LOSE_OPTIONS, burnTarget, weightKg)
            );
        }

        int burnTarget = BASELINE_EXERCISE_BURN;
        return new ConsultModeAdvice(
                GoalType.LOSE, title, true, target, intakeGap, overTarget, burnTarget,
                energySentence + "已达到减脂目标（" + target + " kcal）；运动以约 " + burnTarget
                        + " kcal 的中等强度活动为辅，重点保证蛋白质和规律饮食。",
                "每周 3–5 次有氧（每次 30–45 分钟）＋每周 2 次力量训练；循序增加，不要连续多天高强度训练。",
                burnTargetExercises(LOSE_OPTIONS, burnTarget, weightKg)
        );
    }

    private ConsultModeAdvice gainAdvice(
            String title,
            int target,
            int intakeGap,
            int overTarget,
            boolean lowIntake,
            BigDecimal weightKg,
            String energySentence
    ) {
        if (lowIntake) {
            return new ConsultModeAdvice(
                    GoalType.GAIN, title, true, target, intakeGap, overTarget, 0,
                    energySentence + "摄入低于基础代谢，先恢复规律进食；训练以力量为主，避免大运动量有氧。",
                    "每周 3–4 次力量训练（每次 30–45 分钟，覆盖推/拉/腿）；有氧每周 1–2 次低强度即可。",
                    strengthExercises(weightKg, 0)
            );
        }

        if (overTarget > 0) {
            int extraBurn = Math.min(overTarget, MAX_GAIN_EXTRA_BURN);
            return new ConsultModeAdvice(
                    GoalType.GAIN, title, true, target, intakeGap, overTarget, extraBurn,
                    energySentence + "比增肌目标（" + target + " kcal）高 " + overTarget
                            + " kcal；力量训练照常，另加约 " + extraBurn
                            + " kcal 的低强度有氧，避免热量盈余过大。",
                    "每周 3–4 次力量训练（每次 30–45 分钟，覆盖推/拉/腿）；有氧每周 1–2 次低强度即可。",
                    strengthExercises(weightKg, extraBurn)
            );
        }

        return new ConsultModeAdvice(
                GoalType.GAIN, title, true, target, intakeGap, overTarget, 0,
                energySentence + "离增肌目标（" + target + " kcal）还差 " + intakeGap
                        + " kcal，优先增加优质碳水和蛋白质；训练以力量为主，避免过量有氧。",
                "每周 3–4 次力量训练（每次 30–45 分钟，覆盖推/拉/腿）；有氧每周 1–2 次低强度即可。",
                strengthExercises(weightKg, 0)
        );
    }

    private ConsultModeAdvice unavailableMode(
            GoalType mode,
            String title,
            Integer target,
            String summary
    ) {
        return new ConsultModeAdvice(
                mode, title, false, target, null, null, null, summary, null, List.of()
        );
    }

    private List<ExerciseRecommendation> strengthExercises(BigDecimal weightKg, int extraBurn) {
        List<ExerciseRecommendation> exercises = new ArrayList<>();
        exercises.add(withFixedDuration(FULL_BODY_STRENGTH, 35, weightKg));
        exercises.add(withFixedDuration(SQUAT_PUSHUP, 20, weightKg));
        exercises.add(withFixedDuration(BRISK_WALK, 10, weightKg));
        if (extraBurn > 0) {
            exercises.add(withBurnTarget(JOGGING, extraBurn, weightKg));
        }
        return List.copyOf(exercises);
    }

    private List<ExerciseRecommendation> burnTargetExercises(
            List<ExerciseDefinition> definitions,
            int burnTarget,
            BigDecimal weightKg
    ) {
        return definitions.stream()
                .map(definition -> withBurnTarget(definition, burnTarget, weightKg))
                .toList();
    }

    private ExerciseRecommendation withBurnTarget(
            ExerciseDefinition definition,
            int burnTarget,
            BigDecimal weightKg
    ) {
        int minutes = durationForBurn(definition, burnTarget, weightKg);
        return recommendation(definition, minutes, weightKg);
    }

    private ExerciseRecommendation withFixedDuration(
            ExerciseDefinition definition,
            int minutes,
            BigDecimal weightKg
    ) {
        return recommendation(definition, minutes, weightKg);
    }

    private ExerciseRecommendation recommendation(
            ExerciseDefinition definition,
            int minutes,
            BigDecimal weightKg
    ) {
        return new ExerciseRecommendation(
                definition.name(),
                definition.kind(),
                definition.intensity(),
                minutes,
                estimatedBurn(definition, minutes, weightKg),
                definition.frequency(),
                definition.description()
        );
    }

    private int durationForBurn(ExerciseDefinition definition, int burnTarget, BigDecimal weightKg) {
        double weight = safeWeight(weightKg);
        double rawMinutes = burnTarget / (definition.met() * weight) * 60.0;
        int rounded = (int) Math.round(rawMinutes / 5.0) * 5;
        return Math.max(10, Math.min(90, rounded));
    }

    private int estimatedBurn(ExerciseDefinition definition, int minutes, BigDecimal weightKg) {
        double weight = safeWeight(weightKg);
        return (int) Math.round(definition.met() * weight * minutes / 60.0);
    }

    private double safeWeight(BigDecimal weightKg) {
        if (weightKg == null || weightKg.compareTo(BigDecimal.ZERO) <= 0) {
            return 60.0;
        }
        return weightKg.doubleValue();
    }

    private BigDecimal sumCalories(List<DietRecord> records) {
        return records.stream()
                .map(DietRecord::getCalories)
                .filter(Objects::nonNull)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(1, RoundingMode.HALF_UP);
    }

    private String energySentence(BigDecimal intake, BigDecimal bmr, BigDecimal intakeMinusBmr) {
        return "今日摄入 " + formatKcal(intake) + " kcal，基础代谢（BMR）" + formatKcal(bmr)
                + " kcal，摄入 − 基础代谢 = " + formatKcal(intakeMinusBmr) + " kcal。";
    }

    private String formatKcal(BigDecimal value) {
        return value.setScale(0, RoundingMode.HALF_UP).toPlainString();
    }

    private String title(GoalType mode) {
        return switch (mode) {
            case MAINTAIN -> "维持身材";
            case LOSE -> "减肥";
            case GAIN -> "增肌";
        };
    }

    private record ExerciseDefinition(
            String name,
            ExerciseKind kind,
            ExerciseIntensity intensity,
            double met,
            String frequency,
            String description
    ) {
    }
}
