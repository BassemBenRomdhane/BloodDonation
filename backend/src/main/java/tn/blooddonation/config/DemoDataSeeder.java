package tn.blooddonation.config;

import java.time.LocalDate;
import java.time.LocalDateTime;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import tn.blooddonation.entity.*;
import tn.blooddonation.repository.*;

/** Seeds demo accounts, hospitals and blood requests (each part only when its table is empty). */
@Component
public class DemoDataSeeder implements CommandLineRunner {
    private final UserRepository users;
    private final HospitalRepository hospitals;
    private final BloodRequestRepository requests;
    private final PasswordEncoder encoder;
    private final boolean enabled;

    public DemoDataSeeder(UserRepository users, HospitalRepository hospitals, BloodRequestRepository requests,
                          PasswordEncoder encoder, @Value("${app.seed-demo-data:false}") boolean enabled) {
        this.users = users; this.hospitals = hospitals; this.requests = requests;
        this.encoder = encoder; this.enabled = enabled;
    }

    @Override @Transactional
    public void run(String... args) {
        if (!enabled) return;
        if (users.count() == 0) seedUsersAndHospitals();
        if (requests.count() == 0) seedRequests();
    }

    private void seedUsersAndHospitals() {
        User admin = user("Admin Principal", "admin@don.tn", "Admin123", Role.ADMIN, UserStatus.ACTIVE);
        // donor accounts: the donor uses the mobile app, the admin only supervises these accounts here
        user("Sarra Ben Ali", "donor@don.tn", "Donor123", Role.DONOR, UserStatus.ACTIVE);
        user("Yassine Gharbi", "blocked@don.tn", "Donor123", Role.DONOR, UserStatus.BLOCKED);
        user("Ines Mansour", "ines@don.tn", "Donor123", Role.DONOR, UserStatus.ACTIVE);
        User karim = user("Karim Trabelsi", "hospital@don.tn", "Hospital123", Role.HOSPITAL_STAFF, UserStatus.ACTIVE);
        User mouna = user("Mouna Jlassi", "hospital2@don.tn", "Hospital123", Role.HOSPITAL_STAFF, UserStatus.ACTIVE);
        User amel = user("Amel Riahi", "amel@don.tn", "Hospital123", Role.HOSPITAL_STAFF, UserStatus.ACTIVE);

        Hospital cn = hospital("Charles Nicolle Hospital", "Boulevard 9 Avril, Tunis", 36.8028, 10.1658, "71578000", karim);
        cn.approve(admin);
        hospital("Habib Bougatfa Hospital", "Avenue Hedi Nouira, Bizerte", 37.2744, 9.8739, "72431000", mouna);
        hospital("Les Oliviers Clinic", "Route de Tunis, Bizerte", 37.2650, 9.8800, "72440000", amel);
    }

    private void seedRequests() {
        hospitals.findAll().stream()
                .filter(h -> h.getStatus() == HospitalStatus.VERIFIED && h.getName().equals("Charles Nicolle Hospital"))
                .findFirst().ifPresent(h -> {
                    LocalDate today = LocalDate.now();
                    request(h, BloodGroup.O_NEG, 5, Urgency.CRITICAL, today.plusDays(1), "Emergency surgery, any O- donor please.");
                    request(h, BloodGroup.A_POS, 3, Urgency.URGENT, today.plusDays(3), "Planned operation on Monday.");
                    request(h, BloodGroup.B_POS, 2, Urgency.NORMAL, today.plusDays(10), null);
                    BloodRequest done = request(h, BloodGroup.AB_NEG, 1, Urgency.NORMAL, today.plusDays(5), null);
                    done.close(RequestStatus.FULFILLED);
                    seedHistory(h);
                });
    }

    /** Older, already-closed requests spread over the last 3 weeks (gives the admin chart something to show). */
    private void seedHistory(Hospital h) {
        BloodGroup[] groups = {BloodGroup.A_POS, BloodGroup.O_POS, BloodGroup.B_NEG, BloodGroup.O_NEG, BloodGroup.AB_POS, BloodGroup.A_NEG};
        int[] daysAgo = {21, 19, 18, 16, 15, 13, 12, 10, 9, 8, 6, 5, 4, 3, 2};
        for (int i = 0; i < daysAgo.length; i++) {
            BloodRequest r = request(h, groups[i % groups.length], 1 + (i % 4), i % 5 == 0 ? Urgency.URGENT : Urgency.NORMAL,
                    LocalDate.now().minusDays(daysAgo[i]).plusDays(4), null);
            LocalDateTime created = LocalDate.now().minusDays(daysAgo[i]).atTime(9 + (i % 6), 15);
            r.setCreatedAt(created);
            r.close(i % 6 == 5 ? RequestStatus.CANCELLED : RequestStatus.FULFILLED);
            r.setClosedAt(created.plusDays(1 + (i % 2)).isAfter(LocalDateTime.now()) ? created.plusHours(5) : created.plusDays(1 + (i % 2)));
            requests.save(r);
        }
    }

    private BloodRequest request(Hospital h, BloodGroup g, int units, Urgency u, LocalDate neededBy, String notes) {
        BloodRequest r = new BloodRequest();
        r.setHospital(h); r.setBloodGroup(g); r.setUnitsNeeded(units); r.setUrgency(u);
        r.setNeededBy(neededBy); r.setNotes(notes);
        return requests.save(r);
    }

    private User user(String name, String email, String pwd, Role role, UserStatus status) {
        User u = new User();
        u.setFullName(name); u.setEmail(email); u.setPhone("+21620000000");
        u.setPasswordHash(encoder.encode(pwd)); u.setRole(role); u.setStatus(status);
        u.setConsentGiven(true); u.setConsentDate(LocalDateTime.now());
        return users.save(u);
    }

    private Hospital hospital(String name, String address, double lat, double lon, String phone, User owner) {
        Hospital h = new Hospital();
        h.setName(name); h.setAddress(address); h.setLatitude(lat); h.setLongitude(lon);
        h.setPhone(phone); h.setOwner(owner);
        return hospitals.save(h);
    }
}
