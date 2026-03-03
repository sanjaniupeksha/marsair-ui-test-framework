package com.ioms.core;

import org.openqa.selenium.WebDriver;
import org.testng.annotations.AfterMethod;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.Parameters;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;


/**
 * BaseTest provides TestNG setup/teardown for Selenium tests.
 * <p>
 * <b>What it does:</b>
 * <ul>
 *   <li>Reloads ConfigManager for per-test environment switching (SIT/UAT).</li>
 *   <li>Initializes and quits WebDriver via DriverFactory.</li>
 *   <li>Provides protected getDriver() for subclasses.</li>
 *   <li>Uses SLF4J for logging.</li>
 * </ul>
 * <b>When to use:</b> Extend this class for your test classes to get automatic driver and config management.
 * <b>Example:</b>
 * <pre>
 *   public class MyTest extends BaseTest {
 *       "@Test"
 *       public void testSomething() {
 *           getDriver().get(ConfigManager.BASE_URL);
 *           // ... *
 *   }
 * </pre>
 * <b>Debugging:</b> Logs all setup/teardown actions and environment switching.
 */
public class BaseTest {
    private static final Logger logger = LoggerFactory.getLogger(BaseTest.class);

    /**
     * TestNG @BeforeMethod: sets up config and driver for each test method.
     * Reloads config if env parameter is provided, then initializes driver.
     * Logs all actions for debugging and onboarding.
     * @param browser Browser name (optional, can be set via config or system property)
     * @param env Environment name (optional, e.g., sit, uat)
     */
    @BeforeMethod(alwaysRun = true)
    @Parameters({"browser", "env"})
    public void setUp(String browser, String env) {
        if (env != null && !env.isBlank()) {
            logger.info("[BaseTest] Reloading config for env={}", env);
            ConfigManager.reload(env);
        } else {
            // Ensure configuration is loaded at least once
            logger.debug("[BaseTest] Using default or previously loaded environment: {}", ConfigManager.getEnv());
            ConfigManager.getEnv();
        }
        logger.info("[BaseTest] Initializing driver for browser={}", browser);
        DriverFactory.setDriver(browser);
    }

    /**
     * TestNG @AfterMethod: quits driver after each test method.
     * Logs action for debugging.
     */
    @AfterMethod(alwaysRun = true)
    public void tearDown() {
        logger.info("[BaseTest] Quitting driver after test method");
        DriverFactory.quitDriver();
    }
}
