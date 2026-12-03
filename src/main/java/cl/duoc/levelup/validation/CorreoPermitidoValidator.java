package cl.duoc.levelup.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

import java.util.List;

public class CorreoPermitidoValidator implements ConstraintValidator<CorreoPermitido, String> {

    public static final List<String> DOMINIOS = List.of("@duoc.cl", "@profesor.duoc.cl", "@gmail.com");

    @Override
    public boolean isValid(String valor, ConstraintValidatorContext ctx) {
        if (valor == null || valor.isBlank()) return true;
        String v = valor.trim().toLowerCase();
        return DOMINIOS.stream().anyMatch(v::endsWith);
    }

    /** Correos Duoc (alumnos y profesores) tienen 20 % de descuento de por vida. */
    public static boolean esCorreoDuoc(String correo) {
        if (correo == null) return false;
        String c = correo.trim().toLowerCase();
        return c.endsWith("@duoc.cl") || c.endsWith("@profesor.duoc.cl");
    }
}
