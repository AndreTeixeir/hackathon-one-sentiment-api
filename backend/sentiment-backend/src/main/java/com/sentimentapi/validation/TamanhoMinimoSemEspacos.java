package com.sentimentapi.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * O texto precisa ter pelo menos {@link #value()} caracteres depois de
 * retirados os espaços do início e do fim. Texto nulo ou em branco é
 * considerado válido aqui: essa verificação cabe a {@code @NotBlank}.
 */
@Documented
@Constraint(validatedBy = TamanhoMinimoSemEspacosValidator.class)
@Target({ElementType.FIELD, ElementType.PARAMETER})
@Retention(RetentionPolicy.RUNTIME)
public @interface TamanhoMinimoSemEspacos {

    int value();

    String message() default "O texto deve ter pelo menos {value} caracteres, sem contar os espaços das pontas";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
