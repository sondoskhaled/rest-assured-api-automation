package com.seniorqc.api.config;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.net.URI;
import java.net.URISyntaxException;
import java.time.Duration;
import java.util.Properties;


public final class Config {

    private static final String FILE = "config.properties";
    private static final Properties FILE_PROPERTIES = load();

    private Config() {
    }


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
