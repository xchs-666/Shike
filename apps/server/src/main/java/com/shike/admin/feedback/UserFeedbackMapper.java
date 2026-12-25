package com.shike.admin.feedback;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface UserFeedbackMapper extends BaseMapper<UserFeedback> {

    @Select("""
            <script>
            SELECT f.id,
                   f.user_id,
                   u.username,
                   u.nickname,
                   f.category,
                   f.content,
                   f.contact,
                   f.images_json,
                   f.status,
                   f.reply,
                   f.replied_by,
                   r.username AS replied_by_name,
                   f.replied_at,
                   f.created_at,
                   f.updated_at
            FROM user_feedback f
            LEFT JOIN app_user u ON u.id = f.user_id
            LEFT JOIN app_user r ON r.id = f.replied_by
            <where>
                <if test="status != null and status != ''">AND f.status = #{status}</if>
                <if test="category != null and category != ''">AND f.category = #{category}</if>
                <if test="keyword != null and keyword != ''">
                    AND (f.content LIKE CONCAT('%', #{keyword}, '%')
                        OR u.username LIKE CONCAT('%', #{keyword}, '%')
                        OR u.nickname LIKE CONCAT('%', #{keyword}, '%'))
                </if>
            </where>
            ORDER BY f.created_at DESC, f.id DESC
            </script>
            """)
    IPage<FeedbackRow> selectAdminPage(
            IPage<FeedbackRow> page,
            @Param("status") String status,
            @Param("category") String category,
            @Param("keyword") String keyword
    );

    @Select("""
            SELECT f.id,
                   f.user_id,
                   u.username,
                   u.nickname,
                   f.category,
                   f.content,
                   f.contact,
                   f.images_json,
                   f.status,
                   f.reply,
                   f.replied_by,
                   r.username AS replied_by_name,
                   f.replied_at,
                   f.created_at,
                   f.updated_at
            FROM user_feedback f
            LEFT JOIN app_user u ON u.id = f.user_id
            LEFT JOIN app_user r ON r.id = f.replied_by
            WHERE f.id = #{id}
            """)
    FeedbackRow selectFeedbackDetail(@Param("id") Long id);
}
