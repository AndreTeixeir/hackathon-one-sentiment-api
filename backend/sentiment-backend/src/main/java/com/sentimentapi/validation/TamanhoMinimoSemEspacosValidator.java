package com.sentimentapi.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

/**
 * Valida {@link TamanhoMinimoSemEspacos} com {@link String#strip()}, que
 * retira os espaços em branco do início e do fim do texto.
 */
public class TamanhoMinimoSemEspacosValidator implements ConstraintValidator<TamanhoMinimoSemEspacos, String> {

    private int minimo;

    @Override
    public void initialize(TamanhoMinimoSemEspacos anotacao) {
        this.minimo = anotacao.value();
    }

    @Override
    public boolean isValid(String texto, ConstraintValidatorContext contexto) {
        if (texto == null || texto.isBlank()) {
            return true;
        }
        return texto.strip().length() >= minimo;
    }
}
