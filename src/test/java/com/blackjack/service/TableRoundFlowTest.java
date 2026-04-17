package com.blackjack.service;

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


import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class TableRoundFlowTest {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void fullRoundFlow_shouldWork() throws Exception {
        String host = registerAndGetToken("host_"+ System.nanoTime());
        String p2 = registerAndGetToken("p2_"+ System.nanoTime());

        long tableId = createTable(host, "Test table", 4);

        mockMvc.perform(post("/tables/{id}/join", tableId)
                .header("Authorization", "Bearer " + host))
                .andExpect(status().isOk());

        mockMvc.perform(post("/tables/{id}/join", tableId)
                        .header("Authorization", "Bearer " + p2))
                .andExpect(status().isOk());

        mockMvc.perform(post("/tables/{id}/rounds/start", tableId)
                        .header("Authorization", "Bearer " + host))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tableId").value(tableId))
                .andExpect(jsonPath("$.status").value("IN_PROGRESS"))
                .andExpect(jsonPath("$.currentTurnUserId").isNumber());

        mockMvc.perform(get("/tables/{id}/rounds/current", tableId)
                        .header("Authorization", "Bearer " + host))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tableId").value(tableId))
                .andExpect(jsonPath("$.status").value("IN_PROGRESS"));

        mockMvc.perform(post("/tables/{id}/rounds/{roundId}/actions/hit", tableId, getCurrentRoundId(tableId, host))
                        .header("Authorization", "Bearer " + host))
                .andExpect(status().isOk());

        mockMvc.perform(post("/tables/{id}/rounds/finish", tableId)
                        .header("Authorization", "Bearer " + host))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tableStatus").value("OPEN"));
    }

    private String registerAndGetToken(String username) throws Exception {
        MvcResult result = mockMvc.perform(post("/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"username":"%s","email":"%s@mail.test","password":"secret123"}
                                """.formatted(username, username)))
                .andExpect(status().isOk())
                .andReturn();

        JsonNode jsonNode = objectMapper.readTree(result.getResponse().getContentAsString());
        return jsonNode.get("token").asText();
    }

    private long createTable(String token, String name, int maxPlayers) throws Exception {
        MvcResult result = mockMvc.perform(post("/tables")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"%s","maxPlayers":%d}
                                """.formatted(name, maxPlayers)))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode jsonNode = objectMapper.readTree(result.getResponse().getContentAsString());
        return jsonNode.get("id").asLong();
    }

    private long getCurrentRoundId(long tableId, String token) throws Exception {
        MvcResult result = mockMvc.perform(get("/tables/{id}/rounds/current", tableId)
                .header("Authorization", "Bearer "+token))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode jsonNode = objectMapper.readTree(result.getResponse().getContentAsString());
        return jsonNode.get("roundId").asLong();
    }
}
