package com.capvedu.config;

import com.capvedu.util.EnvironmentLoader;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;

public record AppConfig(
        String environment,
        int port,
        String basePath,
        List<String> allowedOrigins,
        boolean demoAuthEnabled,
        String jwtSecret,
        String jwtIssuer,
        Duration accessTokenDuration,
        Duration refreshTokenDuration,
        int bcryptCost,
        String dbUrl,
        String dbUser,
        String dbPassword,
        int dbPoolMax,
        int dbPoolMin,
        long dbConnectionTimeoutMs,
        String fileStorage,
        Path uploadDirectory,
        long maxReceiptBytes,
        String awsRegion,
        String s3Bucket,
        String s3Prefix
) {
    public static AppConfig fromEnvironment() {
        loadDotEnvFiles();

        String basePath = EnvironmentLoader.get("APP_BASE_PATH", "/api/v1").trim();
        if (!basePath.startsWith("/")) {
            basePath = "/" + basePath;
        }
        if (basePath.endsWith("/")) {
            basePath = basePath.substring(0, basePath.length() - 1);
        }

        return new AppConfig(
                EnvironmentLoader.get("APP_ENV", "local"),
                EnvironmentLoader.getInt("APP_PORT", 8080),
                basePath,
                EnvironmentLoader.getCsv("APP_FRONTEND_ORIGINS", "http://127.0.0.1:5500,http://localhost:5500"),
                EnvironmentLoader.getBoolean("APP_DEMO_AUTH_ENABLED", true),
                EnvironmentLoader.require("JWT_SECRET"),
                EnvironmentLoader.get("JWT_ISSUER", "capv-edu-web"),
                Duration.ofMinutes(EnvironmentLoader.getLong("JWT_ACCESS_MINUTES", 30)),
                Duration.ofDays(EnvironmentLoader.getLong("JWT_REFRESH_DAYS", 7)),
                EnvironmentLoader.getInt("BCRYPT_COST", 12),
                EnvironmentLoader.get("DB_URL", "jdbc:mysql://localhost:3306/capv_edu"),
                EnvironmentLoader.get("DB_USER", "capv_app"),
                EnvironmentLoader.get("DB_PASSWORD", ""),
                EnvironmentLoader.getInt("DB_POOL_MAX", 10),
                EnvironmentLoader.getInt("DB_POOL_MIN", 2),
                EnvironmentLoader.getLong("DB_CONNECTION_TIMEOUT_MS", 10000),
                EnvironmentLoader.get("FILE_STORAGE", "local"),
                Path.of(EnvironmentLoader.get("UPLOAD_DIR", "uploads")),
                EnvironmentLoader.getLong("MAX_RECEIPT_BYTES", 5_242_880),
                EnvironmentLoader.get("AWS_REGION", "us-east-1"),
                EnvironmentLoader.get("AWS_S3_RECEIPTS_BUCKET", ""),
                EnvironmentLoader.get("AWS_S3_RECEIPTS_PREFIX", "comprobantes/")
        );
    }

    private static void loadDotEnvFiles() {
        String configuredEnvFile = System.getenv("ENV_FILE");
        if (configuredEnvFile != null && !configuredEnvFile.isBlank()) {
            EnvironmentLoader.loadDotEnv(Path.of(configuredEnvFile.trim()));
        }

        EnvironmentLoader.loadDotEnv(Path.of(".env"));
        loadDotEnvFromUserHome();
        loadDotEnvNextToApplication();
    }

    private static void loadDotEnvFromUserHome() {
        String home = System.getProperty("user.home", "");
        if (!home.isBlank()) {
            EnvironmentLoader.loadDotEnv(Path.of(home, ".env"));
        }
    }

    private static void loadDotEnvNextToApplication() {
        try {
            Path location = Path.of(AppConfig.class.getProtectionDomain().getCodeSource().getLocation().toURI());
            Path directory = Files.isDirectory(location) ? location : location.getParent();
            if (directory != null) {
                EnvironmentLoader.loadDotEnv(directory.resolve(".env"));
            }
        } catch (Exception ignored) {
            // ENV_FILE, current directory and user.home cover the normal deployment paths.
        }
    }
}
