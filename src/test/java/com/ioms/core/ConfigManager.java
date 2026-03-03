package com.ioms.core;

import com.ioms.utils.SecretManager;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.InputStream;
import java.util.Objects;
import java.util.Properties;

/**
 * ConfigManager loads and manages environment-specific configuration and secrets for the test framework.
 * <p>
 * <b>What it does:</b>
 * <ul>
 *   <li>Loads properties from <code>src/test/resources/config/{env}.properties</code> and <code>passwords_{env}.properties</code>.</li>
 *   <li>Exposes static fields for common config values (base URL, browser, waits, credentials, etc.).</li>
 *   <li>Supports runtime reload for multi-env test runs (e.g., SIT/UAT in one suite).</li>
 *   <li>Uses SLF4J for logging.</li>
 * </ul>
 * <b>When to use:</b> Use this class to get any configuration value (URL, credentials, waits, etc.) in your tests or framework code.
 * <b>Example:</b>
 * <pre>
 *   String url = ConfigManager.BASE_URL;
 *   String user = ConfigManager.ADMIN_USERNAME;
 *   int wait = ConfigManager.WEB_DRIVER_GLOBAL_WAIT;
 * </pre>
 * <b>To reload for a different environment (e.g., UAT):</b>
 * <pre>
 *   ConfigManager.reload("uat");
 * </pre>
 */
public class ConfigManager {
    private static final Logger logger = LoggerFactory.getLogger(ConfigManager.class);

    private static final String DEFAULT_ENV = "sit";
    private static final String ENV_SYS_PROP = "environment";
    private static final String ENV_ALT_SYS_PROP = "env";

    private static final Properties properties = new Properties();
    private static String ENV;

    // Backwards-compatible static fields used throughout the project
    public static String BASE_URL;
    public static String BROWSER;
    public static boolean HEADLESS;
    public static int WEB_DRIVER_WAIT;
    public static int WEB_DRIVER_GLOBAL_WAIT;

    static {
        try {
            // Determine environment with fallbacks
            String envFromSys = System.getProperty(ENV_SYS_PROP);
            if (envFromSys == null || envFromSys.isBlank()) {
                envFromSys = System.getProperty(ENV_ALT_SYS_PROP);
            }
            if (envFromSys == null || envFromSys.isBlank()) {
                envFromSys = DEFAULT_ENV;
            }
            ENV = envFromSys.trim();
            logger.info("Loading initial configuration for environment: {}", ENV);
            reload(ENV);
        } catch (RuntimeException ex) {
            logger.error("Failed to initialize ConfigManager: {}", ex.getMessage(), ex);
            throw ex;
        } catch (Exception ex) {
            logger.error("Unexpected error initializing ConfigManager", ex);
            throw new RuntimeException("Failed to initialize ConfigManager", ex);
        }
    }

    /**
     * Reload configuration for a given environment name (e.g., "sit", "uat").
     * This is synchronized to be safe when tests run in parallel and need to switch envs.
     */
    public static synchronized void reload(String env) {
        Objects.requireNonNull(env, "env must not be null");
        properties.clear();

        String basePath = "config/";
        String envFile = basePath + env + ".properties";
        String passwordsFile = basePath + "passwords_" + env + ".properties";

        ClassLoader cl = Thread.currentThread().getContextClassLoader();
        boolean loadedAny = false;

        try (InputStream is = cl.getResourceAsStream(envFile)) {
            if (is != null) {
                properties.load(is);
                logger.info("Loaded environment properties: {}", envFile);
                loadedAny = true;
            } else {
                logger.warn("Environment properties file not found on classpath: {}", envFile);
            }
        } catch (Exception e) {
            throw new RuntimeException("Failed to load environment properties file: " + envFile, e);
        }

        try (InputStream is = cl.getResourceAsStream(passwordsFile)) {
            if (is != null) {
                properties.load(is);
                logger.debug("Password properties loaded: {}", passwordsFile);
                loadedAny = true;
            } else {
                logger.debug("Password properties file not found on classpath: {}", passwordsFile);
            }
        } catch (Exception e) {
            logger.warn("Failed to load password properties file: {}", passwordsFile, e);
        }

        if (!loadedAny) {
            logger.warn("No configuration files were loaded for environment '{}'. Looked for: {} and {} (classpath)", env, envFile, passwordsFile);
        }

        // Populate backward-compatible static fields
        BASE_URL = properties.getProperty("base.url");
        BROWSER = properties.getProperty("browser", System.getProperty("browser", "chrome"));
        HEADLESS = Boolean.parseBoolean(properties.getProperty("headless", System.getProperty("headless", "false")));
        WEB_DRIVER_WAIT = Integer.parseInt(properties.getProperty("webdriver.wait", properties.getProperty("wdm.wait", "15")));
        WEB_DRIVER_GLOBAL_WAIT = Integer.parseInt(properties.getProperty("webdriver.globalWait", properties.getProperty("wdm.globalWait", "30")));

        // Validate required property
        if (BASE_URL == null || BASE_URL.isBlank()) {
            String fileRef = envFile;
            throw new RuntimeException("[ConfigManager] Missing required property 'base.url' in " + fileRef);
        }

        logger.info("Configuration loaded - base.url={}, browser={}, headless={}, webDriverWait={}, webDriverGlobalWait={}",
                BASE_URL, BROWSER, HEADLESS, WEB_DRIVER_WAIT, WEB_DRIVER_GLOBAL_WAIT);
    }

    public static String getEnv() {
        return ENV;
    }

    /**
     * Returns the configured base URL for the active environment.
     * Falls back to property `base.url`, then to a reasonable default.
     */
    public static String getBaseUrl() {
        if (BASE_URL == null || BASE_URL.isBlank()) {
            throw new IllegalStateException("base.url is not configured for environment: " + ENV);
        }
        return BASE_URL;
    }

    /**
     * Generic property getter from the environment properties file.
     */
    public static String getProperty(String key) {
        return properties.getProperty(key);
    }

    /**
     * Get a property value and decrypt it if it's encrypted.
     * Use this for sensitive properties like passwords.
     * @param key the property key
     * @return decrypted value if encrypted, or plaintext value if not encrypted
     */
    public static String getPropertyDecrypted(String key) {
        String value = properties.getProperty(key);
        if (value == null) {
            return null;
        }
        return SecretManager.decrypt(value);
    }
}
