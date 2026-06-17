package com.vrbenefits.authorizer.interfaces.rest;

import com.vrbenefits.authorizer.application.AuthorizeTransactionUseCase;
import com.vrbenefits.authorizer.application.GetTransactionHistoryUseCase;
import com.vrbenefits.authorizer.application.commands.AuthorizeTransactionCommand;
import com.vrbenefits.authorizer.infrastructure.idempotency.IdempotencyFilter;
import com.vrbenefits.authorizer.interfaces.rest.dto.TransactionHistoryResponse;
import com.vrbenefits.authorizer.interfaces.rest.dto.TransactionRequest;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/transacoes")
public class TransactionController {

    private final AuthorizeTransactionUseCase authorizeTransactionUseCase;
    private final GetTransactionHistoryUseCase getTransactionHistoryUseCase;

    public TransactionController(AuthorizeTransactionUseCase authorizeTransactionUseCase,
                                  GetTransactionHistoryUseCase getTransactionHistoryUseCase) {
        this.authorizeTransactionUseCase = authorizeTransactionUseCase;
        this.getTransactionHistoryUseCase = getTransactionHistoryUseCase;
    }

    @PostMapping
    public ResponseEntity<String> authorize(@Valid @RequestBody TransactionRequest request,
                                             HttpServletRequest httpRequest) {
        var command = new AuthorizeTransactionCommand(
                request.numeroCartao(),
                request.senhaCartao(),
                request.valor(),
                resolveClientIp(httpRequest),
                truncateUserAgent(httpRequest.getHeader("User-Agent")),
                httpRequest.getHeader(IdempotencyFilter.IDEMPOTENCY_KEY_HEADER)
        );
        authorizeTransactionUseCase.execute(command);
        return ResponseEntity.status(HttpStatus.CREATED).body("OK");
    }

    @GetMapping("/{numeroCartao}")
    public ResponseEntity<Page<TransactionHistoryResponse>> history(
            @PathVariable String numeroCartao,
            @PageableDefault(size = 20, sort = "createdAt") Pageable pageable) {
        var page = getTransactionHistoryUseCase.execute(numeroCartao, pageable);
        return ResponseEntity.ok(page);
    }

    private String resolveClientIp(HttpServletRequest request) {
        var forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return forwarded.split(",")[0].trim();
        }
        var realIp = request.getHeader("X-Real-IP");
        if (realIp != null && !realIp.isBlank()) {
            return realIp.trim();
        }
        return request.getRemoteAddr();
    }

    private String truncateUserAgent(String userAgent) {
        if (userAgent == null) return null;
        return userAgent.length() <= 512 ? userAgent : userAgent.substring(0, 512);
    }
}
