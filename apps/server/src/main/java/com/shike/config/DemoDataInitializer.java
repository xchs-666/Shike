package com.shike.config;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.shike.food.FoodLibrary;
import com.shike.food.FoodLibraryMapper;
import com.shike.profile.UserProfile;
import com.shike.profile.UserProfileMapper;
import com.shike.record.DietRecord;
import com.shike.record.DietRecordMapper;
import com.shike.user.AppUser;
import com.shike.user.AppUserMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.util.UUID;

@Slf4j
@Component
@Profile("dev")
@RequiredArgsConstructor
public class DemoDataInitializer implements CommandLineRunner {

    private static final ZoneId APP_ZONE = ZoneId.of("Asia/Shanghai");

    private final AppUserMapper appUserMapper;
    private final FoodLibraryMapper foodLibraryMapper;
    private final DietRecordMapper dietRecordMapper;
    private final UserProfileMapper userProfileMapper;
    private final PasswordEncoder passwordEncoder;

    @Override
    @Transactional
    public void run(String... args) {
        LocalDateTime now = LocalDateTime.now(ZoneOffset.UTC);

        AppUser demo = appUserMapper.selectOne(
                Wrappers.lambdaQuery(AppUser.class).eq(AppUser::getUsername, "demo")
        );
        if (demo == null) {
            demo = new AppUser();
            demo.setUsername("demo");
            demo.setPasswordHash(passwordEncoder.encode("ShikeDemo#2026"));
            demo.setNickname("演示用户");
            demo.setStatus(1);
            demo.setRole("USER");
            demo.setCreatedAt(now);
            demo.setUpdatedAt(now);
            appUserMapper.insert(demo);
            log.info("Created dev demo user: demo");
        }

        AppUser admin = appUserMapper.selectOne(
                Wrappers.lambdaQuery(AppUser.class).eq(AppUser::getUsername, "admin")
        );
        if (admin == null) {
            admin = new AppUser();
            admin.setUsername("admin");
            admin.setPasswordHash(passwordEncoder.encode("ShikeAdmin#2026"));
            admin.setNickname("系统管理员");
            admin.setStatus(1);
            admin.setRole("ADMIN");
            admin.setCreatedAt(now);
            admin.setUpdatedAt(now);
            appUserMapper.insert(admin);
            log.info("Created dev admin user: admin");
        }

        if (userProfileMapper.selectById(demo.getId()) == null) {
            UserProfile profile = new UserProfile();
            profile.setUserId(demo.getId());
            profile.setGender(1);
            profile.setBirthDate(LocalDate.of(2004, 1, 1));
            profile.setHeightCm(new BigDecimal("175.0"));
            profile.setWeightKg(new BigDecimal("65.0"));
            profile.setActivityLevel(2);
            profile.setGoalType(2);
            profile.setCreatedAt(now);
            profile.setUpdatedAt(now);
            userProfileMapper.insert(profile);
            log.info("Created dev demo profile for demo");
        }

        FoodLibrary food = foodLibraryMapper.selectList(
                        Wrappers.lambdaQuery(FoodLibrary.class)
                                .eq(FoodLibrary::getName, "口水鸡")
                                .eq(FoodLibrary::getSource, "BAIDU")
                ).stream()
                .findFirst()
                .orElse(null);
        if (food == null) {
            food = new FoodLibrary();
            food.setName("口水鸡");
            food.setCategory("川菜");
            food.setCaloriePer100g(new BigDecimal("160"));
            food.setSource("BAIDU");
            food.setSourceRef("docs/v0.1/evidence/baidu_probe_20261218_195404.json");
            food.setVerified(0);
            food.setIsPublic(1);
            food.setCreatedAt(now);
            food.setUpdatedAt(now);
            foodLibraryMapper.insert(food);
        }

        LocalDate today = LocalDate.now(APP_ZONE);
        Long existing = dietRecordMapper.selectCount(
                Wrappers.lambdaQuery(DietRecord.class)
                        .eq(DietRecord::getUserId, demo.getId())
                        .eq(DietRecord::getRecordedDate, today)
        );
        if (existing == null || existing == 0) {
            LocalDateTime recordedAt = ZonedDateTime.of(today, LocalTime.NOON, APP_ZONE)
                    .withZoneSameInstant(ZoneOffset.UTC)
                    .toLocalDateTime();

            DietRecord record = new DietRecord();
            record.setUserId(demo.getId());
            record.setFoodId(food.getId());
            record.setClientRequestId(
                    UUID.nameUUIDFromBytes(("demo-" + today).getBytes(StandardCharsets.UTF_8)).toString()
            );
            record.setFoodName("口水鸡");
            record.setGrams(new BigDecimal("200"));
            record.setMealType("LUNCH");
            record.setRecordedAt(recordedAt);
            record.setRecordedDate(today);
            record.setCaloriePer100g(new BigDecimal("160"));
            record.setCalories(new BigDecimal("320.00"));
            record.setCreatedAt(now);
            record.setUpdatedAt(now);
            dietRecordMapper.insert(record);
            log.info("Created dev demo record for {}", today);
        }
    }
}
