package tn.blooddonation.request;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.scheduling.annotation.EnableScheduling;
import tn.blooddonation.common.client.AuditClient;
import tn.blooddonation.common.client.DonorClient;
import tn.blooddonation.common.client.HospitalClient;
import tn.blooddonation.common.client.UserClient;

/** Blood requests published by hospitals, and the offers sent to donors (matching / dispatch). */
@SpringBootApplication(scanBasePackages = "tn.blooddonation")
@EnableFeignClients(clients = {AuditClient.class, DonorClient.class, HospitalClient.class, UserClient.class})
@EnableScheduling
public class RequestServiceApplication {
    public static void main(String[] args) {
        SpringApplication.run(RequestServiceApplication.class, args);
    }
}
