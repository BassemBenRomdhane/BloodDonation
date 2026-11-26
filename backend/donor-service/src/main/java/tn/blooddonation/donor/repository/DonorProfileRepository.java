package tn.blooddonation.donor.repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import tn.blooddonation.donor.entity.DonorProfile;

public interface DonorProfileRepository extends JpaRepository<DonorProfile, Long> {
    Optional<DonorProfile> findByUserId(Long userId);
    List<DonorProfile> findByUserIdIn(Collection<Long> userIds);
    void deleteByUserId(Long userId);

    /** Profiles that can receive an offer: available, blood group and location saved. (Account status is checked by the caller.) */
    @Query("select p from DonorProfile p where p.available = true and p.bloodGroup is not null "
            + "and p.latitude is not null and p.longitude is not null")
    List<DonorProfile> findDispatchable();
}
