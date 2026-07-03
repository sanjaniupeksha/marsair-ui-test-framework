package com.ma.core;
import io.github.bonigarcia.wdm.WebDriverManager;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import org.openqa.selenium.edge.EdgeDriver;
import org.openqa.selenium.edge.EdgeOptions;
import org.openqa.selenium.firefox.FirefoxDriver;
import org.openqa.selenium.firefox.FirefoxOptions;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.File;
import java.nio.file.Paths;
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
public class DriverFactory {
    private static final Logger logger = LoggerFactory.getLogger(DriverFactory.class);

    private static final ThreadLocal<WebDriver> driverThreadLocal = new ThreadLocal<>();


    /**
     * ConcurrentHashMap is a thread-safe implementation of HashMap from java.util.concurrent.
     * It allows multiple threads to read and write to the map concurrently without causing data corruption.
     *
     * A regular HashMap is not thread-safe. If multiple threads modify it at the same time, you can get inconsistent data or even exceptions.
     * ThreadLocal<WebDriver> → Each parallel thread gets its own browser.
     * ConcurrentHashMap<String, String> → Store data that all threads may need to access safely, such as API tokens, test data, or execution metadata.
     * Short note
     * Unlike ThreadLocal, which gives each thread its own private value, ConcurrentHashMap is designed for data that is shared safely across threads.
     */
    private static final ConcurrentMap<Long, WebDriver> allDrivers = new ConcurrentHashMap<>();

    public static void setDriver(String browser) {
        String normalizedBrowser = browser.trim().toLowerCase();
        boolean headless = ConfigManager.isHeadless();

        logger.info("[Thread-{}] Initializing {} driver (headless={})",
                Thread.currentThread().getId(), normalizedBrowser, headless);

//        What is driverCachePath?
//
//        "It's the directory where WebDriverManager downloads and stores browser driver
//        executables. It's different from the actual driver path used by Selenium.
//        When WebDriverManager manages drivers automatically, the cache path controls
//        where those downloaded drivers are stored."
//        This keeps driver downloads centralized for repeated local/CI runs.

//wdm.cachePath is a WebDriverManager system property.It tells WebDriverManager where to store the downloaded browser driver binaries
// if not found, defaults to the framework's local "drivers" directory.

        String driverCachePath = System.getProperty("wdm.cachePath", "drivers");

        switch (normalizedBrowser) {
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
            case "edge": {

                EdgeOptions options = new EdgeOptions();
                options.addArguments("--disable-gpu");

                if (headless) {
                    options.addArguments("--headless=new");
                    options.addArguments("--window-size=1920,1080");
                }

                try {
                    logger.info("Attempting to setup EdgeDriver using WebDriverManager");

                    WebDriverManager.edgedriver()
                            .cachePath(driverCachePath)
                            .setup();

                    logger.info("EdgeDriver setup successful via WebDriverManager");

                } catch (Exception e) {

                    logger.warn("WebDriverManager failed. Falling back to local EdgeDriver.");
                    logger.warn("Reason: {}", e.getMessage());

                    String localDriverPath = Paths.get(
                            System.getProperty("user.dir"),
                            ConfigManager.getProperty("local.edge.driver.path")
                    ).toString();

                    File localDriver = new File(localDriverPath);

                    if (!localDriver.exists()) {
                        throw new RuntimeException(
                                "Local EdgeDriver not found: " + localDriverPath, e);
                    }

                    System.setProperty("webdriver.edge.driver", localDriverPath);

                    logger.info("Using local EdgeDriver: {}", localDriverPath);
                }

                WebDriver driver = new EdgeDriver(options);
                configureNotificationPermissionsViaPrefs(options);
                options.addArguments("--disable-gpu");

                driverThreadLocal.set(driver);
                allDrivers.put(Thread.currentThread().getId(), driver);

                return;


            }
            default:
                throw new RuntimeException("Unsupported browser: " + browser + ". Supported: chrome, firefox, edge");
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

    private static void configureNotificationPermissionsViaPrefs(EdgeOptions options) {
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
            WebDriver driver = driverThreadLocal.get();
            if (driver == null) {
                return false;
            }
            try {
                driver.getWindowHandles();
                return true;
            } catch (Exception e) {
                driverThreadLocal.remove();
                allDrivers.remove(Thread.currentThread().getId());
                return false;
            }

    }


    public static void quitCurrentThreadDriver() {
        WebDriver driver = driverThreadLocal.get();
        if (driver != null) {
             driver.quit();
             driverThreadLocal.remove();
             allDrivers.remove(Thread.currentThread().getId());
        }
    }

    public static void quitAllDrivers() {
        List<WebDriver> drivers = new ArrayList<>(allDrivers.values());
        for (WebDriver driver : drivers) {
            if (driver == null)
                continue;
            try {
                driver.quit();
            } catch (Exception e) {
                logger.warn("Error quitting driver: {}", e.getMessage());
            }
        }
        allDrivers.clear();
        driverThreadLocal.remove();
        logger.info("All WebDriver sessions closed");
    }



}
