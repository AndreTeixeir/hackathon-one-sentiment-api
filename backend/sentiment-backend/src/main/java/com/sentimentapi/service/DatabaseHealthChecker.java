package com.sentimentapi.service;

import jakarta.annotation.PreDestroy;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.Duration;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

/**
 * Verifica se o banco responde, com tempo limite de 2 segundos no total.
 *
 * <p>A consulta roda numa thread própria porque {@code getConnection()} pode
 * esperar pelo pool até o {@code connection-timeout} (20 s ou mais) antes de
 * {@code isValid} entrar em ação. Esgotado o tempo, a consulta é cancelada
 * com interrupção, o que libera a thread que esperava pelo pool.</p>
 */
@Component
@Slf4j
public class DatabaseHealthChecker {

    static final Duration TEMPO_LIMITE = Duration.ofSeconds(2);

    private final DataSource dataSource;
    private final ExecutorService executor = Executors.newSingleThreadExecutor(tarefa -> {
        Thread thread = new Thread(tarefa, "database-health");
        thread.setDaemon(true);
        return thread;
    });

    public DatabaseHealthChecker(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    /**
     * @return {@code true} se o banco respondeu dentro do tempo limite;
     *         {@code false} em falha ou tempo esgotado, sem lançar exceção
     */
    public boolean isUp() {
        Future<Boolean> consulta = executor.submit(this::consultaBanco);
        try {
            return consulta.get(TEMPO_LIMITE.toMillis(), TimeUnit.MILLISECONDS);
        } catch (TimeoutException e) {
            consulta.cancel(true);
            log.warn("Banco não respondeu em {} ms", TEMPO_LIMITE.toMillis());
            return false;
        } catch (ExecutionException e) {
            log.warn("Banco indisponível: {}", e.getCause() != null ? e.getCause().getMessage() : e.getMessage());
            return false;
        } catch (InterruptedException e) {
            consulta.cancel(true);
            Thread.currentThread().interrupt();
            return false;
        }
    }

    private boolean consultaBanco() throws SQLException {
        try (Connection conexao = dataSource.getConnection()) {
            return conexao.isValid((int) TEMPO_LIMITE.toSeconds());
        }
    }

    @PreDestroy
    void encerrar() {
        executor.shutdownNow();
    }
}
