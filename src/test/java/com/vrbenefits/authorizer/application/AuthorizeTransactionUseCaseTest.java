package com.vrbenefits.authorizer.application;

import com.vrbenefits.authorizer.application.commands.AuthorizeTransactionCommand;
import com.vrbenefits.authorizer.application.exception.TransactionDeniedException;
import com.vrbenefits.authorizer.application.exception.TransactionProcessingException;
import com.vrbenefits.authorizer.domain.card.*;
import com.vrbenefits.authorizer.infrastructure.persistence.TransactionRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.orm.ObjectOptimisticLockingFailureException;

import java.math.BigDecimal;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthorizeTransactionUseCaseTest {

    @Mock CardRepository cardRepository;
    @Mock PasswordVerifier passwordVerifier;
    @Mock TransactionRepository transactionRepository;
    @InjectMocks AuthorizeTransactionUseCase useCase;

    private static final String CARD_NUMBER = "6549873025634501";
    private static final String HASH = "$2a$12$hash";

    private AuthorizeTransactionCommand command(String password, BigDecimal amount) {
        return new AuthorizeTransactionCommand(CARD_NUMBER, password, amount, "127.0.0.1", "JUnit", null);
    }

    @Test
    void shouldApproveTransaction() {
        var card = new Card(new CardNumber(CARD_NUMBER), HASH);
        when(cardRepository.findByCardNumber(any())).thenReturn(Optional.of(card));
        when(passwordVerifier.matches("1234", HASH)).thenReturn(true);
        when(cardRepository.saveAndFlush(any())).thenReturn(card);
        when(transactionRepository.save(any())).thenAnswer(i -> i.getArgument(0));

        assertThatCode(() -> useCase.execute(command("1234", new BigDecimal("10.00"))))
                .doesNotThrowAnyException();

        verify(transactionRepository).save(any());
    }

    @Test
    void shouldThrowAndRecordWhenCardNotFound() {
        when(cardRepository.findByCardNumber(any())).thenReturn(Optional.empty());
        when(transactionRepository.save(any())).thenAnswer(i -> i.getArgument(0));

        assertThatThrownBy(() -> useCase.execute(command("1234", new BigDecimal("10.00"))))
                .isInstanceOf(TransactionDeniedException.class)
                .extracting(e -> ((TransactionDeniedException) e).getReason())
                .isEqualTo(AuthorizationFailureReason.CARTAO_INEXISTENTE);

        verify(transactionRepository).save(any());
    }

    @Test
    void shouldThrowAndRecordWhenPasswordInvalid() {
        var card = new Card(new CardNumber(CARD_NUMBER), HASH);
        when(cardRepository.findByCardNumber(any())).thenReturn(Optional.of(card));
        when(passwordVerifier.matches("wrong", HASH)).thenReturn(false);
        when(transactionRepository.save(any())).thenAnswer(i -> i.getArgument(0));

        assertThatThrownBy(() -> useCase.execute(command("wrong", new BigDecimal("10.00"))))
                .isInstanceOf(TransactionDeniedException.class)
                .extracting(e -> ((TransactionDeniedException) e).getReason())
                .isEqualTo(AuthorizationFailureReason.SENHA_INVALIDA);

        verify(transactionRepository).save(any());
    }

    @Test
    void shouldDenyWithSaldoInsuficienteAfterExhaustingRetriesWhenBalanceIsReallylnsufficient() {
        var card = new Card(new CardNumber(CARD_NUMBER), HASH, Money.of(new BigDecimal("5.00")));
        var ex = new ObjectOptimisticLockingFailureException("Card", null);
        when(cardRepository.findByCardNumber(any())).thenReturn(Optional.of(card));
        when(transactionRepository.save(any())).thenAnswer(i -> i.getArgument(0));

        assertThatThrownBy(() -> useCase.recover(ex, command("1234", new BigDecimal("10.00"))))
                .isInstanceOf(TransactionDeniedException.class)
                .extracting(e -> ((TransactionDeniedException) e).getReason())
                .isEqualTo(AuthorizationFailureReason.SALDO_INSUFICIENTE);

        verify(transactionRepository).save(any());
    }

    @Test
    void shouldThrowProcessingExceptionAfterExhaustingRetriesWhenBalanceIsSufficient() {
        var card = new Card(new CardNumber(CARD_NUMBER), HASH, Money.of(new BigDecimal("500.00")));
        var ex = new ObjectOptimisticLockingFailureException("Card", null);
        when(cardRepository.findByCardNumber(any())).thenReturn(Optional.of(card));

        assertThatThrownBy(() -> useCase.recover(ex, command("1234", new BigDecimal("10.00"))))
                .isInstanceOf(TransactionProcessingException.class);

        verify(transactionRepository, never()).save(any());
    }

    @Test
    void shouldThrowAndRecordWhenInsufficientBalance() {
        var card = new Card(new CardNumber(CARD_NUMBER), HASH, Money.of(new BigDecimal("5.00")));
        when(cardRepository.findByCardNumber(any())).thenReturn(Optional.of(card));
        when(passwordVerifier.matches("1234", HASH)).thenReturn(true);
        when(transactionRepository.save(any())).thenAnswer(i -> i.getArgument(0));

        assertThatThrownBy(() -> useCase.execute(command("1234", new BigDecimal("10.00"))))
                .isInstanceOf(TransactionDeniedException.class)
                .extracting(e -> ((TransactionDeniedException) e).getReason())
                .isEqualTo(AuthorizationFailureReason.SALDO_INSUFICIENTE);

        verify(transactionRepository).save(any());
    }
}
