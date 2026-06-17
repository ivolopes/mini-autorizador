package com.vrbenefits.authorizer.application;

import com.vrbenefits.authorizer.application.commands.CreateCardCommand;
import com.vrbenefits.authorizer.application.exception.CardAlreadyExistsException;
import com.vrbenefits.authorizer.domain.card.Card;
import com.vrbenefits.authorizer.domain.card.CardNumber;
import com.vrbenefits.authorizer.domain.card.CardRepository;
import com.vrbenefits.authorizer.infrastructure.security.PasswordHasher;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CreateCardUseCaseTest {

    @Mock CardRepository cardRepository;
    @Mock PasswordHasher passwordHasher;
    @InjectMocks CreateCardUseCase useCase;

    @Test
    void shouldCreateCard() {
        var command = new CreateCardCommand("6549873025634501", "1234");
        when(cardRepository.existsByCardNumber(any())).thenReturn(false);
        when(passwordHasher.hash("1234")).thenReturn("$2a$12$hash");
        when(cardRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        var result = useCase.execute(command);

        assertThat(result.cardNumber()).isEqualTo("6549873025634501");
        assertThat(result.password()).isEqualTo("1234");
        verify(cardRepository).save(any(Card.class));
    }

    @Test
    void shouldThrowWhenCardAlreadyExists() {
        var command = new CreateCardCommand("6549873025634501", "1234");
        when(cardRepository.existsByCardNumber(any())).thenReturn(true);

        assertThatThrownBy(() -> useCase.execute(command))
                .isInstanceOf(CardAlreadyExistsException.class);

        verify(cardRepository, never()).save(any());
    }
}
