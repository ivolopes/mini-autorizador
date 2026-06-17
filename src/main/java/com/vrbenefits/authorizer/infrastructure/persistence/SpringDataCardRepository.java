package com.vrbenefits.authorizer.infrastructure.persistence;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.Optional;

public interface SpringDataCardRepository extends JpaRepository<CardJpaEntity, Long> {

    Optional<CardJpaEntity> findByCardNumber(String cardNumber);

    boolean existsByCardNumber(String cardNumber);

    @Modifying(clearAutomatically = true)
    @Query("UPDATE CardJpaEntity c SET c.balance = c.balance - :amount WHERE c.cardNumber = :cardNumber AND c.balance >= :amount")
    int deductBalance(@Param("cardNumber") String cardNumber, @Param("amount") BigDecimal amount);
}
