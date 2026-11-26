package tn.blooddonation.auth.dto;

import tn.blooddonation.common.enums.Role;

/** refreshToken is used by the mobile app (POST /api/auth/refresh); the web site simply ignores it. */
public record AuthResponse(String token, String refreshToken, Long userId, String fullName, String email, Role role) {}
