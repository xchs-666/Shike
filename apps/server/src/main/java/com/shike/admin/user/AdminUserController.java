package com.shike.admin.user;

import com.shike.admin.dto.AdminUserDetail;
import com.shike.admin.dto.AdminUserPageData;
import com.shike.admin.dto.OnlineUserData;
import com.shike.admin.dto.ResetPasswordRequest;
import com.shike.admin.dto.UpdateRoleRequest;
import com.shike.admin.dto.UpdateStatusRequest;
import com.shike.admin.dto.UserIdResult;
import com.shike.admin.dto.UserRoleResult;
import com.shike.admin.dto.UserStatusResult;
import com.shike.auth.security.AuthPrincipal;
import com.shike.common.api.ApiResponse;
import com.shike.common.audit.AuditLog;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/users")
@RequiredArgsConstructor
@Validated
public class AdminUserController {

    private final AdminUserService adminUserService;

    @GetMapping
    public ApiResponse<AdminUserPageData> list(
            @RequestParam(defaultValue = "1") @Min(1) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Integer status,
            @RequestParam(required = false) String role
    ) {
        return ApiResponse.ok(adminUserService.list(page, size, keyword, status, role));
    }

    @GetMapping("/online")
    public ApiResponse<OnlineUserData> online() {
        return ApiResponse.ok(adminUserService.online());
    }

    @GetMapping("/{id}")
    public ApiResponse<AdminUserDetail> detail(@PathVariable Long id) {
        return ApiResponse.ok(adminUserService.detail(id));
    }

    @PutMapping("/{id}/status")
    @AuditLog(module = "用户管理", action = "修改用户状态")
    public ApiResponse<UserStatusResult> updateStatus(
            @AuthenticationPrincipal AuthPrincipal principal,
            @PathVariable Long id,
            @Valid @RequestBody UpdateStatusRequest request
    ) {
        return ApiResponse.ok(adminUserService.updateStatus(principal.userId(), id, request.status()));
    }

    @PutMapping("/{id}/role")
    @AuditLog(module = "用户管理", action = "修改用户角色")
    public ApiResponse<UserRoleResult> updateRole(
            @AuthenticationPrincipal AuthPrincipal principal,
            @PathVariable Long id,
            @Valid @RequestBody UpdateRoleRequest request
    ) {
        return ApiResponse.ok(adminUserService.updateRole(principal.userId(), id, request.role()));
    }

    @PutMapping("/{id}/password")
    @AuditLog(module = "用户管理", action = "重置用户密码")
    public ApiResponse<UserIdResult> resetPassword(
            @AuthenticationPrincipal AuthPrincipal principal,
            @PathVariable Long id,
            @Valid @RequestBody ResetPasswordRequest request
    ) {
        return ApiResponse.ok(adminUserService.resetPassword(id, request.password()));
    }
}
