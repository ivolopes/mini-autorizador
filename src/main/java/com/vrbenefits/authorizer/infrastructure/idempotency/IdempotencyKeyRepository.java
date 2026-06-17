package com.vrbenefits.authorizer.infrastructure.idempotency;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Optional;

public interface IdempotencyKeyRepository extends JpaRepository<IdempotencyKeyJpaEntity, Long> {

    @Query("SELECT i FROM IdempotencyKeyJpaEntity i WHERE i.idempotencyKey = :key AND i.requestPath = :path AND i.expiresAt > :now")
    Optional<IdempotencyKeyJpaEntity> findActiveByKeyAndPath(
            @Param("key") String key,
            @Param("path") String path,
            @Param("now") Instant now);

    @Modifying
    @Query("DELETE FROM IdempotencyKeyJpaEntity i WHERE i.expiresAt <= :now")
    void deleteExpired(@Param("now") Instant now);
}
