package com.vrbenefits.authorizer.interfaces.rest;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class TransactionControllerIntegrationTest extends MySQLIntegrationTestBase {

    @Autowired MockMvc mockMvc;
    @Autowired ObjectMapper objectMapper;

    private static final String CARD_NUMBER = "5555666677778888";

    @BeforeEach
    void createCard() throws Exception {
        var body = Map.of("numeroCartao", CARD_NUMBER, "senha", "1234");
        try {
            mockMvc.perform(post("/cartoes")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(body)));
        } catch (Exception ignored) {}
    }

    @Test
    void shouldAuthorizeTransaction() throws Exception {
        var body = Map.of("numeroCartao", CARD_NUMBER, "senhaCartao", "1234", "valor", 10.00);

        mockMvc.perform(post("/transacoes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isCreated())
                .andExpect(content().string("OK"));
    }

    @Test
    void shouldDenyWithInvalidPassword() throws Exception {
        var body = Map.of("numeroCartao", CARD_NUMBER, "senhaCartao", "wrong", "valor", 10.00);

        mockMvc.perform(post("/transacoes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(content().string("SENHA_INVALIDA"));
    }

    @Test
    void shouldDenyForNonExistentCard() throws Exception {
        var body = Map.of("numeroCartao", "9999000011112222", "senhaCartao", "1234", "valor", 10.00);

        mockMvc.perform(post("/transacoes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(content().string("CARTAO_INEXISTENTE"));
    }

    @Test
    void shouldDenyWhenInsufficientBalance() throws Exception {
        var body = Map.of("numeroCartao", CARD_NUMBER, "senhaCartao", "1234", "valor", 600.00);

        mockMvc.perform(post("/transacoes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(content().string("SALDO_INSUFICIENTE"));
    }

    @Test
    void shouldHandleConcurrentTransactionsCorrectly() throws Exception {
        var lowBalanceCard = "4444333322221111";
        var createBody = Map.of("numeroCartao", lowBalanceCard, "senha", "1234");
        mockMvc.perform(post("/cartoes")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(createBody)));

        var drainBody = Map.of("numeroCartao", lowBalanceCard, "senhaCartao", "1234", "valor", 490.00);
        mockMvc.perform(post("/transacoes")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(drainBody)));

        int threads = 2;
        var latch = new CountDownLatch(threads);
        var approved = new AtomicInteger(0);
        var denied = new AtomicInteger(0);
        var executor = Executors.newFixedThreadPool(threads);
        var txBody = Map.of("numeroCartao", lowBalanceCard, "senhaCartao", "1234", "valor", 10.00);
        var txJson = objectMapper.writeValueAsString(txBody);

        for (int i = 0; i < threads; i++) {
            executor.submit(() -> {
                try {
                    var result = mockMvc.perform(post("/transacoes")
                                    .contentType(MediaType.APPLICATION_JSON)
                                    .content(txJson))
                            .andReturn();
                    if (result.getResponse().getStatus() == 201) {
                        approved.incrementAndGet();
                    } else {
                        denied.incrementAndGet();
                    }
                } catch (Exception e) {
                    denied.incrementAndGet();
                } finally {
                    latch.countDown();
                }
            });
        }

        latch.await();
        executor.shutdown();

        assertThat(approved.get()).isEqualTo(1);
        assertThat(denied.get()).isEqualTo(1);
    }
}
