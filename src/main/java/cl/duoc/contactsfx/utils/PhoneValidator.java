package cl.duoc.contactsfx.utils;

import java.util.regex.Pattern;

/**
 * Valida números de teléfono en formato internacional E.164.
 */
public class PhoneValidator {
    /**
     * Patrón E.164: un {@code +} seguido de 2 a 15 dígitos, donde el primero no puede ser 0.
     * Por ejemplo, {@code +56987654321}. No admite espacios, guiones ni paréntesis.
     */
    private static final Pattern PHONE_PATTERN =
            Pattern.compile("^\\+[1-9]\\d{1,14}$");

    /**
     * Constructor privado: es una clase de utilidad y no debe instanciarse.
     */
    private PhoneValidator() {
    }

    /**
     * Indica si un texto es un número de teléfono en formato E.164.
     *
     * @param phone Texto a validar.
     * @return {@code true} si no es {@code null} y cumple el formato; {@code false} en caso contrario.
     */
    public static boolean isValid(String phone) {
        return phone != null &&
                PHONE_PATTERN.matcher(phone).matches();
    }
}
