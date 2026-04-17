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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class GameControllerTest {
    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void register_shouldReturn200AndToken() throws Exception {
        String username = unique("reg_user");
        String email = username + "@mail.test";

        mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registerBody(username, email, "secret123")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isString())
                .andExpect(jsonPath("$.user.username").value(username));
    }

    @Test
    void createGame_shouldReturn200_forAuthorizedUser() throws Exception {
        String token = registerAndGetToken(unique("alice"), "secret123");

        mockMvc.perform(post("/games")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.gameId").isNumber())
                .andExpect(jsonPath("$.state.gameStatus").exists());
    }

    @Test
    void action_shouldReturn200_forHitAndStand() throws Exception {
        String token = registerAndGetToken(unique("actor"), "secret123");
        long gameId = createGameAndGetId(token);

        mockMvc.perform(post("/games/{id}/actions", gameId)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"action\":\"HIT\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.gameId").value(gameId))
                .andExpect(jsonPath("$.state.gameStatus").exists());

        mockMvc.perform(post("/games/{id}/actions", gameId)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"action\":\"STAND\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.gameId").value(gameId))
                .andExpect(jsonPath("$.state.gameStatus").exists());
    }

    @Test
    void getGame_shouldReturn404_forAnotherUserGame() throws Exception {
        String aliceToken = registerAndGetToken(unique("alice2"), "secret123");
        String bobToken = registerAndGetToken(unique("bob2"), "secret123");
        long gameId = createGameAndGetId(aliceToken);

        mockMvc.perform(get("/games/{id}", gameId)
                        .header("Authorization", "Bearer " + bobToken))
                .andExpect(status().isNotFound());
    }

    @Test
    void gamesEndpoints_shouldRejectWithoutToken() throws Exception {
        mockMvc.perform(post("/games"))
                .andExpect(status().isForbidden());
    }

    private String registerAndGetToken(String username, String password) throws Exception {
        String email = username + "@mail.test";

        MvcResult result = mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registerBody(username, email, password)))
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

    private String registerBody(String username, String email, String password) {
        return """
                {
                  "username": "%s",
                  "email": "%s",
                  "password": "%s"
                }
                """.formatted(username, email, password);
    }

    private String unique(String prefix) {
        return prefix + "_" + System.nanoTime();
    }
}
