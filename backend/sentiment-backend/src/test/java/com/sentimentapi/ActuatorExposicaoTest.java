package com.sentimentapi;

import com.sentimentapi.service.DsServiceClient;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Do Actuator, só o health fica exposto, e sem detalhes das dependências
 * (banco, disco). Os demais endpoints respondem 404.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("dev")
class ActuatorExposicaoTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private DsServiceClient dsServiceClient;

    @Test
    @DisplayName("GET /actuator/health responde 200 só com o status, sem components nem details")
    void healthRespondeSoComStatus() throws Exception {
        mockMvc.perform(get("/actuator/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"))
                .andExpect(jsonPath("$.components").doesNotExist())
                .andExpect(jsonPath("$.details").doesNotExist());
    }

    @Test
    @DisplayName("GET /actuator/metrics responde 404")
    void metricsNaoExposto() throws Exception {
        mockMvc.perform(get("/actuator/metrics"))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("GET /actuator/info responde 404")
    void infoNaoExposto() throws Exception {
        mockMvc.perform(get("/actuator/info"))
                .andExpect(status().isNotFound());
    }
}
