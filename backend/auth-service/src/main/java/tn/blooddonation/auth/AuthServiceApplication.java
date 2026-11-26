package tn.blooddonation.auth;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;
import tn.blooddonation.common.client.AuditClient;
import tn.blooddonation.common.client.DonorClient;
import tn.blooddonation.common.client.RequestClient;

/** Accounts, login (JWT) and user administration. */
@SpringBootApplication(scanBasePackages = "tn.blooddonation")
@EnableFeignClients(clients = {AuditClient.class, DonorClient.class, RequestClient.class})
public class AuthServiceApplication {
    public static void main(String[] args) {
        SpringApplication.run(AuthServiceApplication.class, args);
    }
}
