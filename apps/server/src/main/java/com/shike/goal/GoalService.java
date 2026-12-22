package com.shike.goal;

import com.shike.analysis.EnergyCalculator;
import com.shike.analysis.EnergyResult;
import com.shike.goal.dto.GoalData;
import com.shike.goal.dto.NutritionTargets;
import com.shike.profile.ProfileService;
import com.shike.profile.dto.ProfileData;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class GoalService {

    private final ProfileService profileService;
    private final EnergyCalculator energyCalculator;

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

        return new GoalData(
                TargetMode.AUTO,
                recommended,
                recommended,
                energy.bmr(),
                energy.tdee(),
                energy.profileComplete(),
                energy.calorieFloorApplied()
        );
    }
}
