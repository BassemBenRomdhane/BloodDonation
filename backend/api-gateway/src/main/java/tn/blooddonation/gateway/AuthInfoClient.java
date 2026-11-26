package tn.blooddonation.gateway;

import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

/**
 * Asks auth-service who the user is (role, status). This keeps the old behaviour "a blocked account loses access":
 * only ACTIVE answers are cached, for app.auth-cache-seconds seconds (0 = ask on every request).
 */
@Component
public class AuthInfoClient {
    public record AuthInfo(Long id, String fullName, String email, String role, String status) {}
    private record Cached(AuthInfo info, Instant expires) {}

    private static final int PRUNE_THRESHOLD = 10_000;

    private final WebClient web;
    private final String internalKey;
    private final Duration ttl;
    private final ConcurrentHashMap<Long, Cached> cache = new ConcurrentHashMap<>();

    public AuthInfoClient(@org.springframework.cloud.client.loadbalancer.LoadBalanced WebClient.Builder builder,
                          @Value("${app.internal.key}") String internalKey,
                          @Value("${app.auth-cache-seconds:10}") long cacheSeconds) {
        this.web = builder.baseUrl("http://AUTH-SERVICE").build();
        this.internalKey = internalKey;
        this.ttl = Duration.ofSeconds(cacheSeconds);
    }

    /** Empty when the user does not exist or is not ACTIVE; error when auth-service is unreachable. */
    public Mono<AuthInfo> activeUser(Long id) {
        Cached c = cache.get(id);
        if (c != null && Instant.now().isBefore(c.expires())) return Mono.just(c.info());

        return web.get().uri("/internal/users/{id}", id)
                .header("X-Internal-Key", internalKey)
                .exchangeToMono(resp -> {
                    if (resp.statusCode().is2xxSuccessful()) return resp.bodyToMono(AuthInfo.class);
                    if (resp.statusCode().value() == 404) return resp.releaseBody().then(Mono.<AuthInfo>empty());
                    return resp.releaseBody().then(Mono.<AuthInfo>error(
                            new IllegalStateException("auth-service answered " + resp.statusCode())));
                })
                .filter(info -> "ACTIVE".equals(info.status()))
                .doOnNext(info -> {
                    if (ttl.isZero()) return;
                    if (cache.size() > PRUNE_THRESHOLD) cache.values().removeIf(x -> x.expires().isBefore(Instant.now()));
                    cache.put(id, new Cached(info, Instant.now().plus(ttl)));
                });
    }
}
