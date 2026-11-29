package tn.blooddonation.request.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import tn.blooddonation.common.enums.Urgency;
import tn.blooddonation.request.entity.BloodRequest;

/** Background jobs: waves of alerts, offer timeout and automatic closing of expired requests. */
@Component
public class RequestScheduler {
    private static final Logger log = LoggerFactory.getLogger(RequestScheduler.class);
    private final OfferService offers;
    private final BloodRequestService requests;
    private final int offerTimeoutMinutes;
    private final int normalWaveMinutes, urgentWaveMinutes, criticalWaveMinutes;

    public RequestScheduler(OfferService offers, BloodRequestService requests,
                            @Value("${app.offer-timeout-minutes:30}") int offerTimeoutMinutes,
                            @Value("${app.wave-minutes.normal:15}") int normalWaveMinutes,
                            @Value("${app.wave-minutes.urgent:5}") int urgentWaveMinutes,
                            @Value("${app.wave-minutes.critical:2}") int criticalWaveMinutes) {
        this.offers = offers; this.requests = requests; this.offerTimeoutMinutes = offerTimeoutMinutes;
        this.normalWaveMinutes = normalWaveMinutes;
        this.urgentWaveMinutes = urgentWaveMinutes;
        this.criticalWaveMinutes = criticalWaveMinutes;
    }

    /** Every open request gets a new wave of alerts until its donations are confirmed; the more urgent, the shorter the wait. */
    @Scheduled(initialDelay = 20000, fixedDelayString = "${app.wave-check-ms:60000}")
    public void sendNextWaves() {
        for (BloodRequest r : requests.openRequests()) {
            try { // one request failing (e.g. donor-service down) must not block the others
                if (!offers.waveDue(r.getId(), waveMinutesFor(r.getUrgency()))) continue;
                int n = offers.dispatchWave(r);
                if (n > 0) log.info("Request {}: new wave, {} donor(s) alerted", r.getId(), n);
            } catch (RuntimeException e) {
                log.warn("Wave for request {} failed: {}", r.getId(), e.getMessage());
            }
        }
    }

    /** Minutes between two waves: CRITICAL < URGENT < NORMAL (configurable in application.properties). */
    private int waveMinutesFor(Urgency urgency) {
        return switch (urgency) {
            case CRITICAL -> criticalWaveMinutes;
            case URGENT -> urgentWaveMinutes;
            default -> normalWaveMinutes;
        };
    }

    @Scheduled(fixedDelayString = "${app.offer-check-ms:60000}")
    public void expireStaleOffers() {
        try {
            int n = offers.expireStale(offerTimeoutMinutes);
            if (n > 0) log.info("{} unanswered offer(s) expired", n);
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