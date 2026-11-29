package tn.blooddonation.request.repository;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import tn.blooddonation.common.enums.RequestStatus;
import tn.blooddonation.common.enums.Urgency;
import tn.blooddonation.request.entity.BloodRequest;

public interface BloodRequestRepository extends JpaRepository<BloodRequest, Long>, JpaSpecificationExecutor<BloodRequest> {
    List<BloodRequest> findByOwnerIdOrderByCreatedAtDesc(Long ownerId);
    List<BloodRequest> findByStatus(RequestStatus status);
    List<BloodRequest> findByCreatedAtGreaterThanEqual(LocalDateTime since);
    List<BloodRequest> findByClosedAtGreaterThanEqual(LocalDateTime since);
    long countByStatus(RequestStatus status);
    long countByStatusAndUrgencyIn(RequestStatus status, Collection<Urgency> urgencies);
    /** Open requests whose date has passed (closed automatically by the scheduler). */
    List<BloodRequest> findByStatusAndNeededByBefore(RequestStatus status, LocalDate date);

    /** Requests a donor may answer: OPEN and not past their date (only verified hospitals can publish). */
    @Query("select r from BloodRequest r where r.status = :status and r.neededBy >= :today order by r.createdAt desc")
    List<BloodRequest> findAvailable(@Param("status") RequestStatus status, @Param("today") LocalDate today);
}
