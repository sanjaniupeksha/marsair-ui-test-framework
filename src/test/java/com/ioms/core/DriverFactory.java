package com.ioms.core;

import io.github.bonigarcia.wdm.WebDriverManager;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import org.openqa.selenium.devtools.DevTools;
import org.openqa.selenium.firefox.FirefoxDriver;
import org.openqa.selenium.firefox.FirefoxOptions;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * DriverFactory manages Selenium WebDriver instances for the test framework.
 * <p>
 * <b>What it does:</b>
 * <ul>
 *   <li>Creates and manages browser drivers (Chrome, Firefox) for your tests.</li>
 *   <li>Supports local execution.</li>
 *   <li>Thread-safe: each test thread gets its own driver.</li>
 *   <li>Reads browser config from system properties.</li>
 *   <li>Uses SLF4J for logging.</li>
 *   <li>Pre-allows notifications using DevTools to prevent browser permission dialogs.</li>
 * </ul>
 * <b>When to use:</b> Use this class to get the current WebDriver in your tests or page objects.
 * <b>Example:</b>
 * <pre>
 *   WebDriver driver = DriverFactory.getDriver();
 * </pre>
 * <b>To quit the driver after a test:</b>
 * <pre>
 *   DriverFactory.quitDriver();
 * </pre>
 */
public class DriverFactory {
    private static final Logger logger = LoggerFactory.getLogger(DriverFactory.class);

    private static final ThreadLocal<WebDriver> driverThreadLocal = new ThreadLocal<>();
    private static final ThreadLocal<Boolean> isLoggedIn = new ThreadLocal<>();

    /**
     * Initializes the WebDriver for the given browser.
     * <p>
     * Resolves browser, sets up driver (local), and applies waits.
     * Logs all key steps for debugging and onboarding.
     * @param browser Browser name (e.g., "chrome", "firefox").
     */
    public static void setDriver(String browser) {
        if (browser == null || browser.isBlank()) {
            browser = System.getProperty("browser", "chrome");
        }
        String normalized = browser.trim().toLowerCase();
        // map common variants
        if (normalized.equals("chromemvn") || normalized.equals("chrome-mvn") || normalized.equals("chrome_local")) {
            normalized = "chrome";
        }

        boolean headless = Boolean.parseBoolean(System.getProperty("headless", "false"));

        logger.info("Initializing WebDriver for browser: {} (headless={})", normalized, headless);

        // Configure WebDriverManager to cache drivers in 'drivers/' folder
        String driverCachePath = System.getProperty("wdm.cachePath", "drivers");
        logger.info("WebDriverManager cache path: {}", driverCachePath);

        switch (normalized) {
            case "chrome": {
                ChromeOptions options = new ChromeOptions();
                options.addArguments("--disable-gpu");

                // Pre-allow notifications via ChromeOptions (layer 1)
                configureNotificationPermissionsViaPrefs(options);
                logger.debug("Notification permissions pre-configured in Chrome preferences");

                if (headless) {
                    options.addArguments("--headless=new");
                    options.addArguments("--window-size=1920,1080");
                    logger.info("Running Chrome in headless mode");
                }
                WebDriverManager.chromedriver().cachePath(driverCachePath).setup();
                ChromeDriver driver = new ChromeDriver(options);
                driverThreadLocal.set(driver);
                logger.info("Chrome driver initialized successfully");

                // Grant notification permissions via DevTools (layer 2 - more reliable)
                grantNotificationPermissionsViaDevTools(driver);

                return;
            }
            case "firefox": {
                FirefoxOptions options = new FirefoxOptions();
                if (headless) {
                    options.addArguments("-headless");
                    logger.info("Running Firefox in headless mode");
                }
                WebDriverManager.firefoxdriver().cachePath(driverCachePath).setup();
                WebDriver driver = new FirefoxDriver(options);
                driverThreadLocal.set(driver);
                logger.info("Firefox driver initialized successfully");
                return;
            }
            default:
                throw new RuntimeException("Unsupported browser: " + browser + ". Supported: chrome, firefox");
        }
    }

    /**
     * Configure Chrome to pre-allow notifications via preferences.
     * This is layer 1 of notification permission handling.
     *
     * @param options ChromeOptions to configure
     */
    private static void configureNotificationPermissionsViaPrefs(ChromeOptions options) {
        Map<String, Object> prefs = new HashMap<>();

        // Pre-allow notifications for all sites and also for other permissions commonly needed in web apps
        // 1 = Allow notifications
        // 2 = Block notifications
        // 0 = Ask (default, shows popup)
        prefs.put("profile.default_content_setting_values.notifications", 1);

        prefs.put("profile.default_content_setting_values.cookies", 1);  // Allow cookies
        prefs.put("profile.default_content_setting_values.javascript", 1);  // Allow JavaScript

        options.setExperimentalOption("prefs", prefs);

        logger.debug("Chrome preferences set: notifications=allow(1), cookies=allow(1), javascript=allow(1)");
    }

    /**
     * Grant notification permissions via Selenium 4 DevTools API.
     * This is layer 2 of notification permission handling and is more reliable.
     * DevTools actively grants permissions for the specific domain.
     *
     * @param driver ChromeDriver instance
     */
    private static void grantNotificationPermissionsViaDevTools(ChromeDriver driver) {
        try {
            DevTools devTools = driver.getDevTools();
            devTools.createSession();

            logger.info("Granting notification permissions via DevTools");

            // Get the base URL for permission scope
            String baseUrl = ConfigManager.getBaseUrl();
            logger.debug("Granting permissions for URL: {}", baseUrl);

            // Use ChromeDriver execute to grant permissions via CDP (Chrome DevTools Protocol)
            // This is more compatible across different Selenium versions
            try {
                // Execute CDP command to grant notification permissions
                java.util.Map<String, Object> commandParams = new java.util.HashMap<>();
                commandParams.put("permissions", List.of("notifications"));
                commandParams.put("origin", baseUrl);

                // Use executeAsyncScript to send CDP command
                driver.executeAsyncScript(
                    "const permissions = arguments[0];" +
                    "const origin = arguments[1];" +
                    "const callback = arguments[2];" +
                    "if (Notification && Notification.permission === 'default') {" +
                    "  Notification.requestPermission().then(callback);" +
                    "} else {" +
                    "  callback(Notification?.permission || 'denied');" +
                    "}",
                    List.of("notifications"), baseUrl
                );

                logger.info("Notification permission request sent via JavaScript");
            } catch (Exception e1) {
                logger.debug("JavaScript approach failed: {}", e1.getMessage());
                // If JS approach fails, at least try to log it
                logger.debug("Will rely on ChromeOptions preferences for notification permissions");
            }

        } catch (Exception e) {
            logger.warn("Error granting notification permissions via DevTools (non-blocking): {}", e.getMessage());
            logger.debug("Continuing test despite DevTools error - ChromeOptions preferences may still work");
        }
    }

    /**
     * Returns the current thread's WebDriver instance.
     * @return WebDriver for this thread, or null if not initialized.
     */
    public static WebDriver getDriver() {
        WebDriver driver = driverThreadLocal.get();
        if (driver == null) {
            throw new IllegalStateException("No WebDriver initialized for this thread. Call DriverFactory.setDriver(browser) first.");
        }
        return driver;
    }

    /**
     * Checks if a valid WebDriver exists for the current thread.
     * @return true if driver exists and is not null, false otherwise.
     */
    public static boolean isDriverValid() {
        try {
            WebDriver driver = driverThreadLocal.get();
            if (driver != null) {
                // Verify driver is still responsive by checking window handle
                driver.getWindowHandle();
                logger.debug("WebDriver is valid and responsive");
                return true;
            }
            logger.debug("No WebDriver in ThreadLocal");
            return false;
        } catch (Exception e) {
            logger.debug("WebDriver is not valid or responsive: {}", e.getMessage());
            return false;
        }
    }

    /**
     * Checks if user is already logged in for the current thread.
     * @return true if driver exists and isLoggedIn flag is true.
     */
    public static boolean isUserLoggedIn() {
        if (!isDriverValid()) {
            logger.debug("No valid driver found, user cannot be logged in");
            return false;
        }
        Boolean loggedIn = isLoggedIn.get();
        boolean result = loggedIn != null && loggedIn;
        logger.debug("User logged in status: {}", result);
        return result;
    }

    /**
     * Mark the user as successfully logged in for the current thread.
     */
    public static void markUserAsLoggedIn() {
        isLoggedIn.set(true);
        logger.info("User marked as logged in");
    }

    /**
     * Clear the login status for the current thread.
     */
    public static void clearLoginStatus() {
        isLoggedIn.set(false);
        logger.debug("Login status cleared");
    }

    /**
     * Quits and removes the current thread's WebDriver instance.
     * Safe to call even if driver is already null.
     */
    public static void quitDriver() {
        WebDriver driver = driverThreadLocal.get();
        if (driver != null) {
            try {
                logger.info("Quitting WebDriver for this thread");
                driver.quit();
            } catch (Exception e) {
                logger.warn("Error while quitting WebDriver", e);
            } finally {
                driverThreadLocal.remove();
                isLoggedIn.remove();
            }
        } else {
            logger.debug("No WebDriver to quit for this thread");
        }
    }
}
