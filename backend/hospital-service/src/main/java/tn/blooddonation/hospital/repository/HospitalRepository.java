package tn.blooddonation.hospital.repository;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import tn.blooddonation.common.enums.HospitalStatus;
import tn.blooddonation.hospital.entity.Hospital;

public interface HospitalRepository extends JpaRepository<Hospital, Long> {
    List<Hospital> findByStatusOrderByCreatedAtAsc(HospitalStatus status);
    List<Hospital> findByStatusNotOrderByReviewedAtDesc(HospitalStatus status);
    Optional<Hospital> findByOwnerId(Long ownerId);
    boolean existsByOwnerId(Long ownerId);
    boolean existsByNameIgnoreCaseAndAddressIgnoreCase(String name, String address);
    long countByStatus(HospitalStatus status);
}
