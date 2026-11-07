package tn.blooddonation.service;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.blooddonation.dto.ChangePasswordDto;
import tn.blooddonation.dto.UpdateAccountDto;
import tn.blooddonation.entity.Role;
import tn.blooddonation.entity.User;
import tn.blooddonation.exception.ApiException;
import tn.blooddonation.repository.DonorProfileRepository;
import tn.blooddonation.repository.UserRepository;

/** Account actions of the logged-in user (Settings screen of the mobile app). */
@Service
public class AccountService {
    private final UserRepository users;
    private final DonorProfileRepository profiles;
    private final PasswordEncoder encoder;

    public AccountService(UserRepository users, DonorProfileRepository profiles, PasswordEncoder encoder) {
        this.users = users; this.profiles = profiles; this.encoder = encoder;
    }

    private User find(Long id) {
        return users.findById(id).orElseThrow(() -> ApiException.unauthorized("Authentication required."));
    }

    @Transactional(readOnly = true)
    public User get(Long id) { return find(id); }

    @Transactional
    public User update(Long id, UpdateAccountDto dto) {
        User u = find(id);
        u.setFullName(dto.fullName().trim());
        if (dto.phone() != null) u.setPhone(dto.phone().trim());
        return u;
    }

    @Transactional
    public void changePassword(Long id, ChangePasswordDto dto) {
        User u = find(id);
        if (!encoder.matches(dto.currentPassword(), u.getPasswordHash()))
            throw ApiException.forbidden("Current password is incorrect.");
        if (dto.currentPassword().equals(dto.newPassword()))
            throw ApiException.badRequest("Choose a different password.");
        u.setPasswordHash(encoder.encode(dto.newPassword()));
    }

    /** Only donors can delete their own account (hospital staff and admins are managed on the web site). */
    @Transactional
    public void deleteDonor(Long id) {
        User u = find(id);
        if (u.getRole() != Role.DONOR)
            throw ApiException.forbidden("Only donor accounts can be deleted from the mobile app.");
        profiles.deleteByUserId(id);
        users.delete(u);
    }
}
