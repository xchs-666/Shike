package com.shike.profile;

import com.shike.common.api.ErrorCode;
import com.shike.common.exception.ApiException;
import com.shike.profile.dto.ProfileData;
import com.shike.profile.dto.ProfileUpsertRequest;
import com.shike.user.AppUser;
import com.shike.user.AppUserMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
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
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProfileServiceTest {

    @Mock
    private UserProfileMapper userProfileMapper;

    @Mock
    private AppUserMapper appUserMapper;

    @InjectMocks
    private ProfileService profileService;

    @Test
    void getReturnsDefaultProfileWhenMissing() {
        when(appUserMapper.selectById(1L)).thenReturn(existingUser());
        when(userProfileMapper.selectById(1L)).thenReturn(null);

        ProfileData data = profileService.get(1L);

        assertEquals(Gender.UNKNOWN, data.gender());
        assertNull(data.birthDate());
        assertNull(data.heightCm());
        assertNull(data.weightKg());
        assertEquals(1, data.activityLevel());
        assertEquals(GoalType.MAINTAIN, data.goalType());
        assertFalse(data.profileComplete());
    }

    @Test
    void getMapsStoredProfileAndCompleteness() {
        when(appUserMapper.selectById(1L)).thenReturn(existingUser());
        UserProfile profile = new UserProfile();
        profile.setUserId(1L);
        profile.setGender(1);
        profile.setBirthDate(LocalDate.of(2004, 9, 1));
        profile.setHeightCm(new BigDecimal("175.0"));
        profile.setWeightKg(new BigDecimal("65.0"));
        profile.setActivityLevel(3);
        profile.setGoalType(1);
        when(userProfileMapper.selectById(1L)).thenReturn(profile);

        ProfileData data = profileService.get(1L);

        assertEquals(Gender.MALE, data.gender());
        assertEquals(LocalDate.of(2004, 9, 1), data.birthDate());
        assertEquals(new BigDecimal("175.0"), data.heightCm());
        assertEquals(new BigDecimal("65.0"), data.weightKg());
        assertEquals(3, data.activityLevel());
        assertEquals(GoalType.LOSE, data.goalType());
        assertTrue(data.profileComplete());
    }

    @Test
    void saveCreatesProfileAndRoundsBodyMeasurements() {
        when(appUserMapper.selectById(1L)).thenReturn(existingUser());
        when(userProfileMapper.selectById(1L)).thenReturn(null);
        ProfileUpsertRequest request = new ProfileUpsertRequest(
                Gender.FEMALE,
                LocalDate.of(2004, 5, 1),
                new BigDecimal("165.55"),
                new BigDecimal("55.24"),
                2,
                GoalType.GAIN
        );

        ProfileData data = profileService.save(1L, request);

        ArgumentCaptor<UserProfile> captor = ArgumentCaptor.forClass(UserProfile.class);
        verify(userProfileMapper).insert(captor.capture());
        verify(userProfileMapper, never()).updateById(any(UserProfile.class));

        UserProfile saved = captor.getValue();
        assertEquals(1L, saved.getUserId());
        assertEquals(2, saved.getGender());
        assertEquals(LocalDate.of(2004, 5, 1), saved.getBirthDate());
        assertEquals(new BigDecimal("165.6"), saved.getHeightCm());
        assertEquals(new BigDecimal("55.2"), saved.getWeightKg());
        assertEquals(2, saved.getActivityLevel());
        assertEquals(3, saved.getGoalType());
        assertNotNull(saved.getCreatedAt());
        assertNotNull(saved.getUpdatedAt());

        assertEquals(new BigDecimal("165.6"), data.heightCm());
        assertEquals(new BigDecimal("55.2"), data.weightKg());
        assertTrue(data.profileComplete());
    }

    @Test
    void saveUpdatesExistingProfileAndClearsBirthDate() {
        when(appUserMapper.selectById(1L)).thenReturn(existingUser());
        UserProfile existing = new UserProfile();
        existing.setUserId(1L);
        existing.setGender(1);
        existing.setBirthDate(LocalDate.of(2004, 9, 1));
        existing.setHeightCm(new BigDecimal("170.0"));
        existing.setWeightKg(new BigDecimal("60.0"));
        existing.setActivityLevel(1);
        existing.setGoalType(2);
        when(userProfileMapper.selectById(1L)).thenReturn(existing);
        ProfileUpsertRequest request = new ProfileUpsertRequest(
                Gender.MALE,
                null,
                new BigDecimal("170"),
                new BigDecimal("60"),
                1,
                GoalType.MAINTAIN
        );

        ProfileData data = profileService.save(1L, request);

        verify(userProfileMapper).updateById(existing);
        verify(userProfileMapper, never()).insert(any(UserProfile.class));
        assertNull(existing.getBirthDate());
        assertEquals(new BigDecimal("170.0"), existing.getHeightCm());
        assertFalse(data.profileComplete());
    }

    @Test
    void rejectsMissingUser() {
        when(appUserMapper.selectById(99L)).thenReturn(null);

        ApiException exception = assertThrows(ApiException.class, () -> profileService.get(99L));

        assertEquals(ErrorCode.NOT_FOUND, exception.getErrorCode());
    }

    private AppUser existingUser() {
        AppUser user = new AppUser();
        user.setId(1L);
        user.setUsername("demo");
        return user;
    }
}
