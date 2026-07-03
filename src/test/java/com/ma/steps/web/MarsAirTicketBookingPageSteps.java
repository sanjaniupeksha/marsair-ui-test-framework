package com.ma.steps.web;

import com.ma.core.ConfigManager;
import com.ma.core.DriverFactory;
import com.ma.pages.web.MarsAirTicketBookingPage;
import com.ma.utils.SoftAssertionUtil;
import io.cucumber.datatable.DataTable;
import io.cucumber.java.PendingException;
import io.cucumber.java.en.And;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import org.openqa.selenium.WebDriver;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Duration;
import java.util.List;

public class MarsAirTicketBookingPageSteps {

    private static final Logger logger = LoggerFactory.getLogger(MarsAirTicketBookingPageSteps.class);

    private final WebDriver driver;
    private final MarsAirTicketBookingPage marsAirHomePage;

    public MarsAirTicketBookingPageSteps() {
        this.driver = DriverFactory.getDriver();
        this.marsAirHomePage = new MarsAirTicketBookingPage(driver);
        logger.debug("MarsAirTicketBookingPageSteps instantiated for thread {}", Thread.currentThread().getId());
    }

    @Given("The user navigates to the MarsAir home page")
    public void i_navigate_to_mars_air_web_application() {
        logger.info("Opening application URL: {}", ConfigManager.getBaseUrl());
        driver.get(ConfigManager.getBaseUrl());
        driver.manage().window().maximize();
        driver.manage().timeouts().implicitlyWait(Duration.ofSeconds(2));
        marsAirHomePage.verifyHomePageTitleContains();
        logger.info("MarsAirTicketBookingPageSteps home page verified successfully");

    }

    @When("^The user selects departure date (.*) and return date (.*) and (.*) PromoCode$")
    public void the_mars_air_home_page_is_displayed(String departureDate, String returnDate, String promoCode) {
        if(!departureDate.equalsIgnoreCase("Empty"))
        {
            marsAirHomePage.selectDepartingOptin(departureDate);
            logger.info("MarsAirTicketBookingPageSteps departure date selected successfully");
        }
        if(!returnDate.equalsIgnoreCase("Empty"))
        {
            marsAirHomePage.selectReturningOption(returnDate);
            logger.info("MarsAirTicketBookingPageSteps return date selected successfully");
        }
        if(!promoCode.equalsIgnoreCase("Empty"))
        {
            marsAirHomePage.enterPromotionalCode(promoCode);
            logger.info("MarsAirTicketBookingPageSteps promo code entered successfully");
        }
        logger.info("MarsAirTicketBookingPageSteps return and departure selected successfully");
    }

    @And("The user clicks on the search button")
    public void the_user_clicks_on_search_button() throws InterruptedException {
        marsAirHomePage.clickSearchButton();

    }

    @Then("^The user should see (.*) search result message$")
    public void the_user_should_see_search_results_page_with_message(String expectedMessage) {

        String actualMessage = marsAirHomePage.getSearchResultMessageText();
        SoftAssertionUtil.assertTrue(actualMessage.equals(expectedMessage), "Expected " +
                "'" + expectedMessage + "' but found '" + actualMessage + "'");

        marsAirHomePage.clickBackButton();
    }

    @Then("The user should see the MarsAir logo with heading text {string}")
    public void theUserShouldSeeTheMarsAirLogoWithHeadingText(String headingText1) {
        marsAirHomePage.verifyLogoExist();
        marsAirHomePage.verifyHeadingTitlesLoaded(headingText1);
    }

    @And("The user should see the subheading text {string}")
    public void theUserShouldSeeTheSubheadingText(String headingText2) {
        // Write code here that turns the phrase above into concrete actions
        marsAirHomePage.verifyHeadingTitlesLoaded(headingText2);
    }

    @Then("the user should see a {string} dropdown containing all months")
    public void verifyDropdownOptions(String dropdownNameField, DataTable dataTable) {
        marsAirHomePage.verifyLabelExist(dropdownNameField);

        List<String> expectedDropdownOptions = dataTable.asList(String.class);

        List<String> actualOptions = null;
        if(dropdownNameField.equalsIgnoreCase("Departing"))
        {
           actualOptions = marsAirHomePage.getDropdownOptionsForDeparture(dropdownNameField);

        }
        else if(dropdownNameField.equalsIgnoreCase("Returning"))
        {
            actualOptions = marsAirHomePage.getDropdownOptionsForReturn(dropdownNameField);

        }

        SoftAssertionUtil.assertEquals(expectedDropdownOptions, actualOptions , "Dropdown options verification for " + dropdownNameField);


    }


    @Then("User should see a {string} text field with search button")
    public void userShouldSeeATextField(String promoCodeField) {
        marsAirHomePage.verifyLabelExist(promoCodeField);
        marsAirHomePage.verifySearchButtonExists();
    }

    @Then("^The user should see (.*) search result message for (.*) PromoCode (.*)$")
    public void theUserShouldSeeSearchResultMessageForPromoCode(String searchResultMessage, String validity, String promoCode) {
        String actualMessage = marsAirHomePage.getSearchResultMessageText();

        String expectedMessage = searchResultMessage.replace("{promoCode}", promoCode);

        if ("valid".equalsIgnoreCase(validity)) {

            int discount = marsAirHomePage.getDiscount(promoCode);

            expectedMessage = expectedMessage.replace("{discount}", String.valueOf(discount));

        } else if ("invalid".equalsIgnoreCase(validity)) {

            // nothing extra needed
            // already replaced promoCode above

        } else {
            // optional fallback (or throw exception)
            throw new IllegalArgumentException("Unknown validity type: " + validity);
        }

        SoftAssertionUtil.assertTrue(
                actualMessage.equals(expectedMessage),
                "Expected '" + expectedMessage + "' but found '" + actualMessage + "'"
        );
    }
}
