package tn.blooddonation.request.repository;

import java.time.LocalDate;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import tn.blooddonation.common.enums.OfferStatus;
import tn.blooddonation.common.enums.RequestStatus;
import tn.blooddonation.request.entity.RequestOffer;
import java.time.LocalDateTime;
import java.util.Collection;

public interface RequestOfferRepository extends JpaRepository<RequestOffer, Long> {
    /** Donors who were already asked for this request (never asked twice). */
    @Query("select o.donorId from RequestOffer o where o.request.id = :requestId")
    List<Long> findDonorIdsByRequestId(@Param("requestId") Long requestId);

    /** Offers waiting for this donor's answer, on requests that are still open and not past their date. */
    @Query("select o from RequestOffer o join fetch o.request r "
            + "where o.donorId = :donorId and o.status = :status and r.status = :requestStatus and r.neededBy >= :today "
            + "order by o.createdAt desc")
    List<RequestOffer> findPending(@Param("donorId") Long donorId, @Param("status") OfferStatus status,
                                   @Param("requestStatus") RequestStatus requestStatus, @Param("today") LocalDate today);

    /** Every offer sent for the requests of the hospital owned by this user. */
    @Query("select o from RequestOffer o join fetch o.request r where r.ownerId = :ownerId order by o.createdAt desc")
    List<RequestOffer> findByHospitalOwner(@Param("ownerId") Long ownerId);

    /** Donations confirmed by hospitals for this donor, newest first (donor's history in the mobile app). */
    @Query("select o from RequestOffer o join fetch o.request r where o.donorId = :donorId and o.donationConfirmed = true "
            + "order by o.donationDate desc, o.id desc")
    List<RequestOffer> findConfirmedByDonor(@Param("donorId") Long donorId);

    @Query("select count(o) from RequestOffer o where o.request.id = :requestId and o.donationConfirmed = true")
    long countConfirmedForRequest(@Param("requestId") Long requestId);
    
    /** Most recent confirmed donation of each given donor: rows of [donorId, lastDonationDate]. */
    @Query("select o.donorId, max(o.donationDate) from RequestOffer o "
            + "where o.donorId in :donorIds and o.donationConfirmed = true group by o.donorId")
    List<Object[]> findLastDonationDates(@Param("donorIds") Collection<Long> donorIds);

    /** PENDING offers sent before {@code limit}, on requests that are still open (nobody answered in time). */
    @Query("select o from RequestOffer o join fetch o.request r "
            + "where o.status = :status and o.createdAt < :limit and r.status = :requestStatus")
    List<RequestOffer> findStale(@Param("status") OfferStatus status, @Param("limit") LocalDateTime limit,
                                 @Param("requestStatus") RequestStatus requestStatus);

    /** When the last alert was sent for this request (null if none yet). */
    @Query("select max(o.createdAt) from RequestOffer o where o.request.id = :requestId")
    LocalDateTime findLastAlertAt(@Param("requestId") Long requestId);

    long countByStatus(OfferStatus status);

    long countByDonationConfirmedTrue();

    /** Rows of [createdAt, respondedAt] for every offer a donor answered (accepted or declined). */
    @Query("select o.createdAt, o.respondedAt from RequestOffer o where o.respondedAt is not null")
    List<Object[]> findResponseTimes();

    @Modifying
    @Query("delete from RequestOffer o where o.donorId = :donorId")
    void deleteByDonorId(@Param("donorId") Long donorId);
}
