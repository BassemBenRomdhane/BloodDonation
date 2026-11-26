package tn.blooddonation.common.dto;

import tn.blooddonation.common.enums.Role;
import tn.blooddonation.common.enums.UserStatus;

/** What other services (and the gateway) may know about a user. Never contains the password hash. */
public record UserSummaryDto(Long id, String fullName, String email, String phone, Role role, UserStatus status) {}
