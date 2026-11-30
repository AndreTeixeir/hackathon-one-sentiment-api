package com.sentimentapi.controller;

import com.sentimentapi.dto.DsServiceHealth;
import com.sentimentapi.service.DatabaseHealthChecker;
import com.sentimentapi.service.DsServiceClient;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/**
 * Controller para verificação de saúde da aplicação.
 */
@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
@Tag(name = "Health", description = "Endpoints para verificação de saúde")
public class HealthController {

    private final DsServiceClient dsServiceClient;
    private final DatabaseHealthChecker databaseHealthChecker;

    /**
     * Verifica a saúde da aplicação e de suas dependências (DS Service e banco).
     *
     * <ul>
     *   <li>{@code UP} (200): DS Service com o modelo real carregado e banco respondendo;</li>
     *   <li>{@code DEGRADED} (200): DS Service em fallback heurístico e banco respondendo;</li>
     *   <li>{@code DOWN} (503): DS Service inacessível ou banco inacessível.</li>
     * </ul>
     */
    @GetMapping("/health")
    @Operation(
            summary = "Verificar saúde da aplicação",
            description = "Retorna o status da aplicação e de suas dependências (DS Service e banco de dados). "
                    + "UP: modelo real carregado e banco respondendo. "
                    + "DEGRADED: DS Service em fallback heurístico e banco respondendo. "
                    + "DOWN: DS Service ou banco inacessível."
    )
    @ApiResponses(value = {
            @ApiResponse(responseCode = "200", description = "Aplicação UP ou DEGRADED"),
            @ApiResponse(responseCode = "503", description = "Aplicação DOWN: DS Service ou banco inacessível")
    })
    public ResponseEntity<Map<String, Object>> health() {
        Optional<DsServiceHealth> dsHealth = dsServiceClient.getHealth();
        boolean bancoNoAr = databaseHealthChecker.isUp();

        String status = statusGeral(dsHealth, bancoNoAr);

        Map<String, Object> health = new HashMap<>();
        health.put("status", status);
        health.put("service", "sentiment-backend");

        Map<String, Object> dependencies = new HashMap<>();
        dependencies.put("ds-service", buildDsServiceStatus(dsHealth));
        dependencies.put("database", Map.of("status", bancoNoAr ? "UP" : "DOWN"));
        health.put("dependencies", dependencies);

        HttpStatus httpStatus = "DOWN".equals(status) ? HttpStatus.SERVICE_UNAVAILABLE : HttpStatus.OK;
        return ResponseEntity.status(httpStatus).body(health);
    }

    private static String statusGeral(Optional<DsServiceHealth> dsHealth, boolean bancoNoAr) {
        if (dsHealth.isEmpty() || !bancoNoAr) {
            return "DOWN";
        }
        DsServiceHealth h = dsHealth.get();
        boolean modeloReal = "model".equals(h.getMode()) && Boolean.TRUE.equals(h.getModelLoaded());
        return modeloReal ? "UP" : "DEGRADED";
    }

    /**
     * Propaga o modo de operação do DS Service (modelo real ou fallback
     * heurístico) para quem consulta /api/v1/health — sem isso não há como
     * saber de fora se a API está classificando de verdade.
     */
    private Map<String, Object> buildDsServiceStatus(Optional<DsServiceHealth> dsHealth) {
        Map<String, Object> status = new HashMap<>();

        if (dsHealth.isEmpty()) {
            status.put("status", "DOWN");
            return status;
        }

        DsServiceHealth h = dsHealth.get();
        status.put("status", "UP");
        status.put("mode", h.getMode());
        status.put("model_loaded", h.getModelLoaded());
        status.put("model_version", h.getModelVersion());
        status.put("fallback_reason", h.getFallbackReason());
        return status;
    }
}
