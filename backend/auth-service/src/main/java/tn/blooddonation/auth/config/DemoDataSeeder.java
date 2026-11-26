package tn.blooddonation.auth.config;

import java.time.LocalDateTime;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import tn.blooddonation.auth.entity.User;
import tn.blooddonation.auth.repository.UserRepository;
import tn.blooddonation.common.enums.Role;
import tn.blooddonation.common.enums.UserStatus;

/**
 * Seeds the demo accounts when the users table is empty. On a fresh database the ids are 1..7
 * (admin=1, donor=2, blocked=3, ines=4, karim=5, mouna=6, amel=7): hospital-service and request-service
 * seed their demo rows against these ids, so start auth-service first.
 */
@Component
public class DemoDataSeeder implements CommandLineRunner {
    private final UserRepository users;
    private final PasswordEncoder encoder;
    private final boolean enabled;

    public DemoDataSeeder(UserRepository users, PasswordEncoder encoder, @Value("${app.seed-demo-data:false}") boolean enabled) {
        this.users = users; this.encoder = encoder; this.enabled = enabled;
    }

    @Override @Transactional
    public void run(String... args) {
        if (!enabled || users.count() > 0) return;
        user("Admin Principal", "admin@don.tn", "Admin123", Role.ADMIN, UserStatus.ACTIVE);
        user("Sarra Ben Ali", "donor@don.tn", "Donor123", Role.DONOR, UserStatus.ACTIVE);
        user("Yassine Gharbi", "blocked@don.tn", "Donor123", Role.DONOR, UserStatus.BLOCKED);
        user("Ines Mansour", "ines@don.tn", "Donor123", Role.DONOR, UserStatus.ACTIVE);
        user("Karim Trabelsi", "hospital@don.tn", "Hospital123", Role.HOSPITAL_STAFF, UserStatus.ACTIVE);
        user("Mouna Jlassi", "hospital2@don.tn", "Hospital123", Role.HOSPITAL_STAFF, UserStatus.ACTIVE);
        user("Amel Riahi", "amel@don.tn", "Hospital123", Role.HOSPITAL_STAFF, UserStatus.ACTIVE);
    }

    private void user(String name, String email, String pwd, Role role, UserStatus status) {
        User u = new User();
        u.setFullName(name); u.setEmail(email); u.setPhone("+21620000000");
        u.setPasswordHash(encoder.encode(pwd)); u.setRole(role); u.setStatus(status);
        u.setConsentGiven(true); u.setConsentDate(LocalDateTime.now());
        users.save(u);
    }
}
