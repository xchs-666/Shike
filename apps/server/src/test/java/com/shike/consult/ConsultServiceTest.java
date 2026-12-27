package com.shike.consult;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.shike.analysis.EnergyCalculator;
import com.shike.analysis.EnergyResult;
import com.shike.admin.config.SystemConfigService;
import com.shike.common.api.ErrorCode;
import com.shike.common.exception.ApiException;
import com.shike.consult.dto.ConsultData;
import com.shike.consult.dto.ConsultHistoryData;
import com.shike.consult.dto.ConsultItem;
import com.shike.consult.dto.ConsultQuotaData;
import com.shike.consult.dto.ConsultRequest;
import com.shike.goal.UserGoal;
import com.shike.goal.UserGoalMapper;
import com.shike.profile.Gender;
import com.shike.profile.GoalType;
import com.shike.profile.ProfileService;
import com.shike.profile.dto.ProfileData;
import com.shike.record.DietRecord;
import com.shike.record.DietRecordMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ConsultServiceTest {

    private static final Long USER_ID = 1L;
    private static final LocalDate TODAY = LocalDate.of(2026, 12, 25);
    private static final String KEY = "consult:user:1:20261225";

    @Mock
    private ProfileService profileService;

    @Mock
    private EnergyCalculator energyCalculator;

    @Mock
    private UserGoalMapper userGoalMapper;

    @Mock
    private DietRecordMapper dietRecordMapper;

    @Mock
    private LlmClient llmClient;

    @Mock
    private StringRedisTemplate redisTemplate;

    @Mock
    private ValueOperations<String, String> valueOperations;

    @Mock
    private ConsultLogMapper consultLogMapper;

    @Mock
    private SystemConfigService systemConfigService;

    private LlmProperties properties;
    private ObjectMapper objectMapper;
    private ConsultService service;

    @BeforeEach
    void setUp() {
        properties = new LlmProperties();
        properties.setPromptVersion("test-v1");
        objectMapper = new ObjectMapper()
                .registerModule(new JavaTimeModule())
                .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
        service = new ConsultService(
                profileService,
                energyCalculator,
                userGoalMapper,
                dietRecordMapper,
                llmClient,
                properties,
                systemConfigService,
                redisTemplate,
                objectMapper,
                consultLogMapper
        );
        lenient().when(systemConfigService.getInt("consult.user-daily-limit", 10)).thenReturn(10);
    }

    @Test
    void noRecordsReturnsGuidanceWithoutCallingLlmOrConsumingQuota() {
        when(dietRecordMapper.selectList(any())).thenReturn(List.of());
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.get(KEY)).thenReturn("2");

        ConsultData data = service.chat(USER_ID, new ConsultRequest("晚饭怎么吃？"), TODAY);

        assertEquals("今天还没有饮食记录，先记录一餐，我才能结合真实数据回答。", data.answer());
        assertEquals(TODAY, data.date());
        assertEquals(8, data.remainingQuota());
        assertNull(data.model());
        verify(valueOperations, never()).increment(anyString());
        verifyNoInteractions(llmClient);
        verify(consultLogMapper, never()).insert(any(ConsultLog.class));
    }

    @Test
    void successfulQuestionBuildsContextSavesLogAndConsumesQuota() {
        stubSummaryInputs();
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.increment(KEY)).thenReturn(1L);
        when(llmClient.chat(anyString(), eq("晚餐怎么搭配？")))
                .thenReturn(new LlmResult("先说明结论，再调整晚餐。", "deepseek-chat", 180, 90));

        ConsultData data = service.chat(USER_ID, new ConsultRequest("  晚餐怎么搭配？  "), TODAY);

        assertEquals("先说明结论，再调整晚餐。", data.answer());
        assertEquals(9, data.remainingQuota());
        assertEquals("deepseek-chat", data.model());
        verify(redisTemplate).expire(eq(KEY), eq(Duration.ofHours(26)));

        ArgumentCaptor<String> systemPrompt = ArgumentCaptor.forClass(String.class);
        verify(llmClient).chat(systemPrompt.capture(), eq("晚餐怎么搭配？"));
        assertTrue(systemPrompt.getValue().contains("番茄炒蛋"));
        assertTrue(systemPrompt.getValue().contains("\"hasMissingMacros\":true"));
        assertTrue(systemPrompt.getValue().contains("\"targets\""));
        assertTrue(systemPrompt.getValue().contains("\"time\":\"12:10\""));

        ArgumentCaptor<ConsultLog> logCaptor = ArgumentCaptor.forClass(ConsultLog.class);
        verify(consultLogMapper).insert(logCaptor.capture());
        ConsultLog saved = logCaptor.getValue();
        assertEquals("SUCCESS", saved.getStatus());
        assertEquals("晚餐怎么搭配？", saved.getQuestion());
        assertEquals("先说明结论，再调整晚餐。", saved.getAnswer());
        assertEquals("deepseek-chat", saved.getModel());
        assertEquals(180, saved.getPromptTokens());
        assertEquals(90, saved.getCompletionTokens());
        assertEquals("test-v1", saved.getPromptVersion());
        assertTrue(saved.getContextJson().contains("番茄炒蛋"));
        assertTrue(saved.getContextJson().contains("\"hasMissingMacros\":true"));
    }

    @Test
    void manualNutritionTargetsAreInjectedIntoPrompt() {
        stubSummaryInputs();
        UserGoal goal = new UserGoal();
        goal.setUserId(USER_ID);
        goal.setTargetMode("MANUAL");
        goal.setDailyCalorieTarget(1800);
        goal.setProteinTarget(new BigDecimal("100.0"));
        goal.setCarbsTarget(new BigDecimal("220.0"));
        goal.setFatTarget(new BigDecimal("60.0"));
        when(userGoalMapper.selectById(USER_ID)).thenReturn(goal);
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.increment(KEY)).thenReturn(1L);
        when(llmClient.chat(anyString(), eq("按我的目标吃够了吗？")))
                .thenReturn(new LlmResult("还差一些。", "deepseek-chat", 100, 50));

        service.chat(USER_ID, new ConsultRequest("按我的目标吃够了吗？"), TODAY);

        ArgumentCaptor<String> systemPrompt = ArgumentCaptor.forClass(String.class);
        verify(llmClient).chat(systemPrompt.capture(), eq("按我的目标吃够了吗？"));
        assertTrue(systemPrompt.getValue().contains("\"calories\":1800"));
        assertTrue(systemPrompt.getValue().contains("\"protein\":100.0"));
    }

    @Test
    void nutritionGapsWithoutRecordsReturnsGuidanceWithoutCallingLlmOrConsumingQuota() {
        when(dietRecordMapper.selectList(any())).thenReturn(List.of());
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.get(KEY)).thenReturn("2");

        ConsultData data = service.nutritionGaps(USER_ID, false, TODAY);

        assertTrue(data.answer().contains("营养缺口"));
        assertEquals(8, data.remainingQuota());
        assertNull(data.model());
        verify(valueOperations, never()).increment(anyString());
        verifyNoInteractions(llmClient);
        verify(consultLogMapper, never()).insert(any(ConsultLog.class));
    }

    @Test
    void nutritionGapsSkillUsesGuidePromptConsumesQuotaAndSavesLog() {
        stubSummaryInputs();
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.increment(KEY)).thenReturn(1L);
        when(llmClient.chat(anyString(), anyString()))
                .thenReturn(new LlmResult("可能不足的蛋白质 → 草鱼、鸡腿、豆腐。", "deepseek-chat", 220, 120));

        ConsultData data = service.nutritionGaps(USER_ID, false, TODAY);

        assertEquals("可能不足的蛋白质 → 草鱼、鸡腿、豆腐。", data.answer());
        assertEquals(9, data.remainingQuota());
        assertEquals("deepseek-chat", data.model());

        ArgumentCaptor<String> systemPrompt = ArgumentCaptor.forClass(String.class);
        ArgumentCaptor<String> question = ArgumentCaptor.forClass(String.class);
        verify(llmClient).chat(systemPrompt.capture(), question.capture());
        assertTrue(systemPrompt.getValue().contains("中国居民膳食指南（2022）"));
        assertTrue(systemPrompt.getValue().contains("营养缺口"));
        assertTrue(systemPrompt.getValue().contains("具体食物"));
        assertTrue(systemPrompt.getValue().contains("番茄炒蛋"));
        assertTrue(systemPrompt.getValue().contains("\"hasMissingMacros\":true"));
        assertTrue(question.getValue().contains("膳食指南"));

        ArgumentCaptor<ConsultLog> logCaptor = ArgumentCaptor.forClass(ConsultLog.class);
        verify(consultLogMapper).insert(logCaptor.capture());
        ConsultLog saved = logCaptor.getValue();
        assertEquals("SUCCESS", saved.getStatus());
        assertTrue(saved.getQuestion().contains("膳食指南"));
        assertTrue(saved.getAnswer().contains("草鱼"));
        assertTrue(saved.getContextJson().contains("番茄炒蛋"));
    }

    @Test
    void adminNutritionGapsSkillDoesNotConsumeQuota() {
        stubSummaryInputs();
        when(llmClient.chat(anyString(), anyString()))
                .thenReturn(new LlmResult("管理员建议。", "deepseek-chat", 100, 30));

        ConsultData data = service.nutritionGaps(USER_ID, true, TODAY);

        assertEquals(-1, data.remainingQuota());
        assertEquals("管理员建议。", data.answer());
        verifyNoInteractions(redisTemplate);
    }

    @Test
    void llmFailureRefundsQuotaAndSavesFailedLog() {
        stubSummaryInputs();
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.increment(KEY)).thenReturn(1L);
        when(llmClient.chat(anyString(), anyString())).thenThrow(new LlmException("upstream down"));

        ApiException exception = assertThrows(
                ApiException.class,
                () -> service.chat(USER_ID, new ConsultRequest("晚餐怎么搭配？"), TODAY)
        );

        assertEquals(ErrorCode.AI_UNAVAILABLE, exception.getErrorCode());
        verify(valueOperations).decrement(KEY);
        ArgumentCaptor<ConsultLog> logCaptor = ArgumentCaptor.forClass(ConsultLog.class);
        verify(consultLogMapper).insert(logCaptor.capture());
        assertEquals("FAILED", logCaptor.getValue().getStatus());
        assertNull(logCaptor.getValue().getAnswer());
        assertTrue(logCaptor.getValue().getErrorMessage().contains("upstream down"));
    }

    @Test
    void rejectsWhenDailyLimitAlreadyExhausted() {
        stubSummaryInputs();
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.increment(KEY)).thenReturn(11L);

        ApiException exception = assertThrows(
                ApiException.class,
                () -> service.chat(USER_ID, new ConsultRequest("还能吃夜宵吗？"), TODAY)
        );

        assertEquals(ErrorCode.CONSULT_LIMIT_EXCEEDED, exception.getErrorCode());
        verify(valueOperations).decrement(KEY);
        verifyNoInteractions(llmClient);
        verify(consultLogMapper, never()).insert(any(ConsultLog.class));
    }

    @Test
    void quotaReportsUsedAndRemainingCounts() {
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.get(KEY)).thenReturn("3");

        ConsultQuotaData data = service.quota(USER_ID, TODAY);

        assertEquals(TODAY, data.date());
        assertEquals(10, data.limit());
        assertEquals(3, data.used());
        assertEquals(7, data.remaining());
        assertEquals(false, data.unlimited());
    }

    @Test
    void adminChatDoesNotConsumeQuota() {
        stubSummaryInputs();
        when(llmClient.chat(anyString(), eq("管理员问一句")))
                .thenReturn(new LlmResult("管理员回答", "deepseek-chat", 100, 50));

        ConsultData data = service.chat(USER_ID, true, new ConsultRequest("管理员问一句"), TODAY);

        assertEquals(-1, data.remainingQuota());
        assertEquals("管理员回答", data.answer());
        verifyNoInteractions(redisTemplate);
    }

    @Test
    void adminQuotaIsUnlimited() {
        ConsultQuotaData data = service.quota(USER_ID, true, TODAY);

        assertEquals(-1, data.remaining());
        assertEquals(true, data.unlimited());
        verifyNoInteractions(redisTemplate);
    }

    @Test
    void historyMapsLogRowsToContractShape() {
        ConsultLog log = new ConsultLog();
        log.setId(7L);
        log.setQuestion("今天怎么样？");
        log.setAnswer("回答");
        log.setStatus("SUCCESS");
        log.setCreatedAt(LocalDateTime.of(2026, 12, 25, 4, 0));
        Page<ConsultLog> page = new Page<>(1, 20);
        page.setRecords(List.of(log));
        page.setTotal(1);
        when(consultLogMapper.selectPage(any(Page.class), any())).thenReturn(page);

        ConsultHistoryData history = service.history(USER_ID, 1, 20);

        assertEquals(1, history.total());
        assertEquals(1, history.items().size());
        ConsultItem item = history.items().get(0);
        assertEquals(7L, item.id());
        assertEquals("今天怎么样？", item.question());
        assertEquals("SUCCESS", item.status());
        assertEquals("2026-12-25T12:00+08:00", item.createdAt().toString());
    }

    private void stubSummaryInputs() {
        ProfileData profile = new ProfileData(
                Gender.MALE,
                LocalDate.of(2004, 1, 1),
                new BigDecimal("175.0"),
                new BigDecimal("65.0"),
                2,
                GoalType.MAINTAIN,
                true
        );
        when(profileService.get(USER_ID)).thenReturn(profile);
        when(energyCalculator.calculate(profile, TODAY)).thenReturn(new EnergyResult(
                new BigDecimal("1688.8"),
                new BigDecimal("2322.1"),
                2322,
                new BigDecimal("116.1"),
                new BigDecimal("290.3"),
                new BigDecimal("77.4"),
                true,
                false
        ));
        DietRecord record = new DietRecord();
        record.setFoodName("番茄炒蛋");
        record.setGrams(new BigDecimal("200"));
        record.setMealType("LUNCH");
        record.setCalories(new BigDecimal("250.0"));
        record.setProteinG(null);
        record.setCarbsG(null);
        record.setFatG(null);
        record.setRecordedDate(TODAY);
        record.setRecordedAt(LocalDateTime.of(TODAY, LocalTime.of(4, 10)));
        when(dietRecordMapper.selectList(any())).thenReturn(List.of(record));
    }
}
