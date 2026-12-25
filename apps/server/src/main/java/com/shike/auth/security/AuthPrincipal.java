package com.shike.auth.security;

public record AuthPrincipal(Long userId, String username, String role) {

    public boolean isAdmin() {
        return "ADMIN".equalsIgnoreCase(role);
    }
}
