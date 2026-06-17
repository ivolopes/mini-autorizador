package com.vrbenefits.authorizer.application;

import com.vrbenefits.authorizer.application.commands.AuthorizeTransactionCommand;
import com.vrbenefits.authorizer.application.exception.TransactionDeniedException;
import com.vrbenefits.authorizer.domain.card.AuthorizationFailureReason;
import com.vrbenefits.authorizer.domain.card.CardNumber;
import com.vrbenefits.authorizer.domain.card.CardRepository;
import com.vrbenefits.authorizer.domain.card.Money;
import com.vrbenefits.authorizer.domain.card.PasswordVerifier;
import com.vrbenefits.authorizer.infrastructure.persistence.TransactionJpaEntity;
import com.vrbenefits.authorizer.infrastructure.persistence.TransactionRepository;
import com.vrbenefits.authorizer.infrastructure.persistence.TransactionStatus;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

@Service
public class AuthorizeTransactionUseCase {

    private static final Logger log = LoggerFactory.getLogger(AuthorizeTransactionUseCase.class);

    private final CardRepository cardRepository;
    private final PasswordVerifier passwordVerifier;
    private final TransactionRepository transactionRepository;

    public AuthorizeTransactionUseCase(CardRepository cardRepository,
                                        PasswordVerifier passwordVerifier,
                                        TransactionRepository transactionRepository) {
        this.cardRepository = cardRepository;
        this.passwordVerifier = passwordVerifier;
        this.transactionRepository = transactionRepository;
    }

    @Transactional
    public void execute(AuthorizeTransactionCommand command) {
        var cardNumber = new CardNumber(command.cardNumber());
        var cardOpt = cardRepository.findByCardNumber(cardNumber);

        if (cardOpt.isEmpty()) {
            recordDenied(command, AuthorizationFailureReason.CARTAO_INEXISTENTE, null, null);
            throw new TransactionDeniedException(AuthorizationFailureReason.CARTAO_INEXISTENTE);
        }

        var card = cardOpt.get();
        var balanceBefore = card.getBalance().value();

        if (!passwordVerifier.matches(command.password(), card.getPasswordHash())) {
            log.warn("Transaction denied for card {}: SENHA_INVALIDA", command.cardNumber());
            recordDenied(command, AuthorizationFailureReason.SENHA_INVALIDA, balanceBefore, balanceBefore);
            throw new TransactionDeniedException(AuthorizationFailureReason.SENHA_INVALIDA);
        }

        var transactionAmount = Money.of(command.amount());
        boolean deducted = cardRepository.deductBalance(cardNumber, transactionAmount);

        if (!deducted) {
            log.warn("Transaction denied for card {}: SALDO_INSUFICIENTE", command.cardNumber());
            recordDenied(command, AuthorizationFailureReason.SALDO_INSUFICIENTE, balanceBefore, balanceBefore);
            throw new TransactionDeniedException(AuthorizationFailureReason.SALDO_INSUFICIENTE);
        }

        // Re-read after atomic UPDATE to get the real post-deduction balance
        var balanceAfter = cardRepository.findByCardNumber(cardNumber)
                .map(c -> c.getBalance().value())
                .orElseThrow(() -> new IllegalStateException("Card not found after deduction: " + cardNumber.value()));
        var actualBalanceBefore = balanceAfter.add(command.amount());
        recordApproved(command, actualBalanceBefore, balanceAfter);
        log.info("Transaction approved for card {}: amount={} balanceAfter={}", command.cardNumber(), command.amount(), balanceAfter);
    }

    private void recordApproved(AuthorizeTransactionCommand command,
                                 BigDecimal balanceBefore,
                                 BigDecimal balanceAfter) {
        transactionRepository.save(TransactionJpaEntity.builder()
                .cardNumber(command.cardNumber())
                .amount(command.amount())
                .status(TransactionStatus.APPROVED)
                .balanceBefore(balanceBefore)
                .balanceAfter(balanceAfter)
                .clientIp(command.clientIp())
                .userAgent(truncate(command.userAgent(), 512))
                .idempotencyKey(command.idempotencyKey())
                .build());
    }

    private void recordDenied(AuthorizeTransactionCommand command,
                               AuthorizationFailureReason reason,
                               BigDecimal balanceBefore,
                               BigDecimal balanceAfter) {
        transactionRepository.save(TransactionJpaEntity.builder()
                .cardNumber(command.cardNumber())
                .amount(command.amount())
                .status(TransactionStatus.DENIED)
                .denialReason(reason.name())
                .balanceBefore(balanceBefore)
                .balanceAfter(balanceAfter)
                .clientIp(command.clientIp())
                .userAgent(truncate(command.userAgent(), 512))
                .idempotencyKey(command.idempotencyKey())
                .build());
    }

    private String truncate(String value, int maxLength) {
        if (value == null) return null;
        return value.length() <= maxLength ? value : value.substring(0, maxLength);
    }
}
