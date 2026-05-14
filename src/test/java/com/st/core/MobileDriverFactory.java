package com.st.core;

import io.github.bonigarcia.wdm.WebDriverManager;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import org.openqa.selenium.firefox.FirefoxDriver;
import org.openqa.selenium.firefox.FirefoxOptions;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

/**
 * Manages thread-local WebDriver instances. Each thread gets its own driver.
 * Use getDriver() to access the current thread's driver.
 */
public class MobileDriverFactory {
    private static final Logger logger = LoggerFactory.getLogger(MobileDriverFactory.class);

    private static final ThreadLocal<WebDriver> driverThreadLocal = new ThreadLocal<>();
    private static final ThreadLocal<Boolean> isLoggedIn = new ThreadLocal<>();
    private static final ConcurrentMap<Long, WebDriver> allDrivers = new ConcurrentHashMap<>();

    public static void setDriver(String browser) {
        String normalized = browser.trim().toLowerCase();
        boolean headless = ConfigManager.isHeadless();

        logger.info("[Thread-{}] Initializing {} driver (headless={})",
                Thread.currentThread().getId(), normalized, headless);

        String driverCachePath = System.getProperty("wdm.cachePath", "drivers");

        switch (normalized) {
            case "chrome": {
                ChromeOptions options = new ChromeOptions();
                options.addArguments("--disable-gpu");
                configureNotificationPermissionsViaPrefs(options);
                if (headless) {
                    options.addArguments("--headless=new", "--window-size=1920,1080");
                }
                WebDriverManager.chromedriver().cachePath(driverCachePath).setup();
                ChromeDriver driver = new ChromeDriver(options);
                driverThreadLocal.set(driver);
                allDrivers.put(Thread.currentThread().getId(), driver);
                return;
            }
            case "firefox": {
                FirefoxOptions options = new FirefoxOptions();
                if (headless) options.addArguments("-headless");
                WebDriverManager.firefoxdriver().cachePath(driverCachePath).setup();
                WebDriver driver = new FirefoxDriver(options);
                driverThreadLocal.set(driver);
                allDrivers.put(Thread.currentThread().getId(), driver);
                return;
            }
            default:
                throw new RuntimeException("Unsupported browser: " + browser + ". Supported: chrome, firefox");
        }
    }

    // Pre-allow notifications via Chrome prefs so no popup appears during tests.
    private static void configureNotificationPermissionsViaPrefs(ChromeOptions options) {
        Map<String, Object> prefs = new HashMap<>();
        prefs.put("profile.default_content_setting_values.notifications", 1); // 1=Allow
        prefs.put("profile.default_content_setting_values.cookies", 1);
        prefs.put("profile.default_content_setting_values.javascript", 1);
        options.setExperimentalOption("prefs", prefs);
    }

    public static WebDriver getDriver() {
        WebDriver driver = driverThreadLocal.get();
        if (driver == null) {
            throw new IllegalStateException("No WebDriver initialized for this thread. Call DriverFactory.setDriver() first.");
        }
        return driver;
    }

    public static boolean isDriverValid() {
        try {
            WebDriver driver = driverThreadLocal.get();
            if (driver != null) {
                driver.getWindowHandle();
                return true;
            }
        } catch (Exception ignored) {}
        return false;
    }

    public static boolean isUserLoggedIn() {
        if (!isDriverValid()) return false;
        Boolean loggedIn = isLoggedIn.get();
        return loggedIn != null && loggedIn;
    }

    public static void markUserAsLoggedIn() {
        isLoggedIn.set(true);
    }

    public static void clearLoginStatus() {
        isLoggedIn.set(false);
    }

    public static void quitCurrentThreadDriver() {
        WebDriver driver = driverThreadLocal.get();
        if (driver != null) {
            try { driver.quit(); } catch (Exception ignored) {}
            driverThreadLocal.remove();
            isLoggedIn.remove();
            allDrivers.remove(Thread.currentThread().getId());
        }
    }

    public static void quitAllDrivers() {
        List<WebDriver> drivers = new ArrayList<>(allDrivers.values());
        for (WebDriver driver : drivers) {
            if (driver == null) continue;
            try { driver.quit(); } catch (Exception e) {
                logger.warn("Error quitting driver: {}", e.getMessage());
            }
        }
        allDrivers.clear();
        driverThreadLocal.remove();
        isLoggedIn.remove();
        logger.info("All WebDriver sessions closed");
    }
}
