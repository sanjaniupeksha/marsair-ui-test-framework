package com.st.core;

import com.st.utils.SecretManager;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.testng.ITestResult;
import org.testng.Reporter;

import java.io.InputStream;
import java.util.Objects;
import java.util.Properties;

/**
 * Manages environment-specific configuration per thread (ThreadLocal).
 * Usage: ConfigManager.initializeForCurrentThread() called from Hooks before each scenario.
 */
public class ConfigManager {
    private static final Logger logger = LoggerFactory.getLogger(ConfigManager.class);

    private static final String DEFAULT_ENV = "sit";
    private static final String DEFAULT_BROWSER = "chrome";
    private static final String DEFAULT_LOGIN_ROLE = "admin";

    private static final Properties envProperties = new Properties();
    private static final Properties commonProperties = new Properties();

    private static final String baseEnv;

    private static final ThreadLocal<Properties> threadProperties = ThreadLocal.withInitial(Properties::new);
    private static final ThreadLocal<String> threadEnv = new ThreadLocal<>();
    private static final ThreadLocal<String> threadBrowser = new ThreadLocal<>();
    private static final ThreadLocal<Boolean> threadHeadless = new ThreadLocal<>();
    private static final ThreadLocal<String> threadLoginRole = new ThreadLocal<>();
    // make sure first its initialized to false, not null, to avoid NPE when checking Boolean.TRUE.equals()
    private static final ThreadLocal<Boolean> threadInitialized = ThreadLocal.withInitial(() -> false);

    static {
        try {
            String envProp = System.getProperty("environment");
            baseEnv = (envProp != null && !envProp.isBlank()) ? envProp.trim() : DEFAULT_ENV;
            loadPropertiesForEnv(baseEnv, envProperties);
            loadCommonProperties(); // Load common properties once at startup
        } catch (Exception ex) {
            throw new RuntimeException("Failed to initialize ConfigManager", ex);
        }
    }

    /** Called from Hooks @Before(order=0). Resolves config once per thread: CLI -D -> XML param -> default. */
    public static void initializeForCurrentThread() {
        if (Boolean.TRUE.equals(threadInitialized.get())) return;

        String env      = resolve("environment", baseEnv);
        String browser  = resolve("browser",      DEFAULT_BROWSER);
        boolean headless = Boolean.parseBoolean(resolve("headless", "false"));
        String role     = resolve("role", DEFAULT_LOGIN_ROLE);  // Keep original case for property lookup

        Properties props = new Properties();
        if (!env.equals(baseEnv)) {
            loadPropertiesForEnv(env, props);  // baseEnv: getProperty() already falls back to defaultProperties
        }

        threadProperties.set(props);
        threadEnv.set(env);
        threadBrowser.set(browser);
        threadHeadless.set(headless);
        threadLoginRole.set(role);
        threadInitialized.set(true);

        logger.info("[Thread-{}] env={} browser={} headless={} role={}",
                Thread.currentThread().getId(), env, browser, headless, role);
    }

    // loads properties for the specified env into the provided props object, which should be thread-local.
    private static void loadPropertiesForEnv(String env, Properties props) {
        Objects.requireNonNull(env);
        props.clear();
        String envFile  = "config/" + env + ".properties";
        String pwdFile  = "config/passwords_" + env + ".properties";
        ClassLoader cl  = Thread.currentThread().getContextClassLoader();

        try (InputStream is = cl.getResourceAsStream(envFile)) {
            if (is != null) { props.load(is); }
            else { logger.warn("Config file not found: {}", envFile); }
        } catch (Exception e) {
            throw new RuntimeException("Failed to load: " + envFile, e);
        }

        try (InputStream is = cl.getResourceAsStream(pwdFile)) {
            if (is != null) { props.load(is); }
        } catch (Exception e) {
            logger.warn("Failed to load passwords file: {}", pwdFile);
        }

        if (props.getProperty("base.url") == null || props.getProperty("base.url").isBlank()) {
            throw new RuntimeException("Missing required 'base.url' in " + envFile);
        }
    }

    private static void loadCommonProperties() {
        String commonFile = "config/api.properties";
        ClassLoader cl = Thread.currentThread().getContextClassLoader();
        try (InputStream is = cl.getResourceAsStream(commonFile)) {
            if (is != null) { commonProperties.load(is); }
            else { logger.warn("Common config file not found: {}", commonFile); }
        } catch (Exception e) {
            logger.warn("Failed to load common properties: {}", commonFile, e);
        }
    }

    // --- Runtime value resolution ---

    /** CLI -D flag → testng.xml <parameter> → hardcoded default. */
    private static String resolve(String key, String defaultValue) {
        String fromCli = System.getProperty(key);
        if (fromCli != null && !fromCli.isBlank()) return fromCli.trim();
        // read parameter from the currently executing <test> block in testng.xml (thread-local via TestNG Reporter)
        try {
            ITestResult result = Reporter.getCurrentTestResult();
            if (result != null && result.getTestContext() != null
                    && result.getTestContext().getCurrentXmlTest() != null) {
                String v = result.getTestContext().getCurrentXmlTest().getParameter(key);
                if (v != null && !v.isBlank()) return v.trim();
            }
        } catch (Exception ignored) {}
        return defaultValue;
    }

    /**
     * Controlled by testng.xml <parameter name="parallel" value="true/false"/>
     * or CLI -Dparallel=false. Default is true (parallel).
      */
    public static boolean isParallelMode() {
        return !"false".equalsIgnoreCase(resolve("parallel", "true"));
    }

    // --- Public getters ---

    public static String getEnv() {
        String env = threadEnv.get();
        return env != null ? env : baseEnv;
    }

    public static String getBaseUrl() {
        String url = getProperty("base.url");
        if (url == null || url.isBlank()) throw new IllegalStateException("base.url not configured for env: " + getEnv());
        return url;
    }

    /**
     * Returns the REST API base URL for the current environment.
     * Reads {@code api.base.url} from the environment properties file (e.g. sit.properties).
     * Falls back to {@code base.url} if {@code api.base.url} is not set.
     */
    public static String getApiBaseUrl() {
        String url = getProperty("api.base.url");
        if (url != null && !url.isBlank()) return url;
        logger.warn("'api.base.url' not configured for env '{}', falling back to 'base.url'", getEnv());
        return getBaseUrl();
    }

    public static String getBrowser() {
        String b = threadBrowser.get();
        return b != null ? b : DEFAULT_BROWSER;
    }

    public static boolean isHeadless() {
        return Boolean.TRUE.equals(threadHeadless.get());
    }

    public static String getLoginRole() {
        String role = threadLoginRole.get();
        return (role != null && !role.isBlank()) ? role : DEFAULT_LOGIN_ROLE;
    }

    public static String getLoginUsername()          { return getCredential(getLoginRole(), "username"); }
    public static String getLoginPassword()          { return getCredential(getLoginRole(), "password"); }
    public static String getExpectedLoginRoleName()  { return getCredential(getLoginRole(), "role"); }

    private static String getCredential(String role, String field) {
        String key = role + "." + field;
        String value = getPropertyDecrypted(key);
        if (value != null && !value.isBlank()) return value;
        if (!DEFAULT_LOGIN_ROLE.equals(role)) {
            logger.warn("No '{}' for role '{}', falling back to admin", field, role);
        }
        return getPropertyDecrypted(DEFAULT_LOGIN_ROLE + "." + field);
    }

    public static int getWdWait() {
        String v = firstNonBlank(getProperty("webdriver.wait"), getProperty("wdm.wait"));
        return Integer.parseInt(v != null ? v : "2");
    }

    // --- Test Data Getters ---

    /**
     * Resolves an external API URL by its config key from api.properties.
     * Keys follow the pattern: external.api.{source}.{type}
     *
     * <p>Example:
     * <pre>
     *   ConfigManager.getExternalApiUrl("external.api.nea.forecast.24hr")
     *   // returns "https://api-open.data.gov.sg/v2/real-time/api/twenty-four-hr-forecast"
     * </pre>
     *
     * @param key  the property key from api.properties
     * @throws IllegalStateException if the key is not found
     */
    public static String getExternalApiUrl(String key) {
        String url = commonProperties.getProperty(key);
        if (url == null || url.isBlank()) {
            throw new IllegalStateException(
                "External API URL not configured for key '" + key + "'. " +
                "Add it to config/api.properties.");
        }
        return url.trim();
    }

    /**
     * Get broadcast message test image path from api.properties.
     */
    public static String getBroadcastMessageImagePath() {
        String path = envProperties.getProperty("testdata.broadcast.images");
        if (path == null || path.isBlank()) {
            logger.warn("No broadcast message image paths configured in api.properties");
            return "";
        }
        return path.trim();
    }

    public static String getImageUploadCount() {
        String count = envProperties.getProperty("testdata.uploadcount.images");
        if (count == null || count.isBlank()) {
            logger.warn("No Image count configured in api.properties");
            return "";
        }
        return count.trim();
    }

    public static String getProperty(String key) {
        Objects.requireNonNull(key);
        // Check thread-specific properties first
        String value = threadProperties.get().getProperty(key);
        if (value != null) return value;

        // Then check environment-specific properties
        return envProperties.getProperty(key);

    }

    public static String getPropertyDecrypted(String key) {
        String value = getProperty(key);
        return value != null ? SecretManager.decrypt(value) : null;
    }


    private static String firstNonBlank(String... values) {
        for (String v : values) { if (v != null && !v.isBlank()) return v.trim(); }
        return null;
    }

    /**
     * Resets this thread's config so the next scenario re-initializes from scratch.
     * Required for hybrid parallel execution where threads can be reused across test blocks.
     */
    public static void resetThreadConfig() {
        threadInitialized.set(false);
        threadEnv.remove();
        threadBrowser.remove();
        threadHeadless.remove();
        threadLoginRole.remove();
        threadProperties.remove();
    }
}
