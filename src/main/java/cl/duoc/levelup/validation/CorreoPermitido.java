package cl.duoc.levelup.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

import java.lang.annotation.*;

/** Correo con dominio aceptado por la tienda: @duoc.cl, @profesor.duoc.cl o @gmail.com. */
@Documented
@Constraint(validatedBy = CorreoPermitidoValidator.class)
@Target({ElementType.FIELD, ElementType.PARAMETER, ElementType.RECORD_COMPONENT})
@Retention(RetentionPolicy.RUNTIME)
public @interface CorreoPermitido {
    String message() default "Solo se aceptan correos @duoc.cl, @profesor.duoc.cl o @gmail.com.";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
