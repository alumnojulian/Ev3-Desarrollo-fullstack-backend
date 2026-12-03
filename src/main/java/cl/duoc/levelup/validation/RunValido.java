package cl.duoc.levelup.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

import java.lang.annotation.*;

/** RUN chileno sin puntos ni guion (7 a 9 caracteres) con dígito verificador correcto (módulo 11). */
@Documented
@Constraint(validatedBy = RunValidator.class)
@Target({ElementType.FIELD, ElementType.PARAMETER, ElementType.RECORD_COMPONENT})
@Retention(RetentionPolicy.RUNTIME)
public @interface RunValido {
    String message() default "El RUN no es válido: escríbelo sin puntos ni guion y revisa el dígito verificador.";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
