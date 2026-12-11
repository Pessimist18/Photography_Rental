package com.photography.rental.config;

import org.junit.jupiter.api.Test;
import org.springframework.boot.env.YamlPropertySourceLoader;
import org.springframework.core.env.PropertySource;
import org.springframework.core.io.ClassPathResource;

import java.io.IOException;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class ConfigurationProfileTest {

    private final YamlPropertySourceLoader loader = new YamlPropertySourceLoader();

    @Test
    void commonConfigurationUsesDevelopmentProfileByDefault() throws IOException {
        PropertySource<?> common = load("application.yml");

        assertThat(common.getProperty("spring.profiles.default")).isEqualTo("dev");
        assertThat(common.getProperty("spring.datasource.password")).isNull();
        assertThat(common.getProperty("app.jwt.secret")).isNull();
        assertThat(common.getProperty("mybatis-plus.configuration.log-impl")).isNull();
    }

    @Test
    void developmentProfileKeepsLocalConvenienceDefaults() throws IOException {
        PropertySource<?> dev = load("application-dev.yml");

        assertThat(dev.getProperty("spring.datasource.password")).isEqualTo("${DB_PASSWORD:123456}");
        assertThat(dev.getProperty("mybatis-plus.configuration.log-impl"))
                .isEqualTo("org.apache.ibatis.logging.stdout.StdOutImpl");
        assertThat(dev.getProperty("app.jwt.secret"))
                .isEqualTo("${JWT_SECRET:local-dev-only-jwt-secret-change-before-prod-32bytes}");
    }

    @Test
    void productionProfileRequiresSecretsAndDisablesSqlStdout() throws IOException {
        PropertySource<?> prod = load("application-prod.yml");

        assertThat(prod.getProperty("spring.datasource.url")).isEqualTo("${DB_URL}");
        assertThat(prod.getProperty("spring.datasource.password")).isEqualTo("${DB_PASSWORD}");
        assertThat(prod.getProperty("app.jwt.secret")).isEqualTo("${JWT_SECRET}");
        assertThat(prod.getProperty("mybatis-plus.configuration.log-impl"))
                .isEqualTo("org.apache.ibatis.logging.nologging.NoLoggingImpl");
    }

    private PropertySource<?> load(String resource) throws IOException {
        List<PropertySource<?>> sources = loader.load(
                resource,
                new ClassPathResource(resource)
        );
        assertThat(sources).hasSize(1);
        return sources.get(0);
    }
}
