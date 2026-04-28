package com.st.core;

import com.st.utils.SecretManager;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.testng.ITestResult;
import org.testng.Reporter;

import java.io.InputStream;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.Properties;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;

/**
 * Manages environment-specific configuration per thread (ThreadLocal).
 * Runtime values are resolved once at thread init: XML param -> JVM -D -> default.
 * Usage: ConfigManager.initializeForCurrentThread() called from Hooks before each scenario.
 */
public class ConfigManager {
    private static final Logger logger = LoggerFactory.getLogger(ConfigManager.class);

    private static final String DEFAULT_ENV = "sit";
    private static final String DEFAULT_BROWSER = "chrome";
    private static final String DEFAULT_LOGIN_ROLE = "admin";

    private static final AtomicInteger rolePoolIndex = new AtomicInteger(0);

    private static final Properties defaultProperties = new Properties();
    private static final String baseEnv;

    private static final ThreadLocal<Properties> threadProperties = ThreadLocal.withInitial(Properties::new);
    private static final ThreadLocal<String> threadEnv = new ThreadLocal<>();
    private static final ThreadLocal<String> threadBrowser = new ThreadLocal<>();
    private static final ThreadLocal<Boolean> threadHeadless = new ThreadLocal<>();
    private static final ThreadLocal<String> threadLoginRole = new ThreadLocal<>();
    private static final ThreadLocal<Boolean> threadInitialized = ThreadLocal.withInitial(() -> false);

    static {
        try {
            String envProp = System.getProperty("environment");
            baseEnv = (envProp != null && !envProp.isBlank()) ? envProp.trim() : DEFAULT_ENV;
            loadPropertiesForEnv(baseEnv, defaultProperties);
        } catch (Exception ex) {
            throw new RuntimeException("Failed to initialize ConfigManager", ex);
        }
    }

    /** Called from Hooks @Before(order=0). Resolves config once per thread: XML param -> JVM -D -> default. */
    public static void initializeForCurrentThread() {
        if (Boolean.TRUE.equals(threadInitialized.get())) return;

        String env      = resolveRuntimeValue("environment", baseEnv);
        String browser  = resolveRuntimeValue("browser", DEFAULT_BROWSER);
        boolean headless = Boolean.parseBoolean(resolveRuntimeValue("headless", "false"));
        String role     = resolveLoginRole(resolveRuntimeValue("role", "auto"));

        Properties props = new Properties();
        if (env.equals(baseEnv)) {
            props.putAll(defaultProperties);
        } else {
            loadPropertiesForEnv(env, props);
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

    // --- Runtime value resolution ---

    private static String resolveRuntimeValue(String key, String defaultValue) {
        String fromXml = getXmlParameter(key);
        if (fromXml != null && !fromXml.isBlank()) return fromXml.trim();
        String fromSys = System.getProperty(key);
        if (fromSys != null && !fromSys.isBlank()) return fromSys.trim();
        return defaultValue;
    }

    private static String getXmlParameter(String key) {
        try {
            ITestResult result = Reporter.getCurrentTestResult();
            if (result != null && result.getTestContext() != null && result.getTestContext().getCurrentXmlTest() != null) {
                return result.getTestContext().getCurrentXmlTest().getParameter(key);
            }
        } catch (Exception ignored) {}
        return null;
    }

    private static String resolveLoginRole(String requested) {
        if (requested != null && !requested.isBlank() && !"auto".equalsIgnoreCase(requested.trim())) {
            return requested.trim().toLowerCase();
        }
        // Try pool of roles for parallel runs
        String pool = firstNonBlank(System.getProperty("roles"), System.getProperty("user.roles"));
        if (pool != null) {
            List<String> roles = Arrays.stream(pool.split(","))
                    .map(String::trim).filter(s -> !s.isBlank()).collect(Collectors.toList());
            if (!roles.isEmpty()) {
                return roles.get(Math.floorMod(rolePoolIndex.getAndIncrement(), roles.size())).toLowerCase();
            }
        }
        return DEFAULT_LOGIN_ROLE;
    }

    // --- Execution mode ---

    /**
     * Returns true  → parallel mode: each scenario owns its own browser (quit + reset after every scenario).
     * Returns false → sequential mode: all scenarios share one browser (browser stays open between scenarios).
     *
     * Controlled by testng.xml <parameter name="parallel" value="true/false"/>
     * or CLI -Dparallel=false. Default is true (parallel).
     *
     * Sequential mode also requires parallel.threads=1 so all scenarios stay on the same thread
     * and share the same ThreadLocal driver. Use: mvn clean verify '-Dparallel.threads=1' -Dparallel=false
     */
    public static boolean isParallelMode() {
        // CLI -Dparallel takes priority (same as tags behaviour), then XML param, then default true
        String fromSys = System.getProperty("parallel");
        if (fromSys != null && !fromSys.isBlank()) {
            return !"false".equalsIgnoreCase(fromSys.trim());
        }
        return !"false".equalsIgnoreCase(resolveRuntimeValue("parallel", "true"));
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

    public static String getBrowser() {
        String b = threadBrowser.get();
        return b != null ? b : DEFAULT_BROWSER;
    }

    public static boolean isHeadless() {
        Boolean h = threadHeadless.get();
        return h != null ? h : false;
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

    public static int getWdGlobalWait() {
        String v = firstNonBlank(getProperty("webdriver.globalWait"), getProperty("wdm.globalWait"));
        return Integer.parseInt(v != null ? v : "30");
    }

    public static String getProperty(String key) {
        Objects.requireNonNull(key);
        String value = threadProperties.get().getProperty(key);
        return value != null ? value : defaultProperties.getProperty(key);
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
        threadProperties.get().clear();
    }
}
