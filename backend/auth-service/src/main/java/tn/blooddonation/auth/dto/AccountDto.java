package tn.blooddonation.auth.dto;

import tn.blooddonation.auth.entity.User;

public record AccountDto(String fullName, String email, String phone, boolean consentGiven, String consentDate) {
    public static AccountDto of(User u) {
        return new AccountDto(u.getFullName(), u.getEmail(), u.getPhone() == null ? "" : u.getPhone(),
                u.isConsentGiven(), u.getConsentDate() == null ? null : u.getConsentDate().toLocalDate().toString());
    }
}
