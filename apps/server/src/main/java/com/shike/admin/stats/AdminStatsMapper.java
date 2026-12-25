package com.shike.admin.stats;

import com.shike.admin.dto.BucketCountRow;
import com.shike.admin.dto.StatusCountRow;
import com.shike.admin.dto.TrendRow;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.time.LocalDate;
import java.util.List;

/**
 * 管理端统计查询。app_user / recognition_log / consult_log 的 created_at 为 UTC 存储，
 * 统计按北京时间日期使用 DATE(created_at + INTERVAL 8 HOUR)；
 * diet_record.recorded_date 本身已是北京时间日期，可直接使用。
 */
@Mapper
public interface AdminStatsMapper {

    @Select("SELECT COUNT(*) FROM app_user")
    Long countUsers();

    @Select("SELECT COUNT(*) FROM app_user WHERE DATE(created_at + INTERVAL 8 HOUR) = #{date}")
    Long countNewUsers(@Param("date") LocalDate date);

    @Select("SELECT COUNT(DISTINCT user_id) FROM diet_record WHERE recorded_date = #{date}")
    Long countActiveUsers(@Param("date") LocalDate date);

    @Select("SELECT COUNT(*) FROM diet_record")
    Long countTotalRecords();

    @Select("SELECT COUNT(*) FROM consult_log WHERE status = 'SUCCESS'")
    Long countSuccessfulConsult();

    @Select("""
            SELECT COUNT(*) FROM recognition_log
            WHERE status = 'SUCCESS' AND DATE(created_at + INTERVAL 8 HOUR) = #{date}
            """)
    Long countRecognitionByDate(@Param("date") LocalDate date);

    @Select("""
            SELECT COUNT(*) FROM consult_log
            WHERE status = 'SUCCESS' AND DATE(created_at + INTERVAL 8 HOUR) = #{date}
            """)
    Long countConsultByDate(@Param("date") LocalDate date);

    @Select("SELECT COUNT(*) FROM user_feedback WHERE status = 'PENDING'")
    Long countPendingFeedback();

    @Select("""
            SELECT DATE(created_at + INTERVAL 8 HOUR) AS `date`, COUNT(*) AS `count`
            FROM app_user
            WHERE DATE(created_at + INTERVAL 8 HOUR) >= #{start}
              AND DATE(created_at + INTERVAL 8 HOUR) < #{endExclusive}
            GROUP BY DATE(created_at + INTERVAL 8 HOUR)
            ORDER BY 1
            """)
    List<TrendRow> registrationTrend(@Param("start") LocalDate start,
                                     @Param("endExclusive") LocalDate endExclusive);

    @Select("""
            SELECT recorded_date AS `date`, COUNT(DISTINCT user_id) AS `count`
            FROM diet_record
            WHERE recorded_date >= #{start} AND recorded_date < #{endExclusive}
            GROUP BY recorded_date
            ORDER BY 1
            """)
    List<TrendRow> activeUsersTrend(@Param("start") LocalDate start,
                                    @Param("endExclusive") LocalDate endExclusive);

    @Select("""
            SELECT recorded_date AS `date`, COUNT(*) AS `count`
            FROM diet_record
            WHERE recorded_date >= #{start} AND recorded_date < #{endExclusive}
            GROUP BY recorded_date
            ORDER BY 1
            """)
    List<TrendRow> recordsTrend(@Param("start") LocalDate start,
                                @Param("endExclusive") LocalDate endExclusive);

    @Select("""
            SELECT DATE(created_at + INTERVAL 8 HOUR) AS `date`, COUNT(*) AS `count`
            FROM recognition_log
            WHERE status = 'SUCCESS'
              AND DATE(created_at + INTERVAL 8 HOUR) >= #{start}
              AND DATE(created_at + INTERVAL 8 HOUR) < #{endExclusive}
            GROUP BY DATE(created_at + INTERVAL 8 HOUR)
            ORDER BY 1
            """)
    List<TrendRow> recognitionTrend(@Param("start") LocalDate start,
                                    @Param("endExclusive") LocalDate endExclusive);

    @Select("""
            SELECT DATE(created_at + INTERVAL 8 HOUR) AS `date`, COUNT(*) AS `count`
            FROM consult_log
            WHERE status = 'SUCCESS'
              AND DATE(created_at + INTERVAL 8 HOUR) >= #{start}
              AND DATE(created_at + INTERVAL 8 HOUR) < #{endExclusive}
            GROUP BY DATE(created_at + INTERVAL 8 HOUR)
            ORDER BY 1
            """)
    List<TrendRow> consultTrend(@Param("start") LocalDate start,
                                @Param("endExclusive") LocalDate endExclusive);

    @Select("SELECT gender AS bucket, COUNT(*) AS `count` FROM user_profile GROUP BY gender")
    List<BucketCountRow> countGender();

    @Select("SELECT goal_type AS bucket, COUNT(*) AS `count` FROM user_profile GROUP BY goal_type")
    List<BucketCountRow> countGoal();

    @Select("SELECT status, COUNT(*) AS `count` FROM user_feedback GROUP BY status")
    List<StatusCountRow> countFeedbackStatus();

    @Select("SELECT birth_date FROM user_profile WHERE birth_date IS NOT NULL")
    List<LocalDate> selectBirthDates();
}
