package com.vrbenefits.authorizer.interfaces.rest;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.vrbenefits.authorizer.infrastructure.idempotency.IdempotencyFilter;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class IdempotencyIntegrationTest extends MySQLIntegrationTestBase {

    @Autowired MockMvc mockMvc;
    @Autowired ObjectMapper objectMapper;

    @Test
    void shouldReturnSameResponseForRepeatedRequestWithSameKey() throws Exception {
        var key = UUID.randomUUID().toString();
        var body = Map.of("numeroCartao", "7777888899990000", "senha", "1234");
        var json = objectMapper.writeValueAsString(body);

        var first = mockMvc.perform(post("/cartoes")
                        .header(IdempotencyFilter.IDEMPOTENCY_KEY_HEADER, key)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isCreated())
                .andReturn();

        var second = mockMvc.perform(post("/cartoes")
                        .header(IdempotencyFilter.IDEMPOTENCY_KEY_HEADER, key)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isCreated())
                .andReturn();

        assertThat(first.getResponse().getContentAsString())
                .isEqualTo(second.getResponse().getContentAsString());
    }

    @Test
    void shouldProcessNormallyWithoutIdempotencyKey() throws Exception {
        var body = Map.of("numeroCartao", "8888999900001111", "senha", "1234");

        mockMvc.perform(post("/cartoes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isCreated());
    }

    @Test
    void shouldReturnBadRequestForBlankIdempotencyKey() throws Exception {
        var body = Map.of("numeroCartao", "1234567890123456", "senha", "1234");

        mockMvc.perform(post("/cartoes")
                        .header(IdempotencyFilter.IDEMPOTENCY_KEY_HEADER, "  ")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void shouldIsolateKeysByEndpointPath() throws Exception {
        var key = UUID.randomUUID().toString();

        var cardBody = Map.of("numeroCartao", "0000111122223333", "senha", "4321");
        mockMvc.perform(post("/cartoes")
                        .header(IdempotencyFilter.IDEMPOTENCY_KEY_HEADER, key)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(cardBody)))
                .andExpect(status().isCreated());

        var txBody = Map.of("numeroCartao", "0000111122223333", "senhaCartao", "4321", "valor", 5.00);
        mockMvc.perform(post("/transacoes")
                        .header(IdempotencyFilter.IDEMPOTENCY_KEY_HEADER, key)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(txBody)))
                .andExpect(status().isCreated())
                .andExpect(content().string("OK"));
    }

    @Test
    void shouldHandleConcurrentRequestsWithSameKeyGracefully() throws Exception {
        var key = UUID.randomUUID().toString();
        var body = Map.of("numeroCartao", "3333222211110000", "senha", "9999");
        var json = objectMapper.writeValueAsString(body);

        int threads = 5;
        var latch = new CountDownLatch(threads);
        var created = new AtomicInteger(0);
        var serverErrors = new AtomicInteger(0);
        var executor = Executors.newFixedThreadPool(threads);

        for (int i = 0; i < threads; i++) {
            executor.submit(() -> {
                try {
                    var result = mockMvc.perform(post("/cartoes")
                                    .header(IdempotencyFilter.IDEMPOTENCY_KEY_HEADER, key)
                                    .contentType(MediaType.APPLICATION_JSON)
                                    .content(json))
                            .andReturn();
                    int status = result.getResponse().getStatus();
                    if (status == 201) {
                        created.incrementAndGet();
                    } else if (status >= 500) {
                        serverErrors.incrementAndGet();
                    }
                } catch (Exception ignored) {
                } finally {
                    latch.countDown();
                }
            });
        }

        latch.await();
        executor.shutdown();

        // At least one request must succeed in creating the card
        assertThat(created.get()).isGreaterThanOrEqualTo(1);
        // No request should produce a 5xx — concurrent duplicates must return 422
        assertThat(serverErrors.get()).isEqualTo(0);
    }
}
