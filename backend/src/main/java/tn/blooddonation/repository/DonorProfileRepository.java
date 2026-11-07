package tn.blooddonation.repository;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import tn.blooddonation.entity.DonorProfile;

public interface DonorProfileRepository extends JpaRepository<DonorProfile, Long> {
    Optional<DonorProfile> findByUserId(Long userId);
    void deleteByUserId(Long userId);
}
