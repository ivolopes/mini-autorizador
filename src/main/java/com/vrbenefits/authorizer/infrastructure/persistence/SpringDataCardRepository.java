package com.vrbenefits.authorizer.infrastructure.persistence;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import jakarta.persistence.LockModeType;
import java.util.Optional;

public interface SpringDataCardRepository extends JpaRepository<CardJpaEntity, Long> {

    @Lock(LockModeType.OPTIMISTIC_FORCE_INCREMENT)
    @Query("SELECT c FROM CardJpaEntity c WHERE c.cardNumber = :cardNumber")
    Optional<CardJpaEntity> findByCardNumberWithLock(@Param("cardNumber") String cardNumber);

    Optional<CardJpaEntity> findByCardNumber(String cardNumber);

    boolean existsByCardNumber(String cardNumber);
}
