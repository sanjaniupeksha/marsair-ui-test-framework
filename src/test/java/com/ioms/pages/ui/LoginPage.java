package com.ioms.pages.ui;

import com.ioms.core.ConfigManager;
import com.ioms.utils.SeleniumUtils;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class LoginPage {

    private static final Logger logger = LoggerFactory.getLogger(LoginPage.class);

    private final WebDriver driver;

    // ...existing locators...
    private final By loginWithWogBtn = By.xpath("//a[normalize-space()='Login With W.O.G']");
    private final By usernameInput = By.id("username");
    private final By passwordInput = By.id("password");
    private final By signInBtn = By.id("kc-login");
    private final By username = By.xpath("//div[@class='text-base']");
    private final By role = By.xpath("//div[contains(@class,'text-sm')]");

    public LoginPage(WebDriver driver) {
        this.driver = driver;
        logger.debug("LoginPage initialized");
    }

    public void verifyLoginWithWogButtonVisible() {
        logger.debug("Verifying 'Login With W.O.G' button is visible");
        SeleniumUtils.waitForVisible(loginWithWogBtn);
        logger.debug("'Login With W.O.G' button is visible");
    }

    public void clickLoginWithWog() {
        logger.debug("Clicking 'Login With W.O.G' button");
        SeleniumUtils.clickElement(loginWithWogBtn);
        logger.debug("'Login With W.O.G' button clicked successfully");
    }

    public void verifyHomePageTitleContains(String expectedTitleSubstring) {
        logger.debug("Verifying page title contains: {}", expectedTitleSubstring);
        // Wait for page to load by checking if title element is visible
        long startTime = System.currentTimeMillis();
        long timeoutMs = ((long) ConfigManager.WEB_DRIVER_WAIT) * 1000;

        while ((System.currentTimeMillis() - startTime) < timeoutMs) {
            String pageTitle = driver.getTitle();
            if (pageTitle != null && pageTitle.contains(expectedTitleSubstring)) {
                logger.debug("Page title verified: {}", pageTitle);
                return;
            }
            try {
                Thread.sleep(100);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                logger.warn("Title verification interrupted: {}", e.getMessage());
                break;
            }
        }
        throw new RuntimeException("Page title does not contain: " + expectedTitleSubstring);
    }

    public void enterUsername(String username) {
        logger.debug("Entering username");
        SeleniumUtils.typeText(usernameInput, username);
        logger.debug("Username entered successfully");
    }

    public void enterPassword(String password) {
        logger.debug("Entering password");
        SeleniumUtils.typeText(passwordInput, password);
        logger.debug("Password entered successfully");
    }

    public void submitLogin() {
        logger.debug("Clicking Sign In button");
        SeleniumUtils.clickElement(signInBtn);

        logger.debug("Waiting for login to complete - Sign In button should disappear");
        SeleniumUtils.waitForInvisibility(signInBtn);
        logger.debug("Login submission completed");
    }

    public void loginWithCredentials(String username, String password) {
        logger.info("Starting login flow");
        enterUsername(username);
        enterPassword(password);
        submitLogin();
        logger.info("Login flow completed");
    }

    public void verifyLoginSuccessful(By successIndicator) {
        logger.debug("Verifying login success by waiting for post-login element");
        SeleniumUtils.waitForVisible(successIndicator);
        logger.info("Login was successful");
    }

    public String getLoggedInUsername() {
        logger.debug("Retrieving logged-in username");
        String displayedUsername = SeleniumUtils.getText(username);
        logger.debug("Username retrieved: {}", displayedUsername.replaceAll(".", "*"));
        return displayedUsername;
    }

    public String getUserRole() {
        logger.debug("Retrieving user role");
        String displayedRole = SeleniumUtils.getText(role);
        logger.info("User role retrieved: {}", displayedRole);
        return displayedRole;
    }

}






