package tn.blooddonation.common.security;

import feign.RequestInterceptor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Adds the shared secret to every Feign call so the target service accepts /internal/** requests. */
@Configuration
public class FeignInternalKeyConfig {
    @Bean
    RequestInterceptor internalKeyInterceptor(@Value("${app.internal.key}") String key) {
        return template -> template.header(GatewayAuthFilter.H_KEY, key);
    }
}
