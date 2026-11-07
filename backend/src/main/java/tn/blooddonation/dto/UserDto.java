package tn.blooddonation.dto;

import java.time.LocalDateTime;
import tn.blooddonation.entity.*;

public record UserDto(Long id, String fullName, String email, String phone, Role role,
                      UserStatus status, LocalDateTime createdAt) {
    public static UserDto of(User u) {
        return new UserDto(u.getId(), u.getFullName(), u.getEmail(), u.getPhone(),
                u.getRole(), u.getStatus(), u.getCreatedAt());
    }
}
