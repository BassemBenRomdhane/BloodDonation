package tn.blooddonation.service;

import java.time.LocalDate;
import java.time.Period;
import java.time.format.DateTimeParseException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tn.blooddonation.dto.DonorProfileDto;
import tn.blooddonation.entity.DonorProfile;
import tn.blooddonation.entity.User;
import tn.blooddonation.exception.ApiException;
import tn.blooddonation.repository.DonorProfileRepository;
import tn.blooddonation.repository.UserRepository;

/** US03 - the donor's profile (blood group, birth date, gender, location, availability). */
@Service
public class DonorService {
    // ASSUMPTION: the spec only says "allowed range"; 18-65 is the usual donation range (same as the mobile app).
    public static final int MIN_AGE = 18;
    public static final int MAX_AGE = 65;

    private final DonorProfileRepository profiles;
    private final UserRepository users;

    public DonorService(DonorProfileRepository profiles, UserRepository users) {
        this.profiles = profiles; this.users = users;
    }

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

        User user = users.findById(userId).orElseThrow(() -> ApiException.unauthorized("Authentication required."));
        DonorProfile p = profiles.findByUserId(userId).orElseGet(() -> new DonorProfile(user));
        p.setBloodGroup(dto.bloodGroup());
        p.setBirthDate(birth);
        p.setGender(dto.gender());
        p.setLatitude(dto.latitude());
        p.setLongitude(dto.longitude());
        p.setAvailable(dto.available() == null || dto.available());
        p.touch();
        return DonorProfileDto.of(profiles.save(p));
    }
}
