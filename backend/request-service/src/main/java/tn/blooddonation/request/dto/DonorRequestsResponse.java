package tn.blooddonation.request.dto;

import java.util.List;
import tn.blooddonation.common.enums.BloodGroup;

/** Body of GET /api/donor/requests: what the donor was matched on, then the requests. */
public record DonorRequestsResponse(BloodGroup donorBloodGroup, boolean locationKnown,
                                    List<DonorRequestResponse> requests) { }
