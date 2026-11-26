package tn.blooddonation.request.config;

import java.time.LocalDate;
import java.time.LocalDateTime;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import tn.blooddonation.common.dto.HospitalInternalDto;
import tn.blooddonation.common.enums.BloodGroup;
import tn.blooddonation.common.enums.HospitalStatus;
import tn.blooddonation.common.enums.RequestStatus;
import tn.blooddonation.common.enums.Urgency;
import tn.blooddonation.request.entity.BloodRequest;
import tn.blooddonation.request.repository.BloodRequestRepository;

/**
 * Seeds demo blood requests (published by the demo hospital "Charles Nicolle", hospital id 1, owner account 5)
 * when the table is empty. It does not call other services: the hospital data is written directly.
 */
@Component
public class DemoDataSeeder implements CommandLineRunner {
    private static final HospitalInternalDto CHARLES_NICOLLE = new HospitalInternalDto(1L, 5L,
            "Charles Nicolle Hospital", "Boulevard 9 Avril, Tunis", "71578000", 36.8028, 10.1658, HospitalStatus.VERIFIED);

    private final BloodRequestRepository requests;
    private final boolean enabled;

    public DemoDataSeeder(BloodRequestRepository requests, @Value("${app.seed-demo-data:false}") boolean enabled) {
        this.requests = requests; this.enabled = enabled;
    }

    @Override @Transactional
    public void run(String... args) {
        if (!enabled || requests.count() > 0) return;
        LocalDate today = LocalDate.now();
        request(BloodGroup.O_NEG, 5, Urgency.CRITICAL, today.plusDays(1), "Emergency surgery, any O- donor please.");
        request(BloodGroup.A_POS, 3, Urgency.URGENT, today.plusDays(3), "Planned operation on Monday.");
        request(BloodGroup.B_POS, 2, Urgency.NORMAL, today.plusDays(10), null);
        BloodRequest done = request(BloodGroup.AB_NEG, 1, Urgency.NORMAL, today.plusDays(5), null);
        done.close(RequestStatus.FULFILLED);
        seedHistory();
    }

    /** Older, already-closed requests spread over the last 3 weeks (gives the admin chart something to show). */
    private void seedHistory() {
        BloodGroup[] groups = {BloodGroup.A_POS, BloodGroup.O_POS, BloodGroup.B_NEG, BloodGroup.O_NEG, BloodGroup.AB_POS, BloodGroup.A_NEG};
        int[] daysAgo = {21, 19, 18, 16, 15, 13, 12, 10, 9, 8, 6, 5, 4, 3, 2};
        for (int i = 0; i < daysAgo.length; i++) {
            BloodRequest r = request(groups[i % groups.length], 1 + (i % 4), i % 5 == 0 ? Urgency.URGENT : Urgency.NORMAL,
                    LocalDate.now().minusDays(daysAgo[i]).plusDays(4), null);
            LocalDateTime created = LocalDate.now().minusDays(daysAgo[i]).atTime(9 + (i % 6), 15);
            r.setCreatedAt(created);
            r.close(i % 6 == 5 ? RequestStatus.CANCELLED : RequestStatus.FULFILLED);
            r.setClosedAt(created.plusDays(1 + (i % 2)).isAfter(LocalDateTime.now()) ? created.plusHours(5) : created.plusDays(1 + (i % 2)));
            requests.save(r);
        }
    }

    private BloodRequest request(BloodGroup g, int units, Urgency u, LocalDate neededBy, String notes) {
        BloodRequest r = new BloodRequest();
        r.assignHospital(CHARLES_NICOLLE);
        r.setBloodGroup(g); r.setUnitsNeeded(units); r.setUrgency(u);
        r.setNeededBy(neededBy); r.setNotes(notes);
        return requests.save(r);
    }
}
