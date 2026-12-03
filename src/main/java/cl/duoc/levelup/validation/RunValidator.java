package cl.duoc.levelup.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

public class RunValidator implements ConstraintValidator<RunValido, String> {

    @Override
    public boolean isValid(String valor, ConstraintValidatorContext ctx) {
        if (valor == null || valor.isBlank()) return true; // de eso se encarga @NotBlank
        return esValido(valor);
    }

    public static boolean esValido(String valor) {
        String v = valor.trim().toUpperCase();
        if (!v.matches("^\\d{6,8}[\\dK]$")) return false;
        String cuerpo = v.substring(0, v.length() - 1);
        char dv = v.charAt(v.length() - 1);
        return calcularDv(cuerpo) == dv;
    }

    /** Dígito verificador: cada dígito (de derecha a izquierda) se multiplica por 2,3,4,5,6,7,2,3... */
    public static char calcularDv(String cuerpo) {
        int suma = 0;
        int multiplo = 2;
        for (int i = cuerpo.length() - 1; i >= 0; i--) {
            suma += Character.getNumericValue(cuerpo.charAt(i)) * multiplo;
            multiplo = multiplo == 7 ? 2 : multiplo + 1;
        }
        int resto = 11 - (suma % 11);
        if (resto == 11) return '0';
        if (resto == 10) return 'K';
        return Character.forDigit(resto, 10);
    }
}
