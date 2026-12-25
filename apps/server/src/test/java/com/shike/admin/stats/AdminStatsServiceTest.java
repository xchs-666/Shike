package com.shike.admin.stats;

import com.shike.admin.dto.BucketCountRow;
import com.shike.admin.dto.SegmentItem;
import com.shike.admin.dto.SegmentsData;
import com.shike.admin.dto.StatsOverview;
import com.shike.admin.dto.StatusCountRow;
import com.shike.admin.dto.TrendRow;
import com.shike.admin.dto.TrendsData;
import com.shike.user.OnlinePresenceService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.time.LocalDate;
import java.time.Period;
import java.time.ZoneId;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AdminStatsServiceTest {

    private static final ZoneId APP_ZONE = ZoneId.of("Asia/Shanghai");

    @Mock
    private AdminStatsMapper adminStatsMapper;

    @Mock
    private OnlinePresenceService onlinePresenceService;

    private AdminStatsService service;

    @BeforeEach
    void setUp() {
        service = new AdminStatsService(adminStatsMapper, onlinePresenceService);
    }

    @Test
    void overviewCombinesCountersAndOnlineNow() {
        LocalDate today = LocalDate.now(APP_ZONE);
        when(adminStatsMapper.countUsers()).thenReturn(128L);
        when(adminStatsMapper.countNewUsers(today)).thenReturn(3L);
        when(adminStatsMapper.countActiveUsers(today)).thenReturn(42L);
        when(adminStatsMapper.countTotalRecords()).thenReturn(1024L);
        when(adminStatsMapper.countSuccessfulConsult()).thenReturn(96L);
        when(adminStatsMapper.countRecognitionByDate(today)).thenReturn(12L);
        when(adminStatsMapper.countConsultByDate(today)).thenReturn(5L);
        when(adminStatsMapper.countPendingFeedback()).thenReturn(2L);
        when(onlinePresenceService.onlineUsers()).thenReturn(List.of(
                new OnlinePresenceService.OnlineUser(1L, Instant.now()),
                new OnlinePresenceService.OnlineUser(2L, Instant.now())
        ));

        StatsOverview overview = service.overview();

        assertEquals(128, overview.totalUsers());
        assertEquals(3, overview.newToday());
        assertEquals(42, overview.activeToday());
        assertEquals(2, overview.onlineNow());
        assertEquals(1024, overview.totalRecords());
        assertEquals(96, overview.totalConsult());
        assertEquals(12, overview.recognitionToday());
        assertEquals(5, overview.consultToday());
        assertEquals(2, overview.pendingFeedback());
    }

    @Test
    void trendsFillMissingDatesWithZeroAndKeepDaysConsecutive() {
        LocalDate today = LocalDate.now(APP_ZONE);
        LocalDate first = today.minusDays(6);
        TrendRow row = new TrendRow();
        row.setDate(today);
        row.setCount(5L);
        when(adminStatsMapper.registrationTrend(any(), any())).thenReturn(List.of(row));
        when(adminStatsMapper.activeUsersTrend(any(), any())).thenReturn(List.of());
        when(adminStatsMapper.recordsTrend(any(), any())).thenReturn(List.of());
        when(adminStatsMapper.recognitionTrend(any(), any())).thenReturn(List.of());
        when(adminStatsMapper.consultTrend(any(), any())).thenReturn(List.of());

        TrendsData data = service.trends(7);

        assertEquals(7, data.registration().size());
        for (int i = 0; i < 7; i++) {
            assertEquals(first.plusDays(i).toString(), data.registration().get(i).date());
        }
        assertEquals(0L, data.registration().get(0).count());
        assertEquals(5L, data.registration().get(6).count());

        assertEquals(7, data.activeUsers().size());
        assertEquals(0L, data.activeUsers().get(0).count());
        assertEquals(7, data.records().size());
        assertEquals(7, data.recognition().size());
        assertEquals(7, data.consult().size());
    }

    @Test
    void trendsClampDaysToOneToNinetyRange() {
        when(adminStatsMapper.registrationTrend(any(), any())).thenReturn(List.of());
        when(adminStatsMapper.activeUsersTrend(any(), any())).thenReturn(List.of());
        when(adminStatsMapper.recordsTrend(any(), any())).thenReturn(List.of());
        when(adminStatsMapper.recognitionTrend(any(), any())).thenReturn(List.of());
        when(adminStatsMapper.consultTrend(any(), any())).thenReturn(List.of());

        assertEquals(1, service.trends(0).registration().size());
        assertEquals(90, service.trends(365).registration().size());
        assertEquals(30, service.trends(30).registration().size());
    }

    @Test
    void segmentsFillMissingBucketsWithZero() {
        when(adminStatsMapper.countGender()).thenReturn(List.of(bucketRow(1, 60)));
        when(adminStatsMapper.countGoal()).thenReturn(List.of(bucketRow(2, 70)));
        when(adminStatsMapper.countFeedbackStatus()).thenReturn(List.of(statusRow("PENDING", 2)));
        when(adminStatsMapper.selectBirthDates()).thenReturn(List.of(LocalDate.of(2004, 1, 1)));

        SegmentsData data = service.segments();

        assertEquals(List.of("男", "女", "未知"), names(data.gender()));
        assertEquals(60L, value(data.gender(), "男"));
        assertEquals(0L, value(data.gender(), "女"));
        assertEquals(0L, value(data.gender(), "未知"));

        assertEquals(List.of("减重", "维持", "增重"), names(data.goal()));
        assertEquals(0L, value(data.goal(), "减重"));
        assertEquals(70L, value(data.goal(), "维持"));
        assertEquals(0L, value(data.goal(), "增重"));

        assertEquals(List.of("待处理", "处理中", "已解决", "已关闭"), names(data.feedbackStatus()));
        assertEquals(2L, value(data.feedbackStatus(), "待处理"));
        assertEquals(0L, value(data.feedbackStatus(), "已关闭"));

        assertEquals(List.of("18 岁以下", "18-22 岁", "23-30 岁", "30 岁以上"), names(data.age()));
        String expectedBucket = expectedAgeBucket(LocalDate.of(2004, 1, 1));
        assertEquals(1L, value(data.age(), expectedBucket));
        assertEquals(1L, data.age().stream().mapToLong(SegmentItem::value).sum());
    }

    private static BucketCountRow bucketRow(int bucket, long count) {
        BucketCountRow row = new BucketCountRow();
        row.setBucket(bucket);
        row.setCount(count);
        return row;
    }

    private static StatusCountRow statusRow(String status, long count) {
        StatusCountRow row = new StatusCountRow();
        row.setStatus(status);
        row.setCount(count);
        return row;
    }

    private static List<String> names(List<SegmentItem> items) {
        return items.stream().map(SegmentItem::name).toList();
    }

    private static long value(List<SegmentItem> items, String name) {
        return items.stream()
                .filter(item -> item.name().equals(name))
                .mapToLong(SegmentItem::value)
                .findFirst()
                .orElseThrow();
    }

    private static String expectedAgeBucket(LocalDate birthDate) {
        int age = Period.between(birthDate, LocalDate.now(APP_ZONE)).getYears();
        if (age < 18) {
            return "18 岁以下";
        }
        if (age <= 22) {
            return "18-22 岁";
        }
        if (age <= 30) {
            return "23-30 岁";
        }
        return "30 岁以上";
    }
}
