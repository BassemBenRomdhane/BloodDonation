package tn.blooddonation.common.dto;

import tn.blooddonation.common.enums.HospitalStatus;

public record HospitalInternalDto(Long id, Long ownerId, String name, String address, String phone,
                                  double latitude, double longitude, HospitalStatus status) {}
