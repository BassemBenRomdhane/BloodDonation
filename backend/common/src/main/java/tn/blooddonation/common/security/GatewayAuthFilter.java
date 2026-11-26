package tn.blooddonation.common.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.List;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;
import tn.blooddonation.common.enums.Role;

/**
 * Trust model of the microservices:
 * <ul>
 *   <li>The API gateway validates the JWT, then forwards the identity in X-User-* headers together with the
 *       shared secret X-Internal-Key. Only requests carrying the right key are believed.</li>
 *   <li>Service-to-service (Feign) calls to /internal/** carry the same key and get ROLE_INTERNAL.</li>
 *   <li>The gateway has no route to /internal/**, so those endpoints are not reachable from the Internet.</li>
 * </ul>
 */
public class GatewayAuthFilter extends OncePerRequestFilter {
    public static final String H_KEY = "X-Internal-Key";
    public static final String H_ID = "X-User-Id";
    public static final String H_ROLE = "X-User-Role";
    public static final String H_EMAIL = "X-User-Email";
    public static final String H_NAME = "X-User-Name"; // URL-encoded (names may contain accents)

    private final byte[] key;

    public GatewayAuthFilter(String internalKey) { this.key = internalKey.getBytes(StandardCharsets.UTF_8); }

    @Override
    protected void doFilterInternal(HttpServletRequest req, HttpServletResponse res, FilterChain chain)
            throws ServletException, IOException {
        String sent = req.getHeader(H_KEY);
        if (sent != null && MessageDigest.isEqual(key, sent.getBytes(StandardCharsets.UTF_8))) {
            if (req.getRequestURI().startsWith("/internal/")) {
                SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
                        "internal", null, List.of(new SimpleGrantedAuthority("ROLE_INTERNAL"))));
            } else {
                authenticateUser(req);
            }
        }
        chain.doFilter(req, res);
    }

    private void authenticateUser(HttpServletRequest req) {
        String id = req.getHeader(H_ID), role = req.getHeader(H_ROLE);
        if (id == null || role == null) return;
        try {
            String name = req.getHeader(H_NAME);
            AuthPrincipal p = new AuthPrincipal(Long.valueOf(id), req.getHeader(H_EMAIL), Role.valueOf(role),
                    name == null ? null : URLDecoder.decode(name, StandardCharsets.UTF_8));
            SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken(
                    p, null, List.of(new SimpleGrantedAuthority("ROLE_" + p.role().name()))));
        } catch (IllegalArgumentException ignored) {
            // malformed headers -> stays anonymous -> 401
        }
    }
}
