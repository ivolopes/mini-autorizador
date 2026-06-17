package com.vrbenefits.authorizer.application;

import com.vrbenefits.authorizer.application.commands.CreateCardCommand;
import com.vrbenefits.authorizer.application.exception.CardAlreadyExistsException;
import com.vrbenefits.authorizer.application.results.CreateCardResult;
import com.vrbenefits.authorizer.domain.card.Card;
import com.vrbenefits.authorizer.domain.card.CardNumber;
import com.vrbenefits.authorizer.domain.card.CardRepository;
import com.vrbenefits.authorizer.infrastructure.security.PasswordHasher;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CreateCardUseCase {

    private static final Logger log = LoggerFactory.getLogger(CreateCardUseCase.class);

    private final CardRepository cardRepository;
    private final PasswordHasher passwordHasher;

    public CreateCardUseCase(CardRepository cardRepository, PasswordHasher passwordHasher) {
        this.cardRepository = cardRepository;
        this.passwordHasher = passwordHasher;
    }

    @Transactional
    public CreateCardResult execute(CreateCardCommand command) {
        var cardNumber = new CardNumber(command.cardNumber());

        if (cardRepository.existsByCardNumber(cardNumber)) {
            log.warn("Attempt to create duplicate card: {}", command.cardNumber());
            throw new CardAlreadyExistsException(command.cardNumber(), command.password());
        }

        var passwordHash = passwordHasher.hash(command.password());
        var card = new Card(cardNumber, passwordHash);
        try {
            cardRepository.save(card);
        } catch (DataIntegrityViolationException e) {
            log.warn("Attempt to create duplicate card (concurrent): {}", command.cardNumber());
            throw new CardAlreadyExistsException(command.cardNumber(), command.password());
        }

        log.info("Card created successfully: {}", command.cardNumber());
        return new CreateCardResult(command.cardNumber(), command.password());
    }
}
