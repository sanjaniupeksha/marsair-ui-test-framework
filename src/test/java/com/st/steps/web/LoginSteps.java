package com.st.steps.web;

import com.st.core.ConfigManager;
import com.st.core.DriverFactory;
import com.st.pages.web.DashBoardPage;
import com.st.pages.web.LoginPage;
import com.st.utils.SoftAssertionUtil;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import org.openqa.selenium.WebDriver;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Duration;


public class LoginSteps {

    private static final Logger logger = LoggerFactory.getLogger(LoginSteps.class);

    // Cucumber creates a NEW instance of this class for every scenario.
    // So plain instance fields are already isolated per scenario/thread —
    // no need for static ThreadLocal here.
    private final WebDriver driver;
    private final LoginPage loginPage;
    private final DashBoardPage dashBoardPage;

    /**
     * Cucumber calls this constructor once per scenario, AFTER the @Before hook
     * has already created and stored the WebDriver in DriverFactory.
     * So the driver is always ready when we get here.
     */
    public LoginSteps() {
        this.driver = DriverFactory.getDriver();
        this.loginPage = new LoginPage(driver);
        this.dashBoardPage = new DashBoardPage(driver);
        logger.debug("LoginSteps instantiated for thread {}", Thread.currentThread().getId());
    }

    @Given("^I navigate to IOMS Web Application with title \"([^\"]*)\" as a valid user$")
    public void i_open_the_application(String expected) {
        if (!DriverFactory.isUserLoggedIn()) {
            logger.info("Opening application URL: {}", ConfigManager.getBaseUrl());
            driver.get(ConfigManager.getBaseUrl());
            driver.manage().window().maximize();
            driver.manage().timeouts().implicitlyWait(Duration.ofSeconds(2));
        }
        loginPage.verifyHomePageTitleContains(expected);
        logger.debug("Application is ready for login flow");
    }

    @When("I click the button {string}")
    public void i_click_the_button(String buttonText) {
        logger.info("Step: I click the button \"{}\"", buttonText);
        if (DriverFactory.isUserLoggedIn()) {
            logger.info("User already logged in; skipping click on '{}'", buttonText);
            return;
        }
        loginPage.verifyLoginWithWogButtonVisible();
        loginPage.clickLoginWithWog();
    }

    @Then("I should be able navigate to IOMS web successfully with correct credentials")
    public void i_should_be_able_enter_with_correct_credentials() {
        logger.info("Step: I should be able navigate to IOMS web successfully with correct credentials");
        if (!DriverFactory.isUserLoggedIn()) {
            String usernameFromConfig = ConfigManager.getLoginUsername();
            String passwordFromConfig = ConfigManager.getLoginPassword();
            loginPage.loginWithCredentials(usernameFromConfig, passwordFromConfig);
            DriverFactory.markUserAsLoggedIn();
        }
        String expectedUserrole = ConfigManager.getExpectedLoginRoleName().replace("_", " ");
        String actualUsername = loginPage.getLoggedInUsername();
        String actualRole = loginPage.getUserRole();
        SoftAssertionUtil.assertEquals(actualUsername, ConfigManager.getLoginUsername(), "Logged-in username should match configured username");
        SoftAssertionUtil.assertEquals(actualRole, expectedUserrole, "Logged-in role should match configured role");
        logger.info("Login verification passed");
    }

    @Then("I click the sidebar and verify it is expanded and displayed")
    public void clickSidebarAndVerifyExpanded() {
        dashBoardPage.clickHamburgerMenu();
        boolean isSidebarDisplayed = dashBoardPage.isSidebarExpandedWithTitle();
        SoftAssertionUtil.assertTrue(isSidebarDisplayed, "Sidebar should be displayed after clicking hamburger menu");
        logger.info("Sidebar expanded and displayed successfully");
    }

    @Then("I should be able to successfully log out of IOMS web application")
    public void iShouldBeAbleToSuccessfullyLoggOutOfIOMSWebApplication() {
        logger.info("Step: Verify logout success");
        loginPage.verifyLoginWithWogButtonVisible();
        DriverFactory.clearLoginStatus();
        SoftAssertionUtil.assertTrue(true, "Logout successful and login button is visible");
    }

    @When("I click on the logout button")
    public void iClickOnTheLogoutButton() {
        logger.info("Step: Click logout button");
        dashBoardPage.clickHamburgerMenu();
        loginPage.clickLogout();
    }

    @When("I Should be able to login again as configured user")
    public void iLoginAgainAsConfiguredUser() {
        logger.info("Step: Login again as configured user");
        loginPage.verifyLoginWithWogButtonVisible();
        loginPage.clickLoginWithWog();
        loginPage.loginWithCredentials(ConfigManager.getLoginUsername(), ConfigManager.getLoginPassword());
        DriverFactory.markUserAsLoggedIn();
    }

    @When("I click the confirm logout button")
    public void iClickTheConfirmLogoutButton() {
        loginPage.confirmLogout();
    }

    @Given("I click on the second logout button on the top Menu")
    public void iClickOnTheSecondLogoutButtonOnTheTopMenu() {
        logger.info("Step: Click logout button on top menu");
        loginPage.clickLogoutOnTopMenu();
    }
}
