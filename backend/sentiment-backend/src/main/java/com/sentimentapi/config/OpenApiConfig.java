package com.sentimentapi.config;

import com.sentimentapi.dto.request.SentimentRequest;
import com.sentimentapi.validation.TamanhoMinimoSemEspacos;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.media.Schema;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.lang.reflect.Field;
import java.util.Map;

/**
 * Ajuste da documentação OpenAPI gerada pelo springdoc.
 *
 * <p>O mínimo de caracteres do campo {@code text} é validado por
 * {@link TamanhoMinimoSemEspacos}, anotação que o springdoc não conhece; e o
 * {@code @Size(max = 2000)} do mesmo campo é publicado com {@code minLength: 0},
 * o {@code min} padrão do {@code @Size}. Depois de o esquema ser gerado, este
 * ajuste publica como {@code minLength} de cada campo de {@link SentimentRequest}
 * o valor da sua anotação {@link TamanhoMinimoSemEspacos}.</p>
 */
@Configuration
public class OpenApiConfig {

    @Bean
    public OpenApiCustomizer tamanhoMinimoSemEspacosNaDocumentacao() {
        return openApi -> publicaTamanhoMinimo(openApi, SentimentRequest.class);
    }

    private static void publicaTamanhoMinimo(OpenAPI openApi, Class<?> classe) {
        if (openApi.getComponents() == null || openApi.getComponents().getSchemas() == null) {
            return;
        }
        Schema<?> esquema = openApi.getComponents().getSchemas().get(classe.getSimpleName());
        if (esquema == null || esquema.getProperties() == null) {
            return;
        }
        Map<String, Schema> propriedades = esquema.getProperties();
        for (Field campo : classe.getDeclaredFields()) {
            TamanhoMinimoSemEspacos tamanhoMinimo = campo.getAnnotation(TamanhoMinimoSemEspacos.class);
            Schema<?> propriedade = propriedades.get(campo.getName());
            if (tamanhoMinimo != null && propriedade != null) {
                propriedade.setMinLength(tamanhoMinimo.value());
            }
        }
    }
}
