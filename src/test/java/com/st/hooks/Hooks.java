package com.st.hooks;

import com.st.core.ConfigManager;
import com.st.core.DriverFactory;
import com.st.pages.ui.LoginPage;
import com.st.utils.ScreenshotUtil;
import com.st.utils.SoftAssertionUtil;
import io.cucumber.java.After;
import io.cucumber.java.Before;
import io.cucumber.java.Scenario;
import org.openqa.selenium.WebDriver;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class Hooks {
    private static final Logger logger = LoggerFactory.getLogger(Hooks.class);

    @Before(order = 0)
    public void initializeThreadConfiguration() {
        ConfigManager.initializeForCurrentThread();
    }

    @Before(order = 1)
    public void beforeScenario() {
        SoftAssertionUtil.clearErrors();
        logger.info("=== Scenario starting | env={} url={} browser={} headless={} role={} ===",
                ConfigManager.getEnv(), ConfigManager.getBaseUrl(),
                ConfigManager.getBrowser(), ConfigManager.isHeadless(), ConfigManager.getLoginRole());
    }

    @Before(order = 2)
    public void initializeDriver() {
        if (DriverFactory.isDriverValid()) {
            return; // Reuse existing session
        }
        if (DriverFactory.isUserLoggedIn()) {
            logger.warn("Browser closed unexpectedly - creating new session");
            DriverFactory.clearLoginStatus();
        }
        DriverFactory.setDriver(ConfigManager.getBrowser());
    }

    @Before(order = 3)
    public void performLogin() {
        if (DriverFactory.isUserLoggedIn()) {
            return; // Already logged in on this thread
        }

        WebDriver driver = DriverFactory.getDriver();
        String roleKey = ConfigManager.getLoginRole();
        String username = ConfigManager.getLoginUsername();
        String password = ConfigManager.getLoginPassword();

        if (username == null || username.isBlank() || password == null || password.isBlank()) {
            throw new IllegalStateException("Missing credentials for role: " + roleKey);
        }

        driver.get(ConfigManager.getBaseUrl());
        driver.manage().window().maximize();

        LoginPage loginPage = new LoginPage(driver);
        loginPage.verifyHomePageTitleContains("IOMS");
        loginPage.verifyLoginWithWogButtonVisible();
        loginPage.clickLoginWithWog();
        loginPage.loginWithCredentials(username, password);

        DriverFactory.markUserAsLoggedIn();
        logger.info("Login completed for role: {}", roleKey);
    }

    @After
    public void afterScenario(Scenario scenario) {
        String name = scenario.getName();
        try {
            if (scenario.isFailed()) {
                logger.error("❌ FAILED: {}", name);
                captureScreenshot(scenario);
            } else {
                logger.info("✅ PASSED: {}", name);
                try {
                    SoftAssertionUtil.assertAll();
                } catch (AssertionError e) {
                    captureScreenshot(scenario);
                    throw e;
                }
                ScreenshotUtil.capturePassedScreenshot(name);
            }
        } finally {
            SoftAssertionUtil.clearErrors();
            if (ConfigManager.isParallelMode()) {
                // Parallel mode: each scenario owns its browser — quit and reset so the
                // thread is clean before TestNG hands it to the next scenario.
                DriverFactory.quitCurrentThreadDriver();
                ConfigManager.resetThreadConfig();
            }
            // Sequential mode: browser and config stay alive.
            // @Before(order=2) isDriverValid() check reuses the open browser.
            // @Before(order=3) isUserLoggedIn() check skips re-login.
            // @AfterClass in the runner calls quitAllDrivers() for final cleanup.
        }
    }

    private void captureScreenshot(Scenario scenario) {
        try {
            ScreenshotUtil.captureFailedScreenshot(scenario.getName());
        } catch (Exception e) {
            logger.warn("Screenshot capture failed: {}", e.getMessage());
        }
    }
}
