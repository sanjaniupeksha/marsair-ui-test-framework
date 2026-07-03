package com.ma.core;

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

    private static final Properties envProperties = new Properties();
    private static final Properties commonProperties = new Properties();

    private static final String baseEnv;

    private static final ThreadLocal<Properties> threadProperties = ThreadLocal.withInitial(Properties::new);
    private static final ThreadLocal<String> threadEnv = new ThreadLocal<>();
    private static final ThreadLocal<String> threadBrowser = new ThreadLocal<>();
    private static final ThreadLocal<Boolean> threadHeadless = new ThreadLocal<>();
    // make sure first its initialized to false, not null, to avoid NullPointerException when checking Boolean.TRUE.equals()
    private static final ThreadLocal<Boolean> threadInitialized = ThreadLocal.withInitial(() -> false);


    // The static block is executed when the class is first loaded into memory, before any instances are created or any static methods are called.
    // In contrast, the constructor runs each time an object is instantiated, allowing for instance-specific initialization.
    // Here, the static block is used to load environment properties and common properties once at class load time, ensuring that these configurations are available
    // for all threads without needing to create an instance of ConfigManager.

    static {
        try {
            String envProp = System.getProperty("environment");
            baseEnv = (envProp != null && !envProp.isBlank()) ? envProp.trim() : DEFAULT_ENV;
            loadPropertiesForEnv(baseEnv, envProperties);
        } catch (Exception ex) {
            throw new RuntimeException("Failed to initialize ConfigManager", ex);
        }
    }

    /**
     * Called from Hooks @Before(order=0). Resolves config once per thread: CLI -D -> XML param -> default.
     */
    public static void initializeForCurrentThread() {
        if (Boolean.TRUE.equals(threadInitialized.get())) return;

        String env = resolvePassedParameter("environment", baseEnv);
        String browser = resolvePassedParameter("browser", DEFAULT_BROWSER);
        boolean headless = Boolean.parseBoolean(resolvePassedParameter("headless", "false"));
        Properties props = new Properties();
        if (!env.equals(baseEnv)) {
            loadPropertiesForEnv(env, props);  // baseEnv: getProperty() already falls back to defaultProperties
        }

        threadProperties.set(props);
        threadEnv.set(env);
        threadBrowser.set(browser);
        threadHeadless.set(headless);
        threadInitialized.set(true);

        logger.info("[Thread-{}] env={} browser={} headless={}",
                Thread.currentThread().getId(), env, browser, headless);
    }

    // loads properties for the specified env into the provided props object, which should be thread-local.
    private static void loadPropertiesForEnv(String env, Properties props) {
        Objects.requireNonNull(env);
        props.clear();
        String envFile = "config/" + env + ".properties";
        ClassLoader cl = Thread.currentThread().getContextClassLoader();

        try (InputStream is = cl.getResourceAsStream(envFile)) {
            if (is != null) {
                props.load(is);
            } else {
                logger.warn("Config file not found: {}", envFile);
            }
        } catch (Exception e) {
            throw new RuntimeException("Failed to load: " + envFile, e);
        }

        if (props.getProperty("base.url") == null || props.getProperty("base.url").isBlank()) {
            throw new RuntimeException("Missing required 'base.url' in " + envFile);
        }
    }

// --- Runtime value resolution ---

// Resolves a configuration value using the following order of precedence:
// 1. Command-line argument (-Dkey=value)
// 2. TestNG XML parameter defined in the current <test> block
// 3. Hardcoded default value passed to this method

    /**
     * Resolution order:
     * CLI (-D) → testng.xml parameter → default value.
     */
    private static String resolvePassedParameter(String key, String defaultValue) {
        String ValueFromCli = System.getProperty(key);
        if (ValueFromCli != null && !ValueFromCli.isBlank())
            return ValueFromCli.trim();
        try {
  //  ITTestResult is a TestNG interface that provides information about the result
  // of a test method execution. It contains details such as the test method name, status (pass/fail), any exceptions thrown, and other metadata related to the test execution.
 // This is a TestNG API.It returns information about the currently executing test.
//The Test Context contains information shared by the current <test> block.
            ITestResult result = Reporter.getCurrentTestResult();
            if (result != null && result.getTestContext() != null
                    && result.getTestContext().getCurrentXmlTest() != null) {
                String v = result.getTestContext().getCurrentXmlTest().getParameter(key);
                if (v != null && !v.isBlank()) return v.trim();
            }
        } catch (Exception ignored) {
        }
        return defaultValue;
    }

    /**
     * Reads the custom framework parameter "parallelBrowserReuse".
     * true  -> quit current thread driver after each scenario.
     * false -> allow browser reuse on the same thread until teardown.
     *
     * Note: this controls browser lifecycle only, not TestNG/Cucumber thread parallelism.
     */
    public static boolean isParallelMode() {
        return Boolean.parseBoolean(resolvePassedParameter("parallelBrowserReuse", "false"));
     }

    // --- Public getters ---

    public static String getEnv() {
        String env = threadEnv.get();
        return env != null ? env : baseEnv;
    }

    public static String getBrowser() {
        String b = threadBrowser.get();
        return b != null ? b : DEFAULT_BROWSER;
    }


    public static String getProperty(String key) {
        Objects.requireNonNull(key);
        // Check thread-specific properties first
        String value = threadProperties.get().getProperty(key);
        if (value != null) return value;

        // Then check environment-specific properties
        return envProperties.getProperty(key);
    }

    public static String getBaseUrl() {
        String url = getProperty("base.url");
        if (url == null || url.isBlank())
            throw new IllegalStateException("base.url not configured for env: " + getEnv());
        return url;
    }


    public static boolean isHeadless() {
        return Boolean.TRUE.equals(threadHeadless.get());
    }

    public static int getWdWait() {
            String v = getProperty("webdriver.wait");
            return Integer.parseInt(v != null ? v : "20");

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
        threadProperties.remove();
    }
}
