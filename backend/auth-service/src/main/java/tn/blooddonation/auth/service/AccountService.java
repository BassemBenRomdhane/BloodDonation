package tn.blooddonation.auth.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.blooddonation.auth.dto.ChangePasswordDto;
import tn.blooddonation.auth.dto.UpdateAccountDto;
import tn.blooddonation.auth.entity.User;
import tn.blooddonation.auth.repository.UserRepository;
import tn.blooddonation.common.client.DonorClient;
import tn.blooddonation.common.client.RequestClient;
import tn.blooddonation.common.enums.Role;
import tn.blooddonation.common.exception.ApiException;

/** Account actions of the logged-in user (Settings screen of the mobile app). */
@Service
public class AccountService {
    private static final Logger log = LoggerFactory.getLogger(AccountService.class);

    private final UserRepository users;
    private final PasswordEncoder encoder;
    private final DonorClient donorClient;
    private final RequestClient requestClient;

    public AccountService(UserRepository users, PasswordEncoder encoder, DonorClient donorClient, RequestClient requestClient) {
        this.users = users; this.encoder = encoder; this.donorClient = donorClient; this.requestClient = requestClient;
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

    /**
     * Only donors can delete their own account (hospital staff and admins are managed on the web site).
     * The account is deleted first; the donor's profile (donor-service) and offers (request-service) are then
     * cleaned up. If a cleanup call fails it is logged and the orphan rows are harmless (nobody can log in as that donor).
     */
    public void deleteDonor(Long id) {
        User u = find(id);
        if (u.getRole() != Role.DONOR)
            throw ApiException.forbidden("Only donor accounts can be deleted from the mobile app.");
        users.delete(u);
        try { donorClient.deleteProfile(id); } catch (Exception e) { log.warn("Could not delete donor profile of user {}: {}", id, e.getMessage()); }
        try { requestClient.deleteOffersOfDonor(id); } catch (Exception e) { log.warn("Could not delete offers of donor {}: {}", id, e.getMessage()); }
    }
}
