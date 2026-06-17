package com.vrbenefits.authorizer.application;

import com.vrbenefits.authorizer.application.exception.CardNotFoundException;
import com.vrbenefits.authorizer.domain.card.CardNumber;
import com.vrbenefits.authorizer.domain.card.CardRepository;
import com.vrbenefits.authorizer.infrastructure.persistence.TransactionJpaEntity;
import com.vrbenefits.authorizer.infrastructure.persistence.TransactionRepository;
import com.vrbenefits.authorizer.interfaces.rest.dto.TransactionHistoryResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class GetTransactionHistoryUseCase {

    private final TransactionRepository transactionRepository;
    private final CardRepository cardRepository;

    public GetTransactionHistoryUseCase(TransactionRepository transactionRepository,
                                         CardRepository cardRepository) {
        this.transactionRepository = transactionRepository;
        this.cardRepository = cardRepository;
    }

    @Transactional(readOnly = true)
    public Page<TransactionHistoryResponse> execute(String cardNumberValue, Pageable pageable) {
        var cardNumber = new CardNumber(cardNumberValue);
        if (!cardRepository.existsByCardNumber(cardNumber)) {
            throw new CardNotFoundException(cardNumberValue);
        }
        return transactionRepository
                .findByCardNumberOrderByCreatedAtDesc(cardNumberValue, pageable)
                .map(this::toResponse);
    }

    private TransactionHistoryResponse toResponse(TransactionJpaEntity e) {
        return new TransactionHistoryResponse(
                e.getId(),
                e.getCardNumber(),
                e.getAmount(),
                e.getStatus().name(),
                e.getDenialReason(),
                e.getBalanceBefore(),
                e.getBalanceAfter(),
                e.getClientIp(),
                e.getUserAgent(),
                e.getIdempotencyKey(),
                e.getCreatedAt()
        );
    }
}
