package com.photography.rental.config;

import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.InitializingBean;
import org.springframework.context.annotation.Profile;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.regex.Pattern;

@Component
@Profile("prod")
@RequiredArgsConstructor
public class ProductionConfigurationValidator implements InitializingBean {

    private static final String DEV_DB_PASSWORD = "123456";
    private static final String DEV_JWT_SECRET =
            "local-dev-only-jwt-secret-change-before-prod-32bytes";
    private static final Pattern CORS_ORIGIN_PATTERN =
            Pattern.compile("^https?://[^/?#]+/?$");

    private final Environment environment;

    @Override
    public void afterPropertiesSet() {
        require("spring.datasource.url", "DB_URL");
        require("spring.datasource.username", "DB_USERNAME");
        require("spring.datasource.password", "DB_PASSWORD");
        require("app.jwt.secret", "JWT_SECRET");

        String databasePassword = value("spring.datasource.password");
        if (DEV_DB_PASSWORD.equals(databasePassword)) {
            throw new IllegalStateException(
                    "Production startup refused: DB_PASSWORD must not use the development default");
        }

        String jwtSecret = value("app.jwt.secret");
        if (jwtSecret.getBytes(StandardCharsets.UTF_8).length < 32) {
            throw new IllegalStateException(
                    "Production startup refused: JWT_SECRET must be at least 32 bytes");
        }
        if (DEV_JWT_SECRET.equals(jwtSecret)) {
            throw new IllegalStateException(
                    "Production startup refused: JWT_SECRET must not use the development default");
        }

        validateDirectory("UPLOAD_DIR", require("app.upload.path", "UPLOAD_DIR"));

        String frontendDist = environment.getProperty("app.web.frontend-dist");
        if (frontendDist != null && !frontendDist.isEmpty()) {
            if (frontendDist.isBlank()) {
                throw new IllegalStateException(
                        "Production startup refused: FRONTEND_DIST_DIR must not be blank");
            }
            validateDirectory("FRONTEND_DIST_DIR", frontendDist.trim());
        }

        String corsOrigins = environment.getProperty("app.cors.allowed-origin-patterns");
        if (corsOrigins == null || corsOrigins.isEmpty()) {
            return;
        }
        validateCorsOrigins(corsOrigins.trim());
    }

    private String require(String propertyName, String environmentVariable) {
        String current = value(propertyName);
        if (current.isBlank()) {
            throw new IllegalStateException(
                    "Production startup refused: " + environmentVariable + " must be configured");
        }
        return current;
    }

    private void validateDirectory(String environmentVariable, String configuredPath) {
        if (configuredPath.indexOf('\0') >= 0) {
            throw new IllegalStateException(
                    "Production startup refused: " + environmentVariable + " is invalid");
        }

        Path path = Paths.get(configuredPath);
        if (!path.isAbsolute()) {
            throw new IllegalStateException(
                    "Production startup refused: "
                            + environmentVariable + " must be an absolute directory path");
        }

        for (Path segment : path) {
            if ("..".equals(segment.toString())) {
                throw new IllegalStateException(
                        "Production startup refused: "
                                + environmentVariable + " must not contain path traversal");
            }
        }

        Path normalized = path.toAbsolutePath().normalize();
        if (normalized.equals(normalized.getRoot())
                || (Files.exists(normalized) && !Files.isDirectory(normalized))) {
            throw new IllegalStateException(
                    "Production startup refused: " + environmentVariable + " is invalid");
        }
    }

    private void validateCorsOrigins(String configuredOrigins) {
        if (configuredOrigins.isBlank()) {
            throw new IllegalStateException(
                    "Production startup refused: CORS_ALLOWED_ORIGINS must not be blank");
        }

        for (String entry : configuredOrigins.split(",", -1)) {
            if (entry.isBlank()) {
                throw new IllegalStateException(
                        "Production startup refused: "
                                + "CORS_ALLOWED_ORIGINS contains a blank origin");
            }

            String origin = entry.trim();
            if (origin.contains("*")
                    || origin.contains("@")
                    || !CORS_ORIGIN_PATTERN.matcher(origin).matches()) {
                throw new IllegalStateException(
                        "Production startup refused: "
                                + "CORS_ALLOWED_ORIGINS contains an invalid origin");
            }

            try {
                if (URI.create(origin).getHost() == null
                        || URI.create(origin).getHost().isBlank()) {
                    throw new IllegalStateException(
                            "Production startup refused: "
                                    + "CORS_ALLOWED_ORIGINS contains an invalid origin");
                }
            } catch (IllegalArgumentException error) {
                throw new IllegalStateException(
                        "Production startup refused: "
                                + "CORS_ALLOWED_ORIGINS contains an invalid origin");
            }
        }
    }

    private String value(String propertyName) {
        String current = environment.getProperty(propertyName);
        return current == null ? "" : current.trim();
    }
}
