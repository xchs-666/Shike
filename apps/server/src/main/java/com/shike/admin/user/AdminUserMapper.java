package com.shike.admin.user;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.shike.admin.dto.AdminUserRow;
import com.shike.user.AppUser;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

/**
 * 管理端用户查询。分页 SQL 见 resources/mapper/admin/AdminUserMapper.xml。
 */
@Mapper
public interface AdminUserMapper extends BaseMapper<AppUser> {

    IPage<AdminUserRow> selectAdminUserPage(
            IPage<AdminUserRow> page,
            @Param("keyword") String keyword,
            @Param("status") Integer status,
            @Param("role") String role
    );

    Long countRecords(@Param("userId") Long userId);

    Long countFeedback(@Param("userId") Long userId);

    Long countConsult(@Param("userId") Long userId);
}
