package com.vrbenefits.authorizer.application;

import com.vrbenefits.authorizer.application.exception.CardNotFoundException;
import com.vrbenefits.authorizer.domain.card.CardNumber;
import com.vrbenefits.authorizer.domain.card.CardRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

@Service
public class GetCardBalanceUseCase {

    private final CardRepository cardRepository;

    public GetCardBalanceUseCase(CardRepository cardRepository) {
        this.cardRepository = cardRepository;
    }

    @Transactional(readOnly = true)
    public BigDecimal execute(String cardNumberValue) {
        var cardNumber = new CardNumber(cardNumberValue);
        var card = cardRepository.findByCardNumber(cardNumber)
                .orElseThrow(() -> new CardNotFoundException(cardNumberValue));
        return card.getBalance().value();
    }
}
