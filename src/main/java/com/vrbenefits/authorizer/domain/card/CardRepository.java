package com.vrbenefits.authorizer.domain.card;

import java.util.Optional;

public interface CardRepository {
    Card save(Card card);
    Optional<Card> findByCardNumber(CardNumber cardNumber);
    boolean existsByCardNumber(CardNumber cardNumber);
    boolean deductBalance(CardNumber cardNumber, Money amount);
}
