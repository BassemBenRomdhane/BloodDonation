package tn.blooddonation.hospital.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import tn.blooddonation.hospital.entity.Hospital;
import tn.blooddonation.hospital.repository.HospitalRepository;

/**
 * Seeds the 3 demo hospitals when the table is empty. Owners are the demo staff accounts created by
 * auth-service on a fresh database (karim=5, mouna=6, amel=7) and the reviewer is the admin (1).
 */
@Component
public class DemoDataSeeder implements CommandLineRunner {
    private final HospitalRepository hospitals;
    private final boolean enabled;

    public DemoDataSeeder(HospitalRepository hospitals, @Value("${app.seed-demo-data:false}") boolean enabled) {
        this.hospitals = hospitals; this.enabled = enabled;
    }

    @Override @Transactional
    public void run(String... args) {
        if (!enabled || hospitals.count() > 0) return;
        Hospital cn = hospital("Charles Nicolle Hospital", "Boulevard 9 Avril, Tunis", 36.8028, 10.1658, "71578000", 5L);
        cn.approve(1L);
        hospitals.save(cn);
        hospital("Habib Bougatfa Hospital", "Avenue Hedi Nouira, Bizerte", 37.2744, 9.8739, "72431000", 6L);
        hospital("Les Oliviers Clinic", "Route de Tunis, Bizerte", 37.2650, 9.8800, "72440000", 7L);
    }

    private Hospital hospital(String name, String address, double lat, double lon, String phone, Long ownerId) {
        Hospital h = new Hospital();
        h.setName(name); h.setAddress(address); h.setLatitude(lat); h.setLongitude(lon);
        h.setPhone(phone); h.setOwnerId(ownerId);
        return hospitals.save(h);
    }
}
