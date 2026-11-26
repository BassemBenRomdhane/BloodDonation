package tn.blooddonation.hospital;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;
import tn.blooddonation.common.client.AuditClient;
import tn.blooddonation.common.client.UserClient;

/** Hospital registration (US04) and verification by an administrator (US05). */
@SpringBootApplication(scanBasePackages = "tn.blooddonation")
@EnableFeignClients(clients = {AuditClient.class, UserClient.class})
public class HospitalServiceApplication {
    public static void main(String[] args) {
        SpringApplication.run(HospitalServiceApplication.class, args);
    }
}
