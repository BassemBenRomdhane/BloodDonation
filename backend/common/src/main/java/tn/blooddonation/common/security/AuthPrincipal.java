package tn.blooddonation.common.security;

import tn.blooddonation.common.enums.Role;

/** The logged-in user, rebuilt in every service from the headers added by the API gateway. */
public record AuthPrincipal(Long id, String email, Role role, String fullName) {}
