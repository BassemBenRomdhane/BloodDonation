package tn.blooddonation.audit;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/** Immutable trail of administrator decisions. */
@SpringBootApplication(scanBasePackages = "tn.blooddonation")
public class AuditServiceApplication {
    public static void main(String[] args) {
        SpringApplication.run(AuditServiceApplication.class, args);
    }
}
