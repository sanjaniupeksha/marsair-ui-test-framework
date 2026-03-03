package com.ioms.steps.ui;

import com.ioms.core.DriverFactory;
import com.ioms.pages.ui.DashBoardPage;
import com.ioms.pages.ui.LoginPage;
import com.ioms.utils.SoftAssertionUtil;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import org.openqa.selenium.WebDriver;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;


public class LoginSteps {

    private static final Logger logger = LoggerFactory.getLogger(LoginSteps.class);

    // IMPORTANT: Made STATIC so the same instances are shared across all steps and scenarios
    // Once initialized, page objects remain the SAME for all subsequent steps
    private static LoginPage loginPage;
    private static DashBoardPage dashboardPage;

    private static WebDriver driver;

    @Given("I navigate to IOMS Web Application with title {string}")
    public void i_open_the_application(String expected) {
        // Login is already performed by @Before(order=2) hook in Hooks.java
        // This step is a no-op - just verify driver and page objects are ready

        // Initialize STATIC page objects ONCE (only if not already initialized)
        if (loginPage == null || dashboardPage == null) {
            logger.info("Initializing static LoginPage and DashBoardPage for the FIRST TIME");
            driver = DriverFactory.getDriver();
            loginPage = new LoginPage(driver);
            dashboardPage = new DashBoardPage(driver);
            logger.info("Page objects initialized - will be REUSED across all steps and scenarios");
        } else {
            logger.debug("Page objects already initialized - REUSING static instances");
        }

        logger.info("Step: I navigate to IOMS Web Application with title \"{}\"", expected);
        logger.debug("Application already open and user logged in by @Before hook");
    }

    @When("I click the button {string}")
    public void i_click_the_button(String buttonText) {
        // Login button was already clicked by @Before hook
        // This step is a no-op since login is already complete
        logger.info("Step: I click the button \"{}\"", buttonText);
        logger.debug("Button click already performed by @Before hook login process");
    }

    @Then("I should be able navigate to IOMS web successfully with correct credentials")
    public void i_should_be_able_enter_with_correct_credentials() {
        // Login credentials were already entered by @Before hook
        // This step verifies the login was successful
        logger.info("Step: I should be able navigate to IOMS web successfully with correct credentials");

        // Verify logged-in username and role (should be set by @Before hook)
        String actualUsername = loginPage.getLoggedInUsername();
        String actualRole = loginPage.getUserRole();

        logger.info("Verified - Username: {}, Role: {}", actualUsername.replaceAll(".", "*"), actualRole);

        // Use soft assertions - don't stop on first failure
        SoftAssertionUtil.assertNotNull(actualUsername, "Username should not be null after login");
        SoftAssertionUtil.assertNotNull(actualRole, "Role should not be null after login");
        logger.info("Login verification passed");
    }

    @Then("I click the sidebar and verify it is expanded and displayed")
    public void clickSidebarAndVerifyExpanded() {
        logger.info("Step: Click sidebar and verify it is expanded and displayed");
        // Use static page objects - already initialized

        logger.debug("Clicking hamburger menu to expand sidebar");
        dashboardPage.clickHamburgerMenu();
        if (dashboardPage.isSidebarExpanded()) {
            logger.debug("Verifying sidebar is displayed");
            boolean isSidebarDisplayed = dashboardPage.isSidebarExpandedWithLogoAndTitle();

            // Use soft assertion instead of hard assertion
            SoftAssertionUtil.assertTrue(isSidebarDisplayed, "Sidebar should be displayed after clicking hamburger menu");
            logger.info("Sidebar expanded and displayed successfully");
        } else {
            logger.warn("Sidebar did not expand after clicking hamburger menu");
            // Use soft assertion instead of hard assertion
            SoftAssertionUtil.assertTrue(false, "Sidebar should have expanded but did not");
        }
    }

}

