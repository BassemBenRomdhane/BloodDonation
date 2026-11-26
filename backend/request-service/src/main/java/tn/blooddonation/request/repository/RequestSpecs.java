package tn.blooddonation.request.repository;

import jakarta.persistence.criteria.Predicate;
import java.util.ArrayList;
import java.util.List;
import org.springframework.data.jpa.domain.Specification;
import tn.blooddonation.common.enums.BloodGroup;
import tn.blooddonation.common.enums.RequestStatus;
import tn.blooddonation.common.enums.Urgency;
import tn.blooddonation.request.entity.BloodRequest;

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
                String like = "%" + q.trim().toLowerCase() + "%";
                ps.add(cb.or(cb.like(cb.lower(root.<String>get("hospitalName")), like),
                             cb.like(cb.lower(root.<String>get("hospitalAddress")), like)));
            }
            return cb.and(ps.toArray(new Predicate[0]));
        };
    }
}
