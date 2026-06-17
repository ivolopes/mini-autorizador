package com.vrbenefits.authorizer.interfaces.rest;

import com.vrbenefits.authorizer.application.CreateCardUseCase;
import com.vrbenefits.authorizer.application.GetCardBalanceUseCase;
import com.vrbenefits.authorizer.application.commands.CreateCardCommand;
import com.vrbenefits.authorizer.interfaces.rest.dto.BalanceResponse;
import com.vrbenefits.authorizer.interfaces.rest.dto.CreateCardRequest;
import com.vrbenefits.authorizer.interfaces.rest.dto.CreateCardResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/cartoes")
public class CardController {

    private final CreateCardUseCase createCardUseCase;
    private final GetCardBalanceUseCase getCardBalanceUseCase;

    public CardController(CreateCardUseCase createCardUseCase, GetCardBalanceUseCase getCardBalanceUseCase) {
        this.createCardUseCase = createCardUseCase;
        this.getCardBalanceUseCase = getCardBalanceUseCase;
    }

    @PostMapping
    public ResponseEntity<CreateCardResponse> createCard(@Valid @RequestBody CreateCardRequest request) {
        var command = new CreateCardCommand(request.numeroCartao(), request.senha());
        var result = createCardUseCase.execute(command);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(new CreateCardResponse(result.cardNumber(), result.password()));
    }

    @GetMapping("/{numeroCartao}")
    public ResponseEntity<BalanceResponse> getBalance(@PathVariable String numeroCartao) {
        var balance = getCardBalanceUseCase.execute(numeroCartao);
        return ResponseEntity.ok(new BalanceResponse(balance));
    }
}
