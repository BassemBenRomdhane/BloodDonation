package tn.blooddonation.donor;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/** Donor profiles (blood group, birth date, gender, location, availability). */
@SpringBootApplication(scanBasePackages = "tn.blooddonation")
public class DonorServiceApplication {
    public static void main(String[] args) {
        SpringApplication.run(DonorServiceApplication.class, args);
    }
}
