package tn.blooddonation.auth.service;

import java.time.LocalDateTime;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.blooddonation.auth.dto.AuthResponse;
import tn.blooddonation.auth.dto.LoginDto;
import tn.blooddonation.auth.dto.RefreshDto;
import tn.blooddonation.auth.dto.RegisterDto;
import tn.blooddonation.auth.entity.User;
import tn.blooddonation.auth.repository.UserRepository;
import tn.blooddonation.auth.security.JwtProvider;
import tn.blooddonation.common.enums.Role;
import tn.blooddonation.common.enums.UserStatus;
import tn.blooddonation.common.exception.ApiException;

@Service
public class AuthService {
    private final UserRepository users;
    private final PasswordEncoder encoder;
    private final JwtProvider jwt;
    private final LoginAttemptService attempts;

    public AuthService(UserRepository users, PasswordEncoder encoder, JwtProvider jwt, LoginAttemptService attempts) {
        this.users = users; this.encoder = encoder; this.jwt = jwt; this.attempts = attempts;
    }

    /** Create a HOSPITAL_STAFF account (web) or a DONOR account (mobile app). ADMIN is never self-registered. */
    @Transactional
    public User register(RegisterDto dto) {
        Role role = dto.role() == null ? Role.DONOR : dto.role();
        if (role == Role.ADMIN) throw ApiException.forbidden("Administrator accounts cannot be created here.");
        String email = dto.email().trim().toLowerCase();
        if (users.existsByEmailIgnoreCase(email)) throw ApiException.conflict("This email address is already in use.");

        User u = new User();
        u.setFullName(dto.fullName().trim());
        u.setEmail(email);
        u.setPhone(dto.phone());
        u.setPasswordHash(encoder.encode(dto.password()));
        u.setRole(role);
        u.setStatus(UserStatus.ACTIVE);
        u.setConsentGiven(true);
        u.setConsentDate(LocalDateTime.now());
        return users.save(u);
    }

    /** US02 - same generic message for unknown email and wrong password; repeated failures are rate-limited. */
    @Transactional(readOnly = true)
    public AuthResponse login(LoginDto dto, String clientIp) {
        String key = LoginAttemptService.key(dto.email(), clientIp);
        attempts.checkAllowed(key); // 429 while locked
        User u = users.findByEmailIgnoreCase(dto.email().trim())
                .filter(x -> encoder.matches(dto.password(), x.getPasswordHash()))
                .orElse(null);
        if (u == null) {
            boolean locked = attempts.recordFailure(key);
            throw locked ? ApiException.tooManyRequests("Too many failed login attempts. Try again later.")
                         : ApiException.unauthorized("Invalid email or password.");
        }
        attempts.recordSuccess(key);
        if (u.isBlocked()) throw ApiException.forbidden("This account is blocked. Contact an administrator.");
        return issue(u);
    }

    /** Exchanges a valid refresh token for a new access token and a new refresh token (rotation). */
    @Transactional(readOnly = true)
    public AuthResponse refresh(RefreshDto dto) {
        Long id = jwt.refreshUserId(dto.refreshToken());
        if (id == null) throw ApiException.unauthorized("Session expired. Please log in again.");
        User u = users.findById(id).orElseThrow(() -> ApiException.unauthorized("Session expired. Please log in again."));
        if (u.isBlocked()) throw ApiException.forbidden("This account is blocked. Contact an administrator.");
        return issue(u);
    }

    private AuthResponse issue(User u) {
        return new AuthResponse(jwt.generateToken(u.getId(), u.getRole()), jwt.generateRefreshToken(u.getId()),
                u.getId(), u.getFullName(), u.getEmail(), u.getRole());
    }

    @Transactional(readOnly = true)
    public User current(Long id) {
        return users.findById(id).orElseThrow(() -> ApiException.unauthorized("Authentication required."));
    }
}
