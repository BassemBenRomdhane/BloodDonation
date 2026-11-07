package tn.blooddonation.dto;

import tn.blooddonation.entity.Role;

public record AuthResponse(String token, Long userId, String fullName, String email, Role role) {}
