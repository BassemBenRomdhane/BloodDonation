package tn.blooddonation.security;

import tn.blooddonation.entity.Role;

public record AuthPrincipal(Long id, String email, Role role) {}
