package com.ma.hooks;


import com.ma.core.ConfigManager;
import com.ma.core.DriverFactory;
import com.ma.utils.ScreenshotUtil;
import com.ma.utils.SoftAssertionUtil;
import io.cucumber.java.After;
import io.cucumber.java.Before;
import io.cucumber.java.Scenario;
import org.openqa.selenium.WebDriver;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class Hooks {
    private static final Logger logger = LoggerFactory.getLogger(Hooks.class);

    /**
     * Initializes thread-specific configuration before every scenario.
     *
     * Configuration values (browser, environment, base URL, etc.)
     * are resolved using the following priority:
     * CLI (-D) → testng.xml → default values
     * The resolved values are stored in ThreadLocal so each
     * parallel thread has its own isolated configuration.
     */
    @Before(order = 0)
    public void initializeThreadConfiguration() {
        ConfigManager.initializeForCurrentThread();
    }

    /**
     * Clears any soft assertion failures from previous scenarios.
     * This ensures every scenario starts with a clean assertion state.
     */
    @Before(order = 1)
    public void beforeScenario() {
        SoftAssertionUtil.clearErrors();
    }

    /**
     * Creates a browser for the current thread if one does not already exist.
     * Sequential execution:
     * - Reuses the existing browser for better performance.
     * Parallel execution:
     * - Each thread gets its own isolated WebDriver instance
     *   through ThreadLocal.
     */

    @Before(order = 2)
    public void initializeDriver() {
        if (DriverFactory.isDriverValid()) {
            return; // Reuse existing session
        }
        DriverFactory.setDriver(ConfigManager.getBrowser());
    }

    /**
     * Prepares the browser for scenario execution.
     * <p>
     * Opens the configured application URL and maximizes
     * the browser window.
     */

    @Before(order = 3)
    public void performLogin() {
        if (!DriverFactory.isDriverValid()) {
            throw new IllegalStateException("WebDriver is not initialized. Ensure browser driver setup succeeds before login.");
        }
        WebDriver driver = DriverFactory.getDriver();
        driver.manage().window().maximize();
    }


    /**
     * Performs post-scenario activities.
     * <p>
     * 1. Executes accumulated soft assertions.
     * 2. Captures a screenshot for reporting.
     * 3. Clears assertion state.
     * 4. In parallel mode:
     * - quits the current thread's browser
     * - clears ThreadLocal configuration
     * to prevent stale state when TestNG
     * reuses worker threads.
     */

    @After
    public void afterScenario(Scenario scenario) {
        String scenarioName = scenario.getName();
        boolean isWebScenario = DriverFactory.isDriverValid();
        try {
            SoftAssertionUtil.assertAll();
            logger.info("✅ PASSED: {}", scenarioName);
            if (isWebScenario) ScreenshotUtil.captureScreenshot("PASSED_" + scenarioName);

        } catch (AssertionError e) {
            logger.error("❌ FAILED: {}", scenarioName);
            if (isWebScenario) ScreenshotUtil.captureScreenshot("FAILED_" + scenarioName);
            throw e;

        } finally {
            SoftAssertionUtil.clearErrors();

            if (ConfigManager.isParallelMode()) {
                DriverFactory.quitCurrentThreadDriver();
                ConfigManager.resetThreadConfig();
            }
        }
    }
}
