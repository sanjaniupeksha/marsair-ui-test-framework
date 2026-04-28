package com.st.steps.ui;

import com.st.core.ConfigManager;
import com.st.core.DriverFactory;
import com.st.pages.ui.DashBoardPage;
import com.st.pages.ui.LoginPage;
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

    // Static + ThreadLocal: one definition, isolated instance per thread.
    private static final ThreadLocal<LoginPage> LOGIN_PAGE = new ThreadLocal<>();
    private static final ThreadLocal<DashBoardPage> DASHBOARD_PAGE = new ThreadLocal<>();
    private static final ThreadLocal<WebDriver> DRIVER = new ThreadLocal<>();

    private static void initializePages() {
        WebDriver currentDriver = DriverFactory.getDriver();
        if (DRIVER.get() == null
                || DRIVER.get() != currentDriver
                || LOGIN_PAGE.get() == null
                || DASHBOARD_PAGE.get() == null) {
            logger.info("Initializing LoginPage and DashBoardPage for current browser session");
            DRIVER.set(currentDriver);
            LOGIN_PAGE.set(new LoginPage(currentDriver));
            DASHBOARD_PAGE.set(new DashBoardPage(currentDriver));
        }
    }

    private static LoginPage loginPage() {
        initializePages();
        return LOGIN_PAGE.get();
    }

    private static DashBoardPage dashboardPage() {
        initializePages();
        return DASHBOARD_PAGE.get();
    }

    private static WebDriver driver() {
        initializePages();
        return DRIVER.get();
    }

    @Given("^I navigate to IOMS Web Application with title \"([^\"]*)\" as a valid user$")
    public void i_open_the_application(String expected ) {
        WebDriver currentDriver = driver();
        // Open application only when we are not already logged in.
        if (!DriverFactory.isUserLoggedIn()) {
            logger.info("Opening application URL: {}", ConfigManager.getBaseUrl());
            currentDriver.get(ConfigManager.getBaseUrl());
            currentDriver.manage().window().maximize();
            currentDriver.manage().timeouts().implicitlyWait(Duration.ofSeconds(2));
        }
        loginPage().verifyHomePageTitleContains(expected);
        logger.debug("Application is ready for login flow");
    }

    @When("I click the button {string}")
    public void i_click_the_button(String buttonText) {
        logger.info("Step: I click the button \"{}\"", buttonText);

        if (DriverFactory.isUserLoggedIn()) {
            logger.info("User already logged in; skipping click on '{}'", buttonText);
            return;
        }

        loginPage().verifyLoginWithWogButtonVisible();
        loginPage().clickLoginWithWog();
    }

    @Then("I should be able navigate to IOMS web successfully with correct credentials")
    public void i_should_be_able_enter_with_correct_credentials() {
        logger.info("Step: I should be able navigate to IOMS web successfully with correct credentials");

        if (!DriverFactory.isUserLoggedIn()) {
            String usernameFromConfig = ConfigManager.getLoginUsername();
            String passwordFromConfig = ConfigManager.getLoginPassword();
            loginPage().loginWithCredentials(usernameFromConfig, passwordFromConfig);
            DriverFactory.markUserAsLoggedIn();
        }
        String expectedUserrole = ConfigManager.getExpectedLoginRoleName().replace("_" , " ");
        String actualUsername = loginPage().getLoggedInUsername();
        String actualRole = loginPage().getUserRole();
        SoftAssertionUtil.assertEquals(actualUsername, ConfigManager.getLoginUsername(), "Logged-in role should match configured role");
        SoftAssertionUtil.assertEquals(actualRole, expectedUserrole, "Logged-in role should match configured role");
        logger.info("Login verification passed");
    }

    @Then("I click the sidebar and verify it is expanded and displayed")
    public void clickSidebarAndVerifyExpanded() {
        dashboardPage().clickHamburgerMenu();
        boolean isSidebarDisplayed = dashboardPage().isSidebarExpandedWithTitle();
        // Use soft assertion instead of hard assertion
        SoftAssertionUtil.assertTrue(isSidebarDisplayed, "Sidebar should be displayed after clicking hamburger menu");
        logger.info("Sidebar expanded and displayed successfully");

    }


    @Then("I should be able to successfully log out of IOMS web application")
    public void iShouldBeAbleToSuccessfullyLoggOutOfIOMSWebApplication() {
        logger.info("Step: Verify logout success");
        loginPage().verifyLoginWithWogButtonVisible();
        DriverFactory.clearLoginStatus();
        SoftAssertionUtil.assertTrue(true, "Logout successful and login button is visible");
    }

    @When("I click on the logout button")
    public void iClickOnTheLogoutButton() {
        logger.info("Step: Click logout button");
        dashboardPage().clickHamburgerMenu();
        loginPage().clickLogout();
    }

    @When("I Should be able to login again as configured user")
    public void iLoginAgainAsConfiguredUser() {
        logger.info("Step: Login again as configured user");
        loginPage().verifyLoginWithWogButtonVisible();
        loginPage().clickLoginWithWog();
        loginPage().loginWithCredentials(ConfigManager.getLoginUsername(), ConfigManager.getLoginPassword());
        DriverFactory.markUserAsLoggedIn();
    }

    @When("I click the confirm logout button")
    public void iClickTheConfirmLogoutButton() {
       loginPage().confirmLogout();
    }

    @Given("I click on the second logout button on the top Menu")
    public void iClickOnTheSecondLogoutButtonOnTheTopMenu() {
        logger.info("Step: Click logout button on top menu");
        loginPage().clickLogoutOnTopMenu();
    }
}

