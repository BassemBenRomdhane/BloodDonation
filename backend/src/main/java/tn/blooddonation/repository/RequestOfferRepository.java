package tn.blooddonation.repository;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import tn.blooddonation.entity.RequestOffer;
import java.time.LocalDate;
import tn.blooddonation.entity.OfferStatus;
import tn.blooddonation.entity.RequestStatus;

public interface RequestOfferRepository extends JpaRepository<RequestOffer, Long> {
    /** Donors who were already asked for this request (never asked twice). */
    @Query("select o.donor.id from RequestOffer o where o.request.id = :requestId")
    List<Long> findDonorIdsByRequestId(@Param("requestId") Long requestId);

    /** Offers waiting for this donor's answer, on requests that are still open and not past their date. */
    @Query("select o from RequestOffer o join fetch o.request r join fetch r.hospital "
            + "where o.donor.id = :donorId and o.status = :status and r.status = :requestStatus and r.neededBy >= :today "
            + "order by o.createdAt desc")
    List<RequestOffer> findPending(@Param("donorId") Long donorId, @Param("status") OfferStatus status,
                                   @Param("requestStatus") RequestStatus requestStatus, @Param("today") LocalDate today);

    /** Every offer sent for the requests of the hospital owned by this user. */
    @Query("select o from RequestOffer o join fetch o.request r join fetch o.donor "
            + "where r.hospital.owner.id = :ownerId order by o.createdAt desc")
    List<RequestOffer> findByHospitalOwner(@Param("ownerId") Long ownerId);
}