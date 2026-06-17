package com.vrbenefits.authorizer.infrastructure.persistence;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TransactionRepository extends JpaRepository<TransactionJpaEntity, Long> {
    Page<TransactionJpaEntity> findByCardNumberOrderByCreatedAtDesc(String cardNumber, Pageable pageable);
}
