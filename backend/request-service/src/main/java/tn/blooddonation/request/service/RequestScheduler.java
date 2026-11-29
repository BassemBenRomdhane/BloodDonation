package tn.blooddonation.request.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Background jobs: offer timeout (escalation to the next donor) and automatic closing of expired requests. */
@Component
public class RequestScheduler {
    private static final Logger log = LoggerFactory.getLogger(RequestScheduler.class);
    private final OfferService offers;
    private final BloodRequestService requests;
    private final int offerTimeoutMinutes;

    public RequestScheduler(OfferService offers, BloodRequestService requests,
                            @Value("${app.offer-timeout-minutes:30}") int offerTimeoutMinutes) {
        this.offers = offers; this.requests = requests; this.offerTimeoutMinutes = offerTimeoutMinutes;
    }

    @Scheduled(fixedDelayString = "${app.offer-check-ms:60000}")
    public void expireStaleOffers() {
        try {
            int n = offers.expireStale(offerTimeoutMinutes);
            if (n > 0) log.info("{} unanswered offer(s) expired, requests sent to the next donor", n);
        } catch (RuntimeException e) { // e.g. donor-service down: the transaction is rolled back, retried at the next run
            log.warn("Offer timeout job failed: {}", e.getMessage());
        }
    }

    @Scheduled(initialDelay = 30000, fixedDelayString = "${app.expired-check-ms:3600000}")
    public void closeExpiredRequests() {
        try {
            int n = requests.closeExpired();
            if (n > 0) log.info("{} expired request(s) closed", n);
        } catch (RuntimeException e) {
            log.warn("Expired requests job failed: {}", e.getMessage());
        }
    }
}