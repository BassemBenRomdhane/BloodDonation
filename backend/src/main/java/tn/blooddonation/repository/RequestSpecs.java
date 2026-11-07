package tn.blooddonation.repository;

import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.Predicate;
import java.util.ArrayList;
import java.util.List;
import org.springframework.data.jpa.domain.Specification;
import tn.blooddonation.entity.*;

/** Optional filters for the admin blood-request list, executed in the database. */
public final class RequestSpecs {
    private RequestSpecs() {}

    public static Specification<BloodRequest> filter(RequestStatus status, BloodGroup group, Urgency urgency, String q) {
        return (root, query, cb) -> {
            List<Predicate> ps = new ArrayList<>();
            if (status != null) ps.add(cb.equal(root.get("status"), status));
            if (group != null) ps.add(cb.equal(root.get("bloodGroup"), group));
            if (urgency != null) ps.add(cb.equal(root.get("urgency"), urgency));
            if (q != null && !q.isBlank()) {
                Join<BloodRequest, Hospital> h = root.join("hospital");
                String like = "%" + q.trim().toLowerCase() + "%";
                ps.add(cb.or(cb.like(cb.lower(h.<String>get("name")), like),
                             cb.like(cb.lower(h.<String>get("address")), like)));
            }
            return cb.and(ps.toArray(new Predicate[0]));
        };
    }
}
