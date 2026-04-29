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
     }

    @Before(order = 2)
    public void initializeDriver() {
        if (DriverFactory.isDriverValid()) {
            return; // Reuse existing session
        }
        // If the driver is not valid, it means the browser was closed unexpectedly.
        // Clear login status to force a fresh login in the next step.
        if (DriverFactory.isUserLoggedIn()) {
            logger.warn("Browser closed unexpectedly - creating new session");
            DriverFactory.clearLoginStatus();
        }
        DriverFactory.setDriver(ConfigManager.getBrowser());
    }

    // login is performed in @Before so that
    // 1. in parallel mode, each scenario gets a fresh login session and doesn't interfere with others. No need to call login repeatedly inside.
    // 2. in sequential mode, login is performed only once for the first scenario, then reused for subsequent scenarios on the same thread, saving time.
    // But if an unexpected browser closure happens, the isDriverValid() check will trigger a new session creation and the isUserLoggedIn() check will trigger a new login, so the thread can recover and continue without manual intervention.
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
            // Check soft assertions first — may turn a "passed" scenario into a failure
            // assertAll will throw an AssertionError if any soft assertion failed, which we catch to log and capture screenshot before re-throwing
            SoftAssertionUtil.assertAll();

            // If we reach here, scenario passed with no soft assertion failures
            logger.info("✅ PASSED: {}", name);
            ScreenshotUtil.capturePassedScreenshot(name);

        } catch (AssertionError e) {
            logger.error("❌ FAILED: {}", name);
            ScreenshotUtil.captureFailedScreenshot(name);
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
