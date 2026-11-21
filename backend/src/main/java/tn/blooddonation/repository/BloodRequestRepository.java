package tn.blooddonation.repository;

import java.util.Collection;
import java.util.List;
import java.time.LocalDate;
import java.time.LocalDateTime;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import tn.blooddonation.entity.BloodRequest;
import tn.blooddonation.entity.HospitalStatus;
import tn.blooddonation.entity.RequestStatus;
import tn.blooddonation.entity.Urgency;

public interface BloodRequestRepository extends JpaRepository<BloodRequest, Long>, JpaSpecificationExecutor<BloodRequest> {
    List<BloodRequest> findByHospitalIdOrderByCreatedAtDesc(Long hospitalId);
    List<BloodRequest> findAllByOrderByCreatedAtDesc();
    List<BloodRequest> findByStatus(RequestStatus status);
    List<BloodRequest> findByCreatedAtGreaterThanEqual(LocalDateTime since);
    List<BloodRequest> findByClosedAtGreaterThanEqual(LocalDateTime since);
    long countByStatus(RequestStatus status);
    /** Open requests whose date has passed (closed automatically as EXPIRED). */
    List<BloodRequest> findByStatusAndNeededByBefore(RequestStatus status, LocalDate date);

    /** Requests a donor may answer: OPEN, not past their date, published by a VERIFIED hospital. */
    @Query("select r from BloodRequest r join fetch r.hospital h join fetch h.owner "
            + "where r.status = :status and h.status = :hospitalStatus and r.neededBy >= :today "
            + "order by r.createdAt desc")
    List<BloodRequest> findAvailable(@Param("status") RequestStatus status,
                                     @Param("hospitalStatus") HospitalStatus hospitalStatus,
                                     @Param("today") LocalDate today);

    long countByStatusAndUrgencyIn(RequestStatus status, Collection<Urgency> urgencies);
}
