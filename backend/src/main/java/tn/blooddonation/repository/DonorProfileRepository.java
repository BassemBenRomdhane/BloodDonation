package tn.blooddonation.repository;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import tn.blooddonation.entity.DonorProfile;
import java.util.List;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import tn.blooddonation.entity.Role;
import tn.blooddonation.entity.UserStatus;

public interface DonorProfileRepository extends JpaRepository<DonorProfile, Long> {
    Optional<DonorProfile> findByUserId(Long userId);
    void deleteByUserId(Long userId);
    /** Donors who can receive an offer: active account, available, blood group and location saved. */
    @Query("select p from DonorProfile p join fetch p.user u where p.available = true and p.bloodGroup is not null "
            + "and p.latitude is not null and p.longitude is not null and u.status = :status and u.role = :role")
    List<DonorProfile> findDispatchable(@Param("status") UserStatus status, @Param("role") Role role);
}
