package com.hacybeyker.cartera.legacy.customer.domain;

import androidx.annotation.NonNull;

/**
 * Deja el código de cliente como lo espera la empresa. En el recibo suele venir agrupado ("100 200", "100-200") y
 * quien lo copia trae esos separadores: se quitan los espacios, los guiones y los puntos, y los dígitos de otros
 * sistemas de escritura pasan a ASCII. Cualquier otro carácter se conserva, para que lo rechace el formato de la
 * empresa en vez de desaparecer sin aviso.
 */
public final class CustomerCodeNormalizer {

    private static final int DECIMAL = 10;

    private CustomerCodeNormalizer() {
    }

    @NonNull
    public static String normalize(@NonNull String typed) {
        StringBuilder code = new StringBuilder(typed.length());
        int index = 0;
        while (index < typed.length()) {
            int character = typed.codePointAt(index);
            index += Character.charCount(character);
            if (isSeparator(character)) {
                continue;
            }
            if (Character.isDigit(character)) {
                code.append(Character.forDigit(Character.digit(character, DECIMAL), DECIMAL));
            } else {
                code.appendCodePoint(character);
            }
        }
        return code.toString();
    }

    private static boolean isSeparator(int character) {
        return Character.isWhitespace(character)
                || Character.isSpaceChar(character)
                || Character.getType(character) == Character.DASH_PUNCTUATION
                || character == '.';
    }
}
