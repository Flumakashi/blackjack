package com.blackjack.controller;

import com.blackjack.entity.Game;
import com.blackjack.entity.User;
import com.blackjack.game.GameStatus;
import com.blackjack.repository.GameRepository;
import com.blackjack.repository.UserRepository;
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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class GameStateErrorTest {
    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private GameRepository gameRepository;

    @Test
    void get_shouldReturn500GameStateError_whenStateJsonIsCorrupted() throws Exception {
        String username = "broken_get_" + System.nanoTime();
        String token = registerAndGetToken(username, "secret123");
        User user = userRepository.findByUsername(username).orElseThrow();

        Game broken = gameRepository.save(Game.builder()
                .userId(user.getId())
                .status(GameStatus.IN_PROGRESS)
                .stateJson("{not-valid-json")
                .build());

        mockMvc.perform(get("/games/{id}", broken.getId())
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.code").value("GAME_STATE_ERROR"));
    }

    @Test
    void action_shouldReturn500GameStateError_whenStateJsonIsCorrupted() throws Exception {
        String username = "broken_act_" + System.nanoTime();
        String token = registerAndGetToken(username, "secret123");
        User user = userRepository.findByUsername(username).orElseThrow();

        Game broken = gameRepository.save(Game.builder()
                .userId(user.getId())
                .status(GameStatus.IN_PROGRESS)
                .stateJson("{not-valid-json")
                .build());

        mockMvc.perform(post("/games/{id}/actions", broken.getId())
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"action\":\"HIT\"}"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.code").value("GAME_STATE_ERROR"));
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
}
