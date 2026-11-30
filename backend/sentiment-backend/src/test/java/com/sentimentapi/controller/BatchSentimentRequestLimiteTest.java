package com.sentimentapi.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sentimentapi.dto.request.BatchSentimentRequest;
import com.sentimentapi.dto.request.SentimentRequest;
import com.sentimentapi.dto.response.BatchSentimentResponse;
import com.sentimentapi.service.SentimentService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Collections;
import java.util.List;
import java.util.stream.IntStream;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Tamanho do lote: de 1 a 100 textos por requisição.
 */
@WebMvcTest(SentimentController.class)
class BatchSentimentRequestLimiteTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private SentimentService sentimentService;

    @Test
    @DisplayName("Lote com lista vazia é recusado com 400")
    void loteVazioRecusado() throws Exception {
        mockMvc.perform(post("/api/v1/sentiment/batch")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(loteCom(Collections.emptyList()))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Erro de Validação"))
                .andExpect(jsonPath("$.details[0]").value("A lista de textos não pode estar vazia"));

        verify(sentimentService, never()).analisarBatch(any(BatchSentimentRequest.class));
    }

    @Test
    @DisplayName("Lote com 101 textos é recusado com 400")
    void loteCom101TextosRecusado() throws Exception {
        mockMvc.perform(post("/api/v1/sentiment/batch")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(loteCom(textos(101)))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Erro de Validação"))
                .andExpect(jsonPath("$.details[0]").value("Máximo de 100 textos por requisição"));

        verify(sentimentService, never()).analisarBatch(any(BatchSentimentRequest.class));
    }

    @Test
    @DisplayName("Lote com 100 textos é aceito")
    void loteCom100TextosAceito() throws Exception {
        when(sentimentService.analisarBatch(any(BatchSentimentRequest.class)))
                .thenReturn(BatchSentimentResponse.builder().batchId("lote-teste").total(100).build());

        mockMvc.perform(post("/api/v1/sentiment/batch")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(loteCom(textos(100)))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(100));
    }

    private static BatchSentimentRequest loteCom(List<SentimentRequest> textos) {
        return BatchSentimentRequest.builder().texts(textos).build();
    }

    private static List<SentimentRequest> textos(int quantidade) {
        return IntStream.rangeClosed(1, quantidade)
                .mapToObj(i -> new SentimentRequest("Texto de avaliação número " + i))
                .toList();
    }
}
