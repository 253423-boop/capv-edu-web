package com.capvedu.util;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public final class EnvironmentLoader {
    private static final Map<String, String> DOT_ENV = new ConcurrentHashMap<>();

    private EnvironmentLoader() {}

    public static void loadDotEnv(Path path) {
        if (!Files.isRegularFile(path)) {
            return;
        }
        try {
            Files.readAllLines(path).stream()
                    .map(String::trim)
                    .filter(line -> !line.isBlank() && !line.startsWith("#") && line.contains("="))
                    .forEach(line -> {
                        int separator = line.indexOf('=');
                        String key = line.substring(0, separator).trim();
                        String value = line.substring(separator + 1).trim();
                        if ((value.startsWith("\"") && value.endsWith("\""))
                                || (value.startsWith("'") && value.endsWith("'"))) {
                            value = value.substring(1, value.length() - 1);
                        }
                        DOT_ENV.putIfAbsent(key, value);
                    });
        } catch (IOException exception) {
            throw new IllegalStateException("No fue posible leer " + path.toAbsolutePath(), exception);
        }
    }

    public static String get(String key, String defaultValue) {
        String value = System.getenv(key);
        if (value == null || value.isBlank()) {
            value = DOT_ENV.get(key);
        }
        return value == null || value.isBlank() ? defaultValue : value;
    }

    public static String require(String key) {
        String value = get(key, "");
        if (value.isBlank()) {
            throw new IllegalStateException("Falta la variable obligatoria " + key);
        }
        return value;
    }

    public static int getInt(String key, int defaultValue) {
        return Integer.parseInt(get(key, String.valueOf(defaultValue)));
    }

    public static long getLong(String key, long defaultValue) {
        return Long.parseLong(get(key, String.valueOf(defaultValue)));
    }

    public static boolean getBoolean(String key, boolean defaultValue) {
        return Boolean.parseBoolean(get(key, String.valueOf(defaultValue)));
    }

    public static List<String> getCsv(String key, String defaultValue) {
        return Arrays.stream(get(key, defaultValue).split(","))
                .map(String::trim)
                .filter(value -> !value.isBlank())
                .toList();
    }
}
