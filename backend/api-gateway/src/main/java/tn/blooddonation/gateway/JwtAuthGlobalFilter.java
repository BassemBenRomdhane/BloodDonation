package tn.blooddonation.gateway;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Optional;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.core.Ordered;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

/**
 * Single place where the JWT is checked (it used to be the JwtAuthFilter of the monolith).
 * 1. identity headers sent by the client are always removed (they cannot be forged);
 * 2. /api/auth/login, /api/auth/register and /api/auth/refresh are public;
 * 3. everything else needs "Authorization: Bearer ..." of an ACTIVE user, then the identity is forwarded to
 *    the target service in X-User-* headers together with the shared secret X-Internal-Key.
 */
@Component
public class JwtAuthGlobalFilter implements GlobalFilter, Ordered {
    private static final Logger log = LoggerFactory.getLogger(JwtAuthGlobalFilter.class);
    private static final Set<String> PUBLIC_PATHS = Set.of("/api/auth/login", "/api/auth/register", "/api/auth/refresh");

    private final JwtVerifier jwt;
    private final AuthInfoClient authInfo;
    private final String internalKey;

    public JwtAuthGlobalFilter(JwtVerifier jwt, AuthInfoClient authInfo, @Value("${app.internal.key}") String internalKey) {
        this.jwt = jwt; this.authInfo = authInfo; this.internalKey = internalKey;
    }

    @Override
    public int getOrder() { return -1; }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        ServerHttpRequest req = exchange.getRequest();
        String path = req.getURI().getPath();

        // never trust identity headers coming from outside
        ServerHttpRequest.Builder builder = req.mutate().headers(h -> {
            h.remove("X-User-Id"); h.remove("X-User-Role"); h.remove("X-User-Email"); h.remove("X-User-Name");
            h.set("X-Internal-Key", internalKey);
        });

        if (req.getMethod() == HttpMethod.OPTIONS || PUBLIC_PATHS.contains(path)) {
            return chain.filter(exchange.mutate().request(builder.build()).build());
        }
        if (path.startsWith("/internal/")) { // service-to-service only, never from outside
            return reject(exchange, HttpStatus.NOT_FOUND, "Not found.");
        }

        String header = req.getHeaders().getFirst(HttpHeaders.AUTHORIZATION);
        if (header == null || !header.startsWith("Bearer ")) {
            return reject(exchange, HttpStatus.UNAUTHORIZED, "Authentication required.");
        }
        Long userId = jwt.userId(header.substring(7));
        if (userId == null) return reject(exchange, HttpStatus.UNAUTHORIZED, "Authentication required.");

        return authInfo.activeUser(userId)
                .map(Optional::of)
                .defaultIfEmpty(Optional.empty())
                .flatMap(opt -> {
                    if (opt.isEmpty()) return reject(exchange, HttpStatus.UNAUTHORIZED, "Authentication required.");
                    AuthInfoClient.AuthInfo u = opt.get();
                    ServerHttpRequest forwarded = builder.headers(h -> {
                        h.set("X-User-Id", String.valueOf(u.id()));
                        h.set("X-User-Role", u.role());
                        h.set("X-User-Email", u.email() == null ? "" : u.email());
                        h.set("X-User-Name", URLEncoder.encode(u.fullName() == null ? "" : u.fullName(), StandardCharsets.UTF_8));
                    }).build();
                    return chain.filter(exchange.mutate().request(forwarded).build());
                })
                .onErrorResume(IllegalStateException.class, e -> {
                    log.error("Cannot verify the user: {}", e.getMessage());
                    return reject(exchange, HttpStatus.SERVICE_UNAVAILABLE, "Authentication service unavailable. Try again later.");
                });
    }

    private static Mono<Void> reject(ServerWebExchange exchange, HttpStatus status, String message) {
        var res = exchange.getResponse();
        res.setStatusCode(status);
        res.getHeaders().setContentType(MediaType.APPLICATION_JSON);
        byte[] body = ("{\"status\":" + status.value() + ",\"message\":\"" + message + "\"}").getBytes(StandardCharsets.UTF_8);
        DataBuffer buffer = res.bufferFactory().wrap(body);
        return res.writeWith(Mono.just(buffer));
    }
}
