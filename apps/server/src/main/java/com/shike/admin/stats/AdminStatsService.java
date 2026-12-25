package com.shike.admin.stats;

import com.shike.admin.dto.BucketCountRow;
import com.shike.admin.dto.SegmentItem;
import com.shike.admin.dto.SegmentsData;
import com.shike.admin.dto.StatsOverview;
import com.shike.admin.dto.StatusCountRow;
import com.shike.admin.dto.TrendPoint;
import com.shike.admin.dto.TrendRow;
import com.shike.admin.dto.TrendsData;
import com.shike.user.OnlinePresenceService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.Period;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class AdminStatsService {

    private static final ZoneId APP_ZONE = ZoneId.of("Asia/Shanghai");

    private final AdminStatsMapper adminStatsMapper;
    private final OnlinePresenceService onlinePresenceService;

    public StatsOverview overview() {
        LocalDate today = LocalDate.now(APP_ZONE);
        return new StatsOverview(
                value(adminStatsMapper.countUsers()),
                value(adminStatsMapper.countNewUsers(today)),
                value(adminStatsMapper.countActiveUsers(today)),
                onlinePresenceService.onlineUsers().size(),
                value(adminStatsMapper.countTotalRecords()),
                value(adminStatsMapper.countSuccessfulConsult()),
                value(adminStatsMapper.countRecognitionByDate(today)),
                value(adminStatsMapper.countConsultByDate(today)),
                value(adminStatsMapper.countPendingFeedback())
        );
    }

    public TrendsData trends(int days) {
        int safeDays = Math.max(1, Math.min(90, days));
        LocalDate end = LocalDate.now(APP_ZONE);
        LocalDate start = end.minusDays(safeDays - 1L);
        LocalDate endExclusive = end.plusDays(1);
        return new TrendsData(
                fill(start, end, adminStatsMapper.registrationTrend(start, endExclusive)),
                fill(start, end, adminStatsMapper.activeUsersTrend(start, endExclusive)),
                fill(start, end, adminStatsMapper.recordsTrend(start, endExclusive)),
                fill(start, end, adminStatsMapper.recognitionTrend(start, endExclusive)),
                fill(start, end, adminStatsMapper.consultTrend(start, endExclusive))
        );
    }

    public SegmentsData segments() {
        Map<Integer, Long> genderCounts = bucketMap(adminStatsMapper.countGender());
        List<SegmentItem> gender = List.of(
                new SegmentItem("男", get(genderCounts, 1)),
                new SegmentItem("女", get(genderCounts, 2)),
                new SegmentItem("未知", get(genderCounts, 0))
        );

        List<SegmentItem> age = ageSegments(adminStatsMapper.selectBirthDates());

        Map<Integer, Long> goalCounts = bucketMap(adminStatsMapper.countGoal());
        List<SegmentItem> goal = List.of(
                new SegmentItem("减重", get(goalCounts, 1)),
                new SegmentItem("维持", get(goalCounts, 2)),
                new SegmentItem("增重", get(goalCounts, 3))
        );

        Map<String, Long> feedbackCounts = statusMap(adminStatsMapper.countFeedbackStatus());
        List<SegmentItem> feedbackStatus = List.of(
                new SegmentItem("待处理", get(feedbackCounts, "PENDING")),
                new SegmentItem("处理中", get(feedbackCounts, "PROCESSING")),
                new SegmentItem("已解决", get(feedbackCounts, "RESOLVED")),
                new SegmentItem("已关闭", get(feedbackCounts, "CLOSED"))
        );

        return new SegmentsData(gender, age, goal, feedbackStatus);
    }

    private List<TrendPoint> fill(LocalDate start, LocalDate end, List<TrendRow> rows) {
        Map<LocalDate, Long> counts = new HashMap<>();
        if (rows != null) {
            for (TrendRow row : rows) {
                if (row != null && row.getDate() != null) {
                    counts.put(row.getDate(), value(row.getCount()));
                }
            }
        }
        List<TrendPoint> points = new ArrayList<>();
        for (LocalDate date = start; !date.isAfter(end); date = date.plusDays(1)) {
            points.add(new TrendPoint(date.toString(), counts.getOrDefault(date, 0L)));
        }
        return points;
    }

    private List<SegmentItem> ageSegments(List<LocalDate> birthDates) {
        long under18 = 0;
        long from18To22 = 0;
        long from23To30 = 0;
        long over30 = 0;
        LocalDate today = LocalDate.now(APP_ZONE);
        if (birthDates != null) {
            for (LocalDate birthDate : birthDates) {
                if (birthDate == null) {
                    continue;
                }
                int age = Period.between(birthDate, today).getYears();
                if (age < 18) {
                    under18++;
                } else if (age <= 22) {
                    from18To22++;
                } else if (age <= 30) {
                    from23To30++;
                } else {
                    over30++;
                }
            }
        }
        return List.of(
                new SegmentItem("18 岁以下", under18),
                new SegmentItem("18-22 岁", from18To22),
                new SegmentItem("23-30 岁", from23To30),
                new SegmentItem("30 岁以上", over30)
        );
    }

    private static Map<Integer, Long> bucketMap(List<BucketCountRow> rows) {
        Map<Integer, Long> result = new HashMap<>();
        if (rows != null) {
            for (BucketCountRow row : rows) {
                if (row != null && row.getBucket() != null) {
                    result.put(row.getBucket(), value(row.getCount()));
                }
            }
        }
        return result;
    }

    private static Map<String, Long> statusMap(List<StatusCountRow> rows) {
        Map<String, Long> result = new HashMap<>();
        if (rows != null) {
            for (StatusCountRow row : rows) {
                if (row != null && row.getStatus() != null) {
                    result.put(row.getStatus(), value(row.getCount()));
                }
            }
        }
        return result;
    }

    private static long get(Map<Integer, Long> counts, int bucket) {
        return counts.getOrDefault(bucket, 0L);
    }

    private static long get(Map<String, Long> counts, String status) {
        return counts.getOrDefault(status, 0L);
    }

    private static long value(Long number) {
        return number == null ? 0L : number;
    }
}
