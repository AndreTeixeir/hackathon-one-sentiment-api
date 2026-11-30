package com.sentimentapi.exception;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import com.sentimentapi.service.DsServiceClient;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Requisições erradas do cliente respondem com o código HTTP correspondente
 * (404, 405, 400, 415), no formato {@code ErrorResponse}, sem detalhe interno,
 * e ficam no log como WARN. Usa o contexto completo da aplicação para passar
 * pelo mesmo caminho do servidor real.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("dev")
class RequisicaoInvalidaTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private DsServiceClient dsServiceClient;

    private final ListAppender<ILoggingEvent> logs = new ListAppender<>();
    private Logger logger;

    @BeforeEach
    void anexaAppender() {
        logger = (Logger) LoggerFactory.getLogger(GlobalExceptionHandler.class);
        logs.start();
        logger.addAppender(logs);
    }

    @AfterEach
    void removeAppender() {
        logger.detachAppender(logs);
        logs.stop();
    }

    @Test
    @DisplayName("GET em rota inexistente responde 404 no formato de erro da API")
    void rotaInexistenteResponde404() throws Exception {
        confereErroSemDetalhe(mockMvc.perform(get("/rota-que-nao-existe")), 404, "/rota-que-nao-existe")
                .andExpect(content().string(not(containsString("static resource"))));
        confereLogEmWarn();
    }

    @Test
    @DisplayName("GET /robots.txt responde 404 no formato de erro da API")
    void robotsTxtResponde404() throws Exception {
        confereErroSemDetalhe(mockMvc.perform(get("/robots.txt")), 404, "/robots.txt");
        confereLogEmWarn();
    }

    @Test
    @DisplayName("GET numa rota que só aceita POST responde 405 com o cabeçalho Allow")
    void metodoNaoSuportadoResponde405ComAllow() throws Exception {
        confereErroSemDetalhe(mockMvc.perform(get("/api/v1/sentiment")), 405, "/api/v1/sentiment")
                .andExpect(header().string("Allow", containsString("POST")))
                .andExpect(content().string(not(containsString("Request method"))));
        confereLogEmWarn();
    }

    @Test
    @DisplayName("POST com JSON malformado responde 400 no formato de erro da API")
    void jsonMalformadoResponde400() throws Exception {
        confereErroSemDetalhe(mockMvc.perform(post("/api/v1/sentiment")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"text\": \"sem fechar")), 400, "/api/v1/sentiment")
                .andExpect(content().string(not(containsString("JSON parse error"))));
        confereLogEmWarn();
    }

    @Test
    @DisplayName("POST sem corpo responde 400 no formato de erro da API")
    void semCorpoResponde400() throws Exception {
        confereErroSemDetalhe(mockMvc.perform(post("/api/v1/sentiment")
                        .contentType(MediaType.APPLICATION_JSON)), 400, "/api/v1/sentiment")
                .andExpect(content().string(not(containsString("Required request body"))));
        confereLogEmWarn();
    }

    @Test
    @DisplayName("POST com Content-Type text/plain responde 415 no formato de erro da API")
    void tipoDeConteudoNaoSuportadoResponde415() throws Exception {
        confereErroSemDetalhe(mockMvc.perform(post("/api/v1/sentiment")
                        .contentType(MediaType.TEXT_PLAIN)
                        .content("Produto excelente, recomendo")), 415, "/api/v1/sentiment")
                .andExpect(content().string(not(containsString("text/plain"))));
        confereLogEmWarn();
    }

    private ResultActions confereErroSemDetalhe(ResultActions resultado, int statusEsperado, String path)
            throws Exception {
        return resultado
                .andExpect(status().is(statusEsperado))
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.status").value(statusEsperado))
                .andExpect(jsonPath("$.error").isNotEmpty())
                .andExpect(jsonPath("$.message").isNotEmpty())
                .andExpect(jsonPath("$.path").value(path))
                .andExpect(jsonPath("$.details").isEmpty())
                .andExpect(content().string(not(containsString("Exception"))));
    }

    private void confereLogEmWarn() {
        assertThat(logs.list).noneMatch(evento -> evento.getLevel() == Level.ERROR);
        assertThat(logs.list).anyMatch(evento -> evento.getLevel() == Level.WARN);
    }
}
