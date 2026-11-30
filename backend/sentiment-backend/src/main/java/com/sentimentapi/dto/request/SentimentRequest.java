package com.sentimentapi.dto.request;

import com.sentimentapi.validation.TamanhoMinimoSemEspacos;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * DTO para requisição de análise de sentimento.
 *
 * <p>O mínimo de 3 caracteres vale para o texto sem os espaços das pontas
 * (o ds-service também os retira antes de classificar); o máximo de 2.000
 * vale para o texto como foi enviado.</p>
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SentimentRequest {

    @NotBlank(message = "O campo 'text' é obrigatório")
    @TamanhoMinimoSemEspacos(value = 3, message = "O campo 'text' deve ter entre 3 e 2000 caracteres")
    @Size(max = 2000, message = "O campo 'text' deve ter entre 3 e 2000 caracteres")
    private String text;
}
