package tn.blooddonation.donor.service;

import java.time.LocalDate;
import java.time.Period;
import java.time.format.DateTimeParseException;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.blooddonation.common.dto.DonorProfileInternalDto;
import tn.blooddonation.common.exception.ApiException;
import tn.blooddonation.donor.dto.DonorProfileDto;
import tn.blooddonation.donor.entity.DonorProfile;
import tn.blooddonation.donor.repository.DonorProfileRepository;

/** US03 - the donor's profile (blood group, birth date, gender, location, availability). */
@Service
public class DonorService {
    // ASSUMPTION: the spec only says "allowed range"; 18-65 is the usual donation range (same as the mobile app).
    public static final int MIN_AGE = 18;
    public static final int MAX_AGE = 65;

    private final DonorProfileRepository profiles;

    public DonorService(DonorProfileRepository profiles) { this.profiles = profiles; }

    @Transactional(readOnly = true)
    public DonorProfileDto get(Long userId) {
        return profiles.findByUserId(userId).map(DonorProfileDto::of)
                .orElseThrow(() -> ApiException.notFound("Profile not created yet."));
    }

    @Transactional
    public DonorProfileDto save(Long userId, DonorProfileDto dto) {
        LocalDate birth;
        try {
            birth = LocalDate.parse(dto.birthDate());
        } catch (DateTimeParseException e) {
            throw ApiException.badRequest("Invalid date of birth (expected yyyy-MM-dd).");
        }
        LocalDate today = LocalDate.now();
        if (birth.isAfter(today)) throw ApiException.badRequest("Date of birth cannot be in the future.");
        int age = Period.between(birth, today).getYears();
        if (age < MIN_AGE || age > MAX_AGE)
            throw ApiException.badRequest("Donors must be between " + MIN_AGE + " and " + MAX_AGE + " years old.");
        if (dto.latitude() < -90 || dto.latitude() > 90 || dto.longitude() < -180 || dto.longitude() > 180)
            throw ApiException.badRequest("Invalid location.");

        // the gateway already verified that the account exists and is active
        DonorProfile p = profiles.findByUserId(userId).orElseGet(() -> new DonorProfile(userId));
        p.setBloodGroup(dto.bloodGroup());
        p.setBirthDate(birth);
        p.setGender(dto.gender());
        p.setLatitude(dto.latitude());
        p.setLongitude(dto.longitude());
        p.setAvailable(dto.available() == null || dto.available());
        p.touch();
        return DonorProfileDto.of(profiles.save(p));
    }

    // ---- used by request-service (/internal/donors)
    @Transactional(readOnly = true)
    public List<DonorProfileInternalDto> dispatchable() {
        return profiles.findDispatchable().stream().map(DonorService::internal).toList();
    }

    @Transactional(readOnly = true)
    public List<DonorProfileInternalDto> byUsers(List<Long> userIds) {
        return profiles.findByUserIdIn(userIds).stream().map(DonorService::internal).toList();
    }

    @Transactional
    public void deleteByUser(Long userId) { profiles.deleteByUserId(userId); }

    private static DonorProfileInternalDto internal(DonorProfile p) {
                return new DonorProfileInternalDto(p.getUserId(), p.getBloodGroup(), p.getLatitude(), p.getLongitude(), p.isAvailable(), p.getGender());
    }
}
