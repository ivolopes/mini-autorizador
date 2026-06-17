package com.vrbenefits.authorizer.infrastructure.idempotency;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.Optional;

@Service
public class IdempotencyService {

    private static final Logger log = LoggerFactory.getLogger(IdempotencyService.class);

    private final IdempotencyKeyRepository repository;
    private final Duration ttl;

    public IdempotencyService(IdempotencyKeyRepository repository,
                               @Value("${app.idempotency.ttl:PT24H}") Duration ttl) {
        this.repository = repository;
        this.ttl = ttl;
    }

    @Transactional(readOnly = true)
    public Optional<StoredResponse> findStoredResponse(String idempotencyKey, String requestPath) {
        return repository.findActiveByKeyAndPath(idempotencyKey, requestPath, Instant.now())
                .map(e -> new StoredResponse(e.getResponseStatus(), e.getResponseBody(), e.getResponseType()));
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void store(String idempotencyKey, String requestPath,
                      int responseStatus, String responseBody, String responseType) {
        try {
            var entity = new IdempotencyKeyJpaEntity(
                    idempotencyKey, requestPath, responseStatus, responseBody,
                    responseType, Instant.now().plus(ttl));
            repository.save(entity);
        } catch (DataIntegrityViolationException e) {
            // Concurrent request already stored the key — safe to ignore
            log.debug("Idempotency key already stored by concurrent request: {}", idempotencyKey);
        }
    }

    @Scheduled(cron = "0 0 * * * *")
    @Transactional
    public void purgeExpired() {
        repository.deleteExpired(Instant.now());
        log.debug("Purged expired idempotency keys");
    }

    public record StoredResponse(int status, String body, String contentType) {}
}
