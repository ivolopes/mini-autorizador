package com.vrbenefits.authorizer.infrastructure.persistence;

import com.vrbenefits.authorizer.domain.card.Card;
import com.vrbenefits.authorizer.domain.card.CardNumber;
import com.vrbenefits.authorizer.domain.card.CardRepository;
import com.vrbenefits.authorizer.domain.card.Money;
import org.springframework.stereotype.Component;

import java.util.Optional;

@Component
public class CardRepositoryAdapter implements CardRepository {

    private final SpringDataCardRepository jpaRepository;

    public CardRepositoryAdapter(SpringDataCardRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    @Override
    public Card save(Card card) {
        var entity = toEntity(card);
        var saved = jpaRepository.save(entity);
        return toDomain(saved);
    }

    @Override
    public Optional<Card> findByCardNumber(CardNumber cardNumber) {
        return jpaRepository.findByCardNumber(cardNumber.value()).map(this::toDomain);
    }

    @Override
    public boolean existsByCardNumber(CardNumber cardNumber) {
        return jpaRepository.existsByCardNumber(cardNumber.value());
    }

    @Override
    public boolean deductBalance(CardNumber cardNumber, Money amount) {
        int rows = jpaRepository.deductBalance(cardNumber.value(), amount.value());
        return rows > 0;
    }

    private CardJpaEntity toEntity(Card card) {
        return new CardJpaEntity(
                card.getCardNumber().value(),
                card.getPasswordHash(),
                card.getBalance().value()
        );
    }

    private Card toDomain(CardJpaEntity entity) {
        return new Card(
                new CardNumber(entity.getCardNumber()),
                entity.getPasswordHash(),
                Money.of(entity.getBalance())
        );
    }
}
