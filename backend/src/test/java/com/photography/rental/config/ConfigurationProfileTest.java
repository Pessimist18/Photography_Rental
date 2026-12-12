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
    void developmentProfileHasNoDefaultDatabaseCredential() throws IOException {
        PropertySource<?> dev = load("application-dev.yml");

        // 仓库不得携带可用数据库口令：缺省为空，必须由环境变量提供
        assertThat(dev.getProperty("spring.datasource.password")).isEqualTo("${DB_PASSWORD:}");
        assertThat(dev.getProperty("mybatis-plus.configuration.log-impl"))
                .isEqualTo("org.apache.ibatis.logging.stdout.StdOutImpl");
        // JWT 缺省值仅用于本地开箱运行，生产启动会拒绝该占位值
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
