package com.st.pages.web;

import com.st.utils.SeleniumUtils;
import com.st.utils.SoftAssertionUtil;
import org.openqa.selenium.By;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.WebDriver;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class LoginPage {

    private static final Logger logger = LoggerFactory.getLogger(LoginPage.class);

    private final WebDriver driver;

    private final By loginWithWogBtn = By.xpath("//a[normalize-space()='Login With W.O.G']");
    private final By usernameInput = By.id("username");
    private final By passwordInput = By.id("password");
    private final By signInBtn = By.id("kc-login");
    private final By username = By.xpath("//div[@class='text-base']");
    private final By role = By.xpath("//div[@class='text-base']/..//div[contains(@class,'text-sm')]");
    private final By logoutButton = By.xpath("//button[.//span[text()='Logout']]");
    private final By userRoleIcon = By.xpath("//div[@role='button']");
    private final By logoutButtonTopMenu = By.xpath("//div[@class='dropdown dropdown-end']//*[contains(text(),' Logout')]");

    // logout confirm dialog locators
    private final By logoutTitle = By.xpath("//h3[text()='Logout']");
    private final By logoutMessage = By.xpath("//p[contains(text(),'Are you sure you want to log out')]");
    private final By cancelButton = By.xpath("//button[text()='Cancel']");
    private final By logoutConfirmButton = By.xpath("//button[contains(@id,'-submit') and normalize-space(.)='Logout']");

    public LoginPage(WebDriver driver) {
        this.driver = driver;
        logger.debug("LoginPage initialized");
    }

    public void verifyLoginWithWogButtonVisible() {
        SeleniumUtils.waitForVisible(loginWithWogBtn);
        logger.debug("'Login With W.O.G' button is visible");
    }

    public void clickLoginWithWog() {
        logger.debug("Clicking 'Login With W.O.G' button");
        SeleniumUtils.clickElement(loginWithWogBtn);
        logger.debug("'Login With W.O.G' button clicked successfully");
    }

    public boolean isLoginRequired() {
        // Login is required only when the main login entry button is visible.
        return SeleniumUtils.isDisplayed(loginWithWogBtn);
    }

    public void verifyHomePageTitleContains(String expectedTitleSubstring) {
        SeleniumUtils.waitForPageLoad();
        logger.debug("Verifying page title contains: {}", expectedTitleSubstring);
        // Wait for page to load by checking if title element is visible
        String pageTitle = driver.getTitle();
        SoftAssertionUtil.assertTrue(pageTitle.contains(expectedTitleSubstring) , "Invalid Title");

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

    public String getLoggedInUsername() {
        logger.debug("Retrieving logged-in username");
        String displayedUsername = SeleniumUtils.getText(username);
        logger.debug("Username retrieved: {}", maskSensitive(displayedUsername));
        return displayedUsername;
    }

    public String getUserRole() {
        logger.debug("Retrieving user role");
        String displayedRole = SeleniumUtils.getText(role);
        logger.info("User role retrieved: {}", displayedRole);
        return displayedRole;
    }

    public void clickLogout() {
        logger.debug("Starting logout flow with confirmation dialog validation");
        // scroll logout button into view to avoid issues with it being hidden behind footer or off-screen
        ((JavascriptExecutor) driver).executeScript(
                "arguments[0].scrollIntoView({block: 'center'});", driver.findElement(logoutButton)
        );
        SeleniumUtils.clickElement(logoutButton);
        SeleniumUtils.sleep(1000); // Wait for dialog animation to complete
        SoftAssertionUtil.assertTrue(driver.findElement(logoutTitle).isDisplayed(), "Logout dialog title should be present");
        SoftAssertionUtil.assertTrue(driver.findElements(logoutMessage).size() == 1, "Logout confirmation message title should be present");

        SeleniumUtils.clickElement(cancelButton);
        SeleniumUtils.waitForInvisibility(logoutTitle);
        SoftAssertionUtil.assertFalse(driver.findElements(logoutMessage).size() == 1, "Logout confirmation message title should not be present after canceling logout");

        // Second click: open dialog again and confirm logout.
        logger.debug("Re-opening logout dialog and confirming logout");
        SeleniumUtils.clickElement(logoutButton);
        logger.info("Logout flow completed successfully");
    }

    public void clickLogoutOnTopMenu() {
        SeleniumUtils.clickElement(userRoleIcon);
        SeleniumUtils.clickElement(logoutButtonTopMenu);

        SeleniumUtils.waitForVisible(logoutTitle);
        SoftAssertionUtil.assertTrue(driver.findElements(logoutMessage).size() == 1, "Logout confirmation message title should be present");
    }

    public void confirmLogout() {
        SeleniumUtils.waitForVisible(logoutTitle);
        SeleniumUtils.waitForVisible(logoutConfirmButton);
        SeleniumUtils.clickElement(logoutConfirmButton);
    }

    private String maskSensitive(String value) {
        if (value == null || value.isEmpty()) {
            return "";
        }
        return "*".repeat(value.length());
    }

}
