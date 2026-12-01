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
 * A documentação OpenAPI gerada em {@code /api-docs} informa os limites de
 * tamanho do campo {@code text} de {@code SentimentRequest}, o mesmo esquema
 * usado nos itens do lote.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("dev")
class OpenApiDocumentacaoTest {

    private static final String CAMPO_TEXT = "$.components.schemas.SentimentRequest.properties.text";

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private DsServiceClient dsServiceClient;

    @Test
    @DisplayName("GET /api-docs responde 200")
    void apiDocsResponde200() throws Exception {
        mockMvc.perform(get("/api-docs"))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("O campo text de SentimentRequest informa minLength 3")
    void campoTextInformaTamanhoMinimo() throws Exception {
        mockMvc.perform(get("/api-docs"))
                .andExpect(jsonPath(CAMPO_TEXT + ".minLength").value(3));
    }

    @Test
    @DisplayName("O campo text de SentimentRequest informa maxLength 2000")
    void campoTextInformaTamanhoMaximo() throws Exception {
        mockMvc.perform(get("/api-docs"))
                .andExpect(jsonPath(CAMPO_TEXT + ".maxLength").value(2000));
    }
}
