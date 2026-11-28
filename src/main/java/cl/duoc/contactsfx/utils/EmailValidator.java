package cl.duoc.contactsfx.utils;

import java.util.regex.Pattern;

/**
 * Valida el formato de direcciones de correo electrónico.
 */
public class EmailValidator {
    /**
     * Patrón simplificado: parte local, {@code @}, dominio y un TLD de al menos dos letras.
     * Cubre los casos comunes, pero no implementa todo el estándar RFC 5322.
     * Se compila una sola vez porque compilar una expresión regular es costoso.
     */
    private static final Pattern EMAIL_PATTERN =
            Pattern.compile("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");

    /**
     * Constructor privado: es una clase de utilidad y no debe instanciarse.
     */
    private EmailValidator() {
    }

    /**
     * Indica si un texto tiene formato de correo electrónico.
     *
     * @param email Texto a validar.
     * @return {@code true} si no es {@code null} y cumple el patrón; {@code false} en caso contrario.
     */
    public static boolean isValid(String email) {
        return email != null &&
                EMAIL_PATTERN.matcher(email).matches();
    }
}
