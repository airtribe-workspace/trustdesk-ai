package com.trustdesk.web.filter;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.trustdesk.config.TrustDeskProperties;
import com.trustdesk.web.ApiError;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.MDC;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.Set;

@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 20)
public class ApiTokenAuthFilter extends OncePerRequestFilter {
    public static final String HEADER = "X-API-Token";
    private static final Set<String> PUBLIC_PATHS = Set.of("/", "/index.html", "/app.js", "/styles.css", "/favicon.ico",
            "/actuator/health", "/actuator/health/liveness", "/actuator/health/readiness");

    private final byte[] apiToken;
    private final ObjectMapper json;

    public ApiTokenAuthFilter(TrustDeskProperties properties, ObjectMapper json) {
        this.apiToken = properties.apiToken().getBytes(StandardCharsets.UTF_8);
        this.json = json;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return PUBLIC_PATHS.contains(request.getRequestURI());
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String supplied = request.getHeader(HEADER);
        if (supplied != null && MessageDigest.isEqual(apiToken, supplied.getBytes(StandardCharsets.UTF_8))) {
            chain.doFilter(request, response);
            return;
        }
        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        json.writeValue(response.getOutputStream(), new ApiError(Instant.now(), HttpServletResponse.SC_UNAUTHORIZED,
                "Missing or invalid " + HEADER, MDC.get(CorrelationIdFilter.MDC_KEY)));
    }
}
