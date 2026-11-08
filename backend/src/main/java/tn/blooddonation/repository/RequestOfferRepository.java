package tn.blooddonation.repository;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import tn.blooddonation.entity.RequestOffer;

public interface RequestOfferRepository extends JpaRepository<RequestOffer, Long> {
    /** Donors who were already asked for this request (never asked twice). */
    @Query("select o.donor.id from RequestOffer o where o.request.id = :requestId")
    List<Long> findDonorIdsByRequestId(@Param("requestId") Long requestId);
}