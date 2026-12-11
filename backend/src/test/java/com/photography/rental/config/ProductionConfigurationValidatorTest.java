package com.photography.rental.config;

import org.junit.jupiter.api.Test;
import org.springframework.mock.env.MockEnvironment;

import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ProductionConfigurationValidatorTest {

    @Test
    void validProductionConfigurationStarts() {
        ProductionConfigurationValidator validator = validator(Map.of());

        assertThatCode(validator::afterPropertiesSet).doesNotThrowAnyException();
    }

    @Test
    void optionalFrontendDirectoryMayBeMissingForIndependentNginx() {
        ProductionConfigurationValidator validator = validator(
                "app.web.frontend-dist", ""
        );

        assertThatCode(validator::afterPropertiesSet).doesNotThrowAnyException();
    }

    @Test
    void optionalCorsMayBeMissingWhenCrossOriginIsDisabled() {
        ProductionConfigurationValidator validator = validator(
                "app.cors.allowed-origin-patterns", ""
        );

        assertThatCode(validator::afterPropertiesSet).doesNotThrowAnyException();
    }

    @Test
    void missingUploadDirectoryIsRejected() {
        ProductionConfigurationValidator validator = validator(
                "app.upload.path", ""
        );

        assertThatThrownBy(validator::afterPropertiesSet)
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("UPLOAD_DIR");
    }

    @Test
    void blankUploadDirectoryIsRejected() {
        ProductionConfigurationValidator validator = validator(
                "app.upload.path", "   "
        );

        assertThatThrownBy(validator::afterPropertiesSet)
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("UPLOAD_DIR");
    }

    @Test
    void relativeUploadDirectoryIsRejected() {
        ProductionConfigurationValidator validator = validator(
                "app.upload.path", "../uploads/"
        );

        assertThatThrownBy(validator::afterPropertiesSet)
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("UPLOAD_DIR");
    }

    @Test
    void traversalUploadDirectoryIsRejected() {
        ProductionConfigurationValidator validator = validator(
                "app.upload.path", absoluteDirectory("safe", "..", "uploads")
        );

        assertThatThrownBy(validator::afterPropertiesSet)
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("UPLOAD_DIR");
    }

    @Test
    void configuredFrontendDirectoryMustNotBeBlank() {
        ProductionConfigurationValidator validator = validator(
                "app.web.frontend-dist", "  "
        );

        assertThatThrownBy(validator::afterPropertiesSet)
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("FRONTEND_DIST_DIR");
    }

    @Test
    void validProductionFrontendDirectoryStarts() {
        ProductionConfigurationValidator validator = validator(
                "app.web.frontend-dist", absoluteDirectory("frontend", "dist")
        );

        assertThatCode(validator::afterPropertiesSet).doesNotThrowAnyException();
    }

    @Test
    void corsListContainingBlankOriginIsRejected() {
        ProductionConfigurationValidator validator = validator(
                "app.cors.allowed-origin-patterns",
                "https://app.example/ ,  , https://admin.example/"
        );

        assertThatThrownBy(validator::afterPropertiesSet)
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("blank origin");
    }

    @Test
    void corsOriginWithoutSchemeIsRejected() {
        ProductionConfigurationValidator validator = validator(
                "app.cors.allowed-origin-patterns", "app.example"
        );

        assertThatThrownBy(validator::afterPropertiesSet)
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("invalid origin");
    }

    @Test
    void corsWildcardOriginIsRejected() {
        ProductionConfigurationValidator validator = validator(
                "app.cors.allowed-origin-patterns", "*"
        );

        assertThatThrownBy(validator::afterPropertiesSet)
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("invalid origin");
    }

    @Test
    void validProductionCorsListStarts() {
        ProductionConfigurationValidator validator = validator(
                "app.cors.allowed-origin-patterns",
                "https://app.example/ , https://admin.example/"
        );

        assertThatCode(validator::afterPropertiesSet).doesNotThrowAnyException();
    }

    @Test
    void missingDatabasePasswordIsRejected() {
        ProductionConfigurationValidator validator = validator(
                "jdbc:mysql://db.example/photography_rental",
                "rental_app",
                "",
                "9f8e7d6c5b4a39281706f5e4d3c2b1a0-production-secret"
        );

        assertThatThrownBy(validator::afterPropertiesSet)
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("DB_PASSWORD");
    }

    @Test
    void missingJwtSecretIsRejected() {
        ProductionConfigurationValidator validator = validator(
                "jdbc:mysql://db.example/photography_rental",
                "rental_app",
                "a-production-only-database-password",
                ""
        );

        assertThatThrownBy(validator::afterPropertiesSet)
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("JWT_SECRET");
    }

    @Test
    void developmentDatabasePasswordIsRejectedInProduction() {
        ProductionConfigurationValidator validator = validator(
                "jdbc:mysql://db.example/photography_rental",
                "rental_app",
                "123456",
                "9f8e7d6c5b4a39281706f5e4d3c2b1a0-production-secret"
        );

        assertThatThrownBy(validator::afterPropertiesSet)
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("development default");
    }

    @Test
    void developmentJwtSecretIsRejectedInProduction() {
        ProductionConfigurationValidator validator = validator(
                "jdbc:mysql://db.example/photography_rental",
                "rental_app",
                "a-production-only-database-password",
                "local-dev-only-jwt-secret-change-before-prod-32bytes"
        );

        assertThatThrownBy(validator::afterPropertiesSet)
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("development default");
    }

    @Test
    void shortJwtSecretIsRejectedInProduction() {
        ProductionConfigurationValidator validator = validator(
                "jdbc:mysql://db.example/photography_rental",
                "rental_app",
                "a-production-only-database-password",
                "too-short"
        );

        assertThatThrownBy(validator::afterPropertiesSet)
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("at least 32 bytes");
    }

    private ProductionConfigurationValidator validator(
            String url,
            String username,
            String password,
            String jwtSecret) {
        MockEnvironment environment = new MockEnvironment()
                .withProperty("spring.datasource.url", url)
                .withProperty("spring.datasource.username", username)
                .withProperty("spring.datasource.password", password)
                .withProperty("app.jwt.secret", jwtSecret);
        return new ProductionConfigurationValidator(environment);
    }

    private ProductionConfigurationValidator validator(String key, String value) {
        return validator(Map.of(key, value));
    }

    private ProductionConfigurationValidator validator(Map<String, String> overrides) {
        MockEnvironment environment = new MockEnvironment()
                .withProperty("spring.datasource.url", "jdbc:mysql://db.example/photography_rental")
                .withProperty("spring.datasource.username", "rental_app")
                .withProperty("spring.datasource.password", "a-production-only-database-password")
                .withProperty("app.jwt.secret", "9f8e7d6c5b4a39281706f5e4d3c2b1a0-production-secret")
                .withProperty("app.upload.path", absoluteDirectory("uploads"));
        overrides.forEach(environment::withProperty);
        return new ProductionConfigurationValidator(environment);
    }

    private static String absoluteDirectory(String first, String... more) {
        Path base = Paths.get(System.getProperty("user.dir"), first);
        return base.resolve(Paths.get("", more))
                .toAbsolutePath()
                .toString();
    }
}
