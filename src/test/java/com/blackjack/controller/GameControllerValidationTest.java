package com.blackjack.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class GameControllerValidationTest {
    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void action_shouldReturn400_whenActionIsMissing() throws Exception {
        String token = registerAndGetToken("miss_" + System.nanoTime(), "secret123");
        long gameId = createGameAndGetId(token);

        mockMvc.perform(post("/games/{id}/actions", gameId)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.fieldErrors.action").exists());
    }

    @Test
    void action_shouldReturn400_whenActionEnumIsInvalid() throws Exception {
        String token = registerAndGetToken("badenum_" + System.nanoTime(), "secret123");
        long gameId = createGameAndGetId(token);

        mockMvc.perform(post("/games/{id}/actions", gameId)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"action\":\"DOUBLE\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
                .andExpect(jsonPath("$.fieldErrors.action").exists());
    }

    @Test
    void action_shouldReturn404_whenGameNotBelongsToUser() throws Exception {
        String alice = registerAndGetToken("alice_" + System.nanoTime(), "secret123");
        String bob = registerAndGetToken("bob_" + System.nanoTime(), "secret123");

        long gameId = createGameAndGetId(alice);

        mockMvc.perform(post("/games/{id}/actions", gameId)
                        .header("Authorization", "Bearer " + bob)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"action\":\"HIT\"}"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("NOT_FOUND"));
    }

    private String registerAndGetToken(String username, String password) throws Exception {
        String email = username + "@mail.test";

        MvcResult result = mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"username":"%s","email":"%s","password":"%s"}
                                """.formatted(username, email, password)))
                .andExpect(status().isOk())
                .andReturn();

        JsonNode json = objectMapper.readTree(result.getResponse().getContentAsString());
        String token = json.path("token").asText(null);
        assertNotNull(token);
        return token;
    }

    private long createGameAndGetId(String token) throws Exception {
        MvcResult result = mockMvc.perform(post("/games")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andReturn();

        JsonNode json = objectMapper.readTree(result.getResponse().getContentAsString());
        return json.path("gameId").asLong();
    }
}
