package com.capvedu.util;

import java.util.regex.Pattern;

public final class EmailValidator {
    private static final Pattern EMAIL = Pattern.compile(
            "^[A-Z0-9._%+-]+@[A-Z0-9.-]+\\.[A-Z]{2,63}$",
            Pattern.CASE_INSENSITIVE
    );

    private EmailValidator() {}

    public static boolean isValid(String value) {
        return value != null && value.length() <= 254 && EMAIL.matcher(value.trim()).matches();
    }
}
