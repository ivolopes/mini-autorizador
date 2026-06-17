package com.vrbenefits.authorizer.interfaces.rest;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Map;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class CardControllerIntegrationTest extends MySQLIntegrationTestBase {

    @Autowired MockMvc mockMvc;
    @Autowired ObjectMapper objectMapper;

    @Test
    void shouldCreateCard() throws Exception {
        var body = Map.of("numeroCartao", "1111222233334444", "senha", "1234");

        mockMvc.perform(post("/cartoes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.numeroCartao").value("1111222233334444"))
                .andExpect(jsonPath("$.senha").value("1234"));
    }

    @Test
    void shouldReturn422WhenCardAlreadyExists() throws Exception {
        var body = Map.of("numeroCartao", "2222333344445555", "senha", "1234");

        mockMvc.perform(post("/cartoes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/cartoes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.numeroCartao").value("2222333344445555"));
    }

    @Test
    void shouldGetBalance() throws Exception {
        var body = Map.of("numeroCartao", "3333444455556666", "senha", "1234");
        mockMvc.perform(post("/cartoes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/cartoes/3333444455556666"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.balance").value(500.00));
    }

    @Test
    void shouldReturn404ForNonExistentCard() throws Exception {
        mockMvc.perform(get("/cartoes/9999888877776666"))
                .andExpect(status().isNotFound());
    }
}
