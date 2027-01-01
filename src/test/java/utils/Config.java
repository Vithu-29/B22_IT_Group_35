package utils;

import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

/**
 * Centralized configuration loader.
 * Resolution order: JVM System Property (-Dkey=val) -> Environment Variable -> config.properties.
 */
public final class Config {

    private static final String PROPERTIES_FILE = "config.properties";
    private static final Properties PROPERTIES = new Properties();

    static {
        try (InputStream input = Config.class.getClassLoader().getResourceAsStream(PROPERTIES_FILE)) {
            if (input != null) {
                PROPERTIES.load(input);
            }
        } catch (IOException e) {
            throw new ExceptionInInitializerError("Failed to load " + PROPERTIES_FILE + ": " + e.getMessage());
        }
    }

    private Config() {
        // Prevent instantiation
    }

    public static String getBaseUrl() {
        return resolveOptional("baseUrl", "BASE_URL", "http://localhost:8080");
    }

    public static String getAdminUsername() {
        return resolveRequired("adminUsername", "ADMIN_USERNAME");
    }

    public static String getAdminPassword() {
        return resolveRequired("adminPassword", "ADMIN_PASSWORD");
    }

    public static String getClientUsername() {
        return resolveRequired("clientUsername", "CLIENT_USERNAME");
    }

    public static String getClientPassword() {
        return resolveRequired("clientPassword", "CLIENT_PASSWORD");
    }

    public static boolean isHeadless() {
        return Boolean.parseBoolean(resolveOptional("headless", "HEADLESS", "false"));
    }

    public static int getTimeoutSeconds() {
        return Integer.parseInt(resolveOptional("timeoutSeconds", "TIMEOUT_SECONDS", "10"));
    }

    private static String resolveRequired(String key, String envVar) {
        String value = resolve(key, envVar);
        if (value == null || value.isBlank()) {
            throw new IllegalStateException(
                    "Missing required configuration '" + key + "'. Set -D" + key
                            + ", environment variable " + envVar
                            + ", or add it to src/test/resources/" + PROPERTIES_FILE
            );
        }
        return value;
    }

    private static String resolveOptional(String key, String envVar, String defaultValue) {
        String value = resolve(key, envVar);
        return (value == null || value.isBlank()) ? defaultValue : value;
    }

    private static String resolve(String key, String envVar) {
        String value = System.getProperty(key);
        if (value != null && !value.isBlank()) {
            return value.trim();
        }
        value = System.getenv(envVar);
        if (value != null && !value.isBlank()) {
            return value.trim();
        }
        value = PROPERTIES.getProperty(key);
        return (value != null) ? value.trim() : null;
    }
}