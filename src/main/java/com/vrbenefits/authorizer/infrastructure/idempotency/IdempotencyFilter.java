package com.vrbenefits.authorizer.infrastructure.idempotency;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.util.ContentCachingResponseWrapper;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

@Component
@Order(1)
public class IdempotencyFilter extends OncePerRequestFilter {

    private static final Logger log = LoggerFactory.getLogger(IdempotencyFilter.class);
    public static final String IDEMPOTENCY_KEY_HEADER = "Idempotency-Key";

    private final IdempotencyService idempotencyService;

    public IdempotencyFilter(IdempotencyService idempotencyService) {
        this.idempotencyService = idempotencyService;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !HttpMethod.POST.matches(request.getMethod())
                || request.getHeader(IDEMPOTENCY_KEY_HEADER) == null;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {

        var idempotencyKey = request.getHeader(IDEMPOTENCY_KEY_HEADER);
        var requestPath = request.getRequestURI();

        if (idempotencyKey.isBlank() || idempotencyKey.length() > 255) {
            response.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
            response.getWriter().write("{\"error\":\"Invalid Idempotency-Key header\"}");
            return;
        }

        var stored = idempotencyService.findStoredResponse(idempotencyKey, requestPath);
        if (stored.isPresent()) {
            log.debug("Replaying idempotent response for key={} path={}", idempotencyKey, requestPath);
            replayResponse(response, stored.get());
            return;
        }

        var wrappedResponse = new ContentCachingResponseWrapper(response);
        chain.doFilter(request, wrappedResponse);

        var body = new String(wrappedResponse.getContentAsByteArray(), StandardCharsets.UTF_8);
        var contentType = wrappedResponse.getContentType();

        idempotencyService.store(idempotencyKey, requestPath, wrappedResponse.getStatus(), body, contentType);

        wrappedResponse.copyBodyToResponse();
    }

    private void replayResponse(HttpServletResponse response, IdempotencyService.StoredResponse stored)
            throws IOException {
        response.setStatus(stored.status());
        if (stored.contentType() != null) {
            response.setContentType(stored.contentType());
        }
        if (stored.body() != null && !stored.body().isBlank()) {
            response.getWriter().write(stored.body());
        }
    }
}
