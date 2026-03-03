package com.ioms.hooks;

import com.ioms.core.ConfigManager;
import com.ioms.core.DriverFactory;
import com.ioms.pages.ui.LoginPage;
import com.ioms.utils.SoftAssertionUtil;
import io.cucumber.java.After;
import io.cucumber.java.Before;
import org.openqa.selenium.WebDriver;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class Hooks {
    private static final Logger logger = LoggerFactory.getLogger(Hooks.class);

    @Before(order = 0)
    public void beforeScenario() {
        try {
            logger.info("=== Starting Scenario ===");
            logger.info("Running scenario in env: {}", ConfigManager.getEnv());
            logger.info("Base URL: {}", ConfigManager.BASE_URL);
            logger.info("Browser: {}", ConfigManager.BROWSER);
            logger.info("Headless: {}", ConfigManager.HEADLESS);
        } catch (Exception e) {
            logger.error("Error initializing configuration: {}", e.getMessage(), e);
            throw new RuntimeException("Failed to initialize configuration", e);
        }
    }

    @Before(order = 1)
    public void initializeDriver() {
        try {
            logger.info("=== Before Hook: Checking for existing WebDriver ===");

            // Check if driver exists and is still valid (not closed by crash)
            boolean driverValid = DriverFactory.isDriverValid();
            boolean userLoggedIn = DriverFactory.isUserLoggedIn();

            if (driverValid && userLoggedIn) {
                logger.info("Reusing existing WebDriver session - user already logged in");
                logger.info("WebDriver ready for testing");
                // IMPORTANT: 'return;' exits this method immediately.
                // Everything AFTER this return statement will NOT execute.
                // This saves time by skipping expensive driver initialization
                // since we already have a valid driver from the previous scenario.
                return; // Skip driver initialization, reuse existing one
            }

            // If driver was closed or crashed, recover by creating new one
            if (!driverValid && userLoggedIn) {
                logger.warn("Browser closed unexpectedly! Driver is not valid anymore.");
                logger.warn("Clearing login status and creating new browser session");
                DriverFactory.clearLoginStatus();
            }

            // NOTE: The code below only runs if the 'return' above was NOT executed.
            // If we reach here, it means we don't have a valid driver yet,
            // so we need to create a new one.

            logger.info("=== Before Hook: Initializing new WebDriver ===");

            // Initialize driver with browser from system property or config
            String browser = System.getProperty("browser", ConfigManager.BROWSER);
            logger.debug("Initializing driver with browser: {}", browser);
            DriverFactory.setDriver(browser);
            logger.debug("WebDriver initialized successfully");
            logger.info("WebDriver ready for testing");

        } catch (Exception e) {
            logger.error("Failed to initialize WebDriver: {}", e.getMessage(), e);
            throw new RuntimeException("WebDriver initialization failed", e);
        }
    }

    @Before(order = 2)
    public void performLogin() {
        try {
            // Check if user is already logged in - skip login if so
            if (DriverFactory.isUserLoggedIn()) {
                // IMPORTANT: 'return;' exits this method immediately.
                // Everything AFTER this return statement will NOT execute.
                // This optimization skips the entire login process (which takes 3-5 seconds)
                // because the user is already logged in from the previous scenario.
                logger.info("=== Before Hook: User already logged in, skipping login ===");
                logger.info("Ready to execute scenario");
                return;  // Skip login, user already authenticated
                // NOTE: All code after this return will NOT execute
            }

            // NOTE: The code below only runs if the 'return' above was NOT executed.
            // If we reach here, it means the user is not logged in yet,
            // so we need to perform the full login process.

            logger.info("=== Before Hook: Performing Login ===");

            WebDriver driver = DriverFactory.getDriver();

            // Navigate to application
            logger.info("Navigating to: {}", ConfigManager.getBaseUrl());
            driver.get(ConfigManager.getBaseUrl());
            driver.manage().window().maximize();
            logger.debug("Application opened and window maximized");

            // Initialize LoginPage
            LoginPage loginPage = new LoginPage(driver);
            logger.debug("LoginPage object initialized");

            // Get credentials from config
            String username = ConfigManager.getPropertyDecrypted("admin.username");
            String password = ConfigManager.getPropertyDecrypted("admin.password");
            String expectedRole = ConfigManager.getPropertyDecrypted("admin.role");

            if (username == null || username.isBlank() || password == null || password.isBlank()) {
                throw new IllegalStateException("Missing admin.username or admin.password in configuration");
            }

            logger.info("Starting login process for user: {}", username.replaceAll(".", "*"));

            // Perform login
            loginPage.verifyHomePageTitleContains("IOMS");
            loginPage.verifyLoginWithWogButtonVisible();
            loginPage.clickLoginWithWog();

            // Enter credentials and submit
            loginPage.loginWithCredentials(username, password);

            // Verify login success
            String actualUsername = loginPage.getLoggedInUsername();
            String actualRole = loginPage.getUserRole();

            logger.info("Login successful - Username: {}, Role: {}",
                    actualUsername.replaceAll(".", "*"), actualRole);

            // Verify role matches expected
            if (expectedRole != null && !expectedRole.isBlank()) {
                if (!actualRole.equals(expectedRole)) {
                    throw new AssertionError("Role mismatch! Expected: " + expectedRole +
                            " but got: " + actualRole);
                }
                logger.debug("Role verification passed: {}", expectedRole);
            }

            // Mark user as logged in for session reuse
            DriverFactory.markUserAsLoggedIn();

            logger.info("=== Login completed successfully ===");
            logger.info("Ready to execute scenario");

        } catch (Exception e) {
            logger.error("Login failed: {}", e.getMessage(), e);
            throw new RuntimeException("Failed to perform login in before hook", e);
        }
    }

    @After
    public void afterScenario() {
        try {
            // Validate all soft assertions collected during the scenario
            // This will throw AssertionError if any assertion failed
            logger.info("=== Validating All Soft Assertions ===");
            SoftAssertionUtil.assertAll();

            logger.info("=== Scenario Completed Successfully ===");
            logger.info("WebDriver session retained for next scenario");
        } catch (AssertionError e) {
            logger.error("Soft assertion failures detected in scenario: {}", e.getMessage());
            throw e;  // Re-throw to mark scenario as FAILED
        } catch (Exception e) {
            logger.warn("Exception during scenario cleanup: {}", e.getMessage(), e);
        }
    }
}


