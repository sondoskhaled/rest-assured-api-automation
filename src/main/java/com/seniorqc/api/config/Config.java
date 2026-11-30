package com.seniorqc.api.config;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.net.URI;
import java.net.URISyntaxException;
import java.time.Duration;
import java.util.Properties;

/**
 * Typed access to execution configuration.
 * <p>
 * Resolution order (highest first): JVM system property ({@code -DbaseUrl=...}),
 * environment variable in UPPER_SNAKE_CASE ({@code BASE_URL=...}), then {@code config.properties}.
 */
public final class Config {

    private static final String FILE = "config.properties";
    private static final Properties FILE_PROPERTIES = load();

    private Config() {
    }

    /**
     * The base URL appears in reports, so it must not be able to carry secrets: no user info, query or fragment.
     * The rejected value is never included in the error.
     */
    public static String baseUrl() {
        String url = get("baseUrl");
        try {
            URI uri = new URI(url);
            boolean web = "http".equalsIgnoreCase(uri.getScheme()) || "https".equalsIgnoreCase(uri.getScheme());
            if (web && uri.getHost() != null && uri.getRawUserInfo() == null
                    && uri.getRawQuery() == null && uri.getRawFragment() == null) {
                return url;
            }
        } catch (URISyntaxException e) {
            // Not chained: its message repeats the input.
        }
        throw new IllegalStateException(
                "Invalid baseUrl: use an http(s) URL without credentials, query or fragment.");
    }

    public static Duration connectTimeout() {
        return Duration.ofMillis(Long.parseLong(get("connectTimeoutMs")));
    }

    public static Duration readTimeout() {
        return Duration.ofMillis(Long.parseLong(get("readTimeoutMs")));
    }

    private static String get(String key) {
        String value = System.getProperty(key);
        if (isBlank(value)) {
            value = System.getenv(toEnvName(key));
        }
        if (isBlank(value)) {
            value = FILE_PROPERTIES.getProperty(key);
        }
        if (isBlank(value)) {
            throw new IllegalStateException("Missing configuration '" + key + "'. Set -D" + key
                    + ", environment variable " + toEnvName(key) + ", or add it to " + FILE + ".");
        }
        return value.trim();
    }

    /** connectTimeoutMs becomes CONNECT_TIMEOUT_MS. */
    private static String toEnvName(String key) {
        return key.replaceAll("([a-z])([A-Z])", "$1_$2").toUpperCase();
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }

    private static Properties load() {
        Properties properties = new Properties();
        try (InputStream in = Config.class.getClassLoader().getResourceAsStream(FILE)) {
            if (in == null) {
                throw new IllegalStateException(FILE + " not found on the classpath.");
            }
            properties.load(in);
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot read " + FILE, e);
        }
        return properties;
    }
}
