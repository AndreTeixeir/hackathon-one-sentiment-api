package com.sentimentapi.exception;

import com.sentimentapi.dto.response.ErrorResponse;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Handler global para tratamento de exceções da API.
 */
@RestControllerAdvice
@Slf4j
public class GlobalExceptionHandler {

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> handleValidationException(
            MethodArgumentNotValidException ex,
            HttpServletRequest request) {

        List<String> details = ex.getBindingResult().getFieldErrors().stream()
                .map(FieldError::getDefaultMessage)
                .collect(Collectors.toList());

        ErrorResponse error = ErrorResponse.builder()
                .timestamp(LocalDateTime.now())
                .status(HttpStatus.BAD_REQUEST.value())
                .error("Erro de Validação")
                .message("Os dados enviados são inválidos")
                .path(request.getRequestURI())
                .details(details)
                .build();

        log.warn("Erro de validação: {}", details);
        return ResponseEntity.badRequest().body(error);
    }

    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<ErrorResponse> handleNoResourceFound(
            NoResourceFoundException ex,
            HttpServletRequest request) {

        return erroDoCliente(HttpStatus.NOT_FOUND, "Não Encontrado",
                "O recurso solicitado não existe", HttpHeaders.EMPTY, ex, request);
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<ErrorResponse> handleMethodNotSupported(
            HttpRequestMethodNotSupportedException ex,
            HttpServletRequest request) {

        // ex.getHeaders() traz o cabeçalho Allow com os métodos aceitos pela rota.
        return erroDoCliente(HttpStatus.METHOD_NOT_ALLOWED, "Método Não Permitido",
                "O método HTTP não é aceito por este recurso", ex.getHeaders(), ex, request);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErrorResponse> handleMessageNotReadable(
            HttpMessageNotReadableException ex,
            HttpServletRequest request) {

        return erroDoCliente(HttpStatus.BAD_REQUEST, "Requisição Inválida",
                "O corpo da requisição está ausente ou não é um JSON válido", HttpHeaders.EMPTY, ex, request);
    }

    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    public ResponseEntity<ErrorResponse> handleMediaTypeNotSupported(
            HttpMediaTypeNotSupportedException ex,
            HttpServletRequest request) {

        return erroDoCliente(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "Tipo de Mídia Não Suportado",
                "O corpo da requisição deve ser enviado como application/json", HttpHeaders.EMPTY, ex, request);
    }

    @ExceptionHandler(DsServiceException.class)
    public ResponseEntity<ErrorResponse> handleDsServiceException(
            DsServiceException ex,
            HttpServletRequest request) {

        ErrorResponse error = ErrorResponse.builder()
                .timestamp(LocalDateTime.now())
                .status(HttpStatus.SERVICE_UNAVAILABLE.value())
                .error("Serviço Indisponível")
                .message("Erro ao comunicar com o serviço de análise de sentimento")
                .path(request.getRequestURI())
                .details(List.of())
                .build();

        // A mensagem da exceção pode conter o endereço interno do ds-service:
        // o detalhe fica só no log, nunca na resposta.
        log.error("Erro no DS Service: {}", ex.getMessage(), ex);
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(error);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleGenericException(
            Exception ex,
            HttpServletRequest request) {

        ErrorResponse error = ErrorResponse.builder()
                .timestamp(LocalDateTime.now())
                .status(HttpStatus.INTERNAL_SERVER_ERROR.value())
                .error("Erro Interno")
                .message("Ocorreu um erro inesperado no servidor")
                .path(request.getRequestURI())
                .details(List.of())
                .build();

        // Idem: o detalhe fica só no log.
        log.error("Erro inesperado: {}", ex.getMessage(), ex);
        return ResponseEntity.internalServerError().body(error);
    }

    /**
     * Resposta para requisição errada do cliente (rota, método, corpo ou tipo
     * de conteúdo). Não é falha do servidor: o registro fica em WARN, e o texto
     * da exceção vai só para o log.
     */
    private ResponseEntity<ErrorResponse> erroDoCliente(
            HttpStatus status,
            String erro,
            String mensagem,
            HttpHeaders headers,
            Exception ex,
            HttpServletRequest request) {

        ErrorResponse error = ErrorResponse.builder()
                .timestamp(LocalDateTime.now())
                .status(status.value())
                .error(erro)
                .message(mensagem)
                .path(request.getRequestURI())
                .details(List.of())
                .build();

        log.warn("Requisição inválida ({}) em {} {}: {}",
                status.value(), request.getMethod(), request.getRequestURI(), ex.getMessage());
        return ResponseEntity.status(status).headers(headers).body(error);
    }
}
