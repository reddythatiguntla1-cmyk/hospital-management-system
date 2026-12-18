package com.hospital.hospital_management_sysytem.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.Map;

import org.junit.jupiter.api.Test;

class DatabaseEnvironmentPostProcessorTest {

    private Map<String, Object> resolve(Map<String, String> env) {
        return DatabaseEnvironmentPostProcessor.resolve(env::get);
    }

    @Test
    void nothingConfiguredYieldsNoProperties() {
        assertThat(resolve(Map.of())).isEmpty();
    }

    @Test
    void parsesDatabaseUrlWithEncodedCredentials() {
        Map<String, Object> p = resolve(Map.of("DATABASE_URL", "postgres://hms%40user:p%3Ass@db-internal:5433/hospital?sslmode=require"));
        assertThat(p.get("spring.datasource.url")).isEqualTo("jdbc:postgresql://db-internal:5433/hospital?sslmode=require");
        assertThat(p.get("spring.datasource.username")).isEqualTo("hms@user");
        assertThat(p.get("spring.datasource.password")).isEqualTo("p:ss");
    }

    @Test
    void databaseUrlDefaultsPortAndExplicitCredentialsOverride() {
        Map<String, Object> p = resolve(Map.of("DATABASE_URL", "postgresql://u:p@host/db", "DB_USERNAME", "other", "DB_PASSWORD", "secret"));
        assertThat(p.get("spring.datasource.url")).isEqualTo("jdbc:postgresql://host:5432/db");
        assertThat(p.get("spring.datasource.username")).isEqualTo("other");
        assertThat(p.get("spring.datasource.password")).isEqualTo("secret");
    }

    @Test
    void buildsUrlFromSeparateVariables() {
        Map<String, Object> p = resolve(Map.of("DB_HOST", "pg", "DB_NAME", "hospital", "DB_USERNAME", "u", "DB_PASSWORD", "x", "DB_SSLMODE", "require"));
        assertThat(p.get("spring.datasource.url")).isEqualTo("jdbc:postgresql://pg:5432/hospital?sslmode=require");
        assertThat(p.get("spring.datasource.username")).isEqualTo("u");
    }

    @Test
    void explicitJdbcUrlWins() {
        Map<String, Object> p = resolve(Map.of("DB_URL", "jdbc:postgresql://a:1/b", "DATABASE_URL", "postgres://u:p@c/d"));
        assertThat(p.get("spring.datasource.url")).isEqualTo("jdbc:postgresql://a:1/b");
    }

    @Test
    void readsLiteralPlaceholderTemplatesWithoutResolvingThem() {
        org.springframework.mock.env.MockEnvironment env = new org.springframework.mock.env.MockEnvironment()
                .withProperty("DB_HOST", "${{db.PRIVATE_HOST}}");
        // Environment.getProperty would throw here; the raw read must not.
        assertThat(DatabaseEnvironmentPostProcessor.rawProperty(env, "DB_HOST")).isEqualTo("${{db.PRIVATE_HOST}}");
    }

    @Test
    void unresolvedPlaceholderGivesClearErrorWithoutLeakingSecrets() {
        Map<String, String> env = Map.of("DB_HOST", "pg", "DB_NAME", "hospital",
                "DB_USERNAME", "${{db.POSTGRES_USER}}", "DB_PASSWORD", "x");
        assertThatThrownBy(() -> resolve(env)).isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("DB_USERNAME").hasMessageContaining("unresolved placeholder");
        assertThatThrownBy(() -> resolve(Map.of("DB_HOST", "pg", "DB_NAME", "h", "DB_PASSWORD", "${secret}")))
                .hasMessageNotContaining("secret}");
    }

    @Test
    void rejectsInvalidInput() {
        assertThatThrownBy(() -> resolve(Map.of("DATABASE_URL", "mysql://u:p@h/d"))).isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> resolve(Map.of("DB_HOST", "h"))).isInstanceOf(IllegalStateException.class);
    }
}
