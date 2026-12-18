package com.hospital.hospital_management_sysytem.config;

import java.net.URI;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Function;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.env.EnvironmentPostProcessor;
import org.springframework.core.env.ConfigurableEnvironment;
import org.springframework.core.env.MapPropertySource;
import org.springframework.core.env.PropertySource;

/**
 * Translates deployment-style database variables into spring.datasource.* properties.
 * Precedence: DB_URL (JDBC URL), then DATABASE_URL, then DB_HOST/DB_PORT/DB_NAME.
 * DB_USERNAME / DB_PASSWORD, when set, override credentials embedded in DATABASE_URL.
 * The values are registered with the lowest precedence, so explicit spring.datasource.*
 * properties (for example in tests) still win.
 */
public class DatabaseEnvironmentPostProcessor implements EnvironmentPostProcessor {

    static final String SOURCE_NAME = "hospitalDatabaseEnvironment";

    @Override
    public void postProcessEnvironment(ConfigurableEnvironment env, SpringApplication application) {
        Map<String, Object> props = resolve(name -> rawProperty(env, name));
        if (!props.isEmpty()) {
            env.getPropertySources().addLast(new MapPropertySource(SOURCE_NAME, props));
        }
    }

    /**
     * Reads the value exactly as stored in the first property source that defines it.
     * Environment.getProperty() would also expand ${...} placeholders inside the value, which
     * throws for platform templates such as ${{db.PRIVATE_HOST}} that were not substituted.
     */
    static String rawProperty(ConfigurableEnvironment env, String name) {
        for (PropertySource<?> source : env.getPropertySources()) {
            if (SOURCE_NAME.equals(source.getName())) {
                continue;
            }
            Object value = source.getProperty(name);
            if (value != null) {
                return value.toString();
            }
        }
        return null;
    }

    private static String checked(String name, String value) {
        if (value != null && value.contains("${")) {
            throw new IllegalStateException("Environment variable " + name
                    + " contains an unresolved placeholder (" + mask(name, value) + "). The platform did not"
                    + " substitute it; check the variable reference in the deployment settings.");
        }
        return value;
    }

    private static String mask(String name, String value) {
        return name.contains("PASSWORD") || name.contains("URL") ? "value hidden" : value;
    }

    static Map<String, Object> resolve(Function<String, String> raw) {
        Function<String, String> get = name -> checked(name, raw.apply(name));

        String dbUrl = text(get.apply("DB_URL"));
        String databaseUrl = text(get.apply("DATABASE_URL"));
        String host = text(get.apply("DB_HOST"));
        String user = text(get.apply("DB_USERNAME"));
        String password = get.apply("DB_PASSWORD");

        String jdbcUrl = null;
        String urlUser = null;
        String urlPassword = null;

        if (dbUrl != null) {
            jdbcUrl = dbUrl;
        } else if (databaseUrl != null) {
            if (databaseUrl.startsWith("jdbc:")) {
                jdbcUrl = databaseUrl;
            } else {
                URI uri = URI.create(databaseUrl);
                if (uri.getHost() == null || !("postgres".equals(uri.getScheme()) || "postgresql".equals(uri.getScheme()))) {
                    throw new IllegalStateException(
                            "DATABASE_URL must look like postgres://user:password@host:port/database");
                }
                int port = uri.getPort() > 0 ? uri.getPort() : 5432;
                String path = uri.getRawPath() == null ? "" : uri.getRawPath();
                String query = uri.getRawQuery() == null ? "" : "?" + uri.getRawQuery();
                jdbcUrl = "jdbc:postgresql://" + uri.getHost() + ":" + port + path + query;
                String info = uri.getRawUserInfo();
                if (info != null) {
                    int idx = info.indexOf(':');
                    urlUser = decode(idx < 0 ? info : info.substring(0, idx));
                    urlPassword = idx < 0 ? null : decode(info.substring(idx + 1));
                }
            }
        } else if (host != null) {
            String port = text(get.apply("DB_PORT"));
            String name = text(get.apply("DB_NAME"));
            if (name == null) {
                throw new IllegalStateException("DB_NAME is required when DB_HOST is set");
            }
            jdbcUrl = "jdbc:postgresql://" + host + ":" + (port == null ? "5432" : port) + "/" + name;
        }

        Map<String, Object> props = new LinkedHashMap<>();
        if (jdbcUrl != null) {
            String sslmode = text(get.apply("DB_SSLMODE"));
            if (sslmode != null && !jdbcUrl.contains("sslmode=")) {
                jdbcUrl += (jdbcUrl.contains("?") ? "&" : "?") + "sslmode=" + sslmode;
            }
            props.put("spring.datasource.url", jdbcUrl);
            String finalUser = user != null ? user : urlUser;
            String finalPassword = password != null && !password.isEmpty() ? password : urlPassword;
            if (finalUser != null) {
                props.put("spring.datasource.username", finalUser);
            }
            if (finalPassword != null) {
                props.put("spring.datasource.password", finalPassword);
            }
        }
        return props;
    }

    private static String text(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private static String decode(String value) {
        return URLDecoder.decode(value, StandardCharsets.UTF_8);
    }
}
