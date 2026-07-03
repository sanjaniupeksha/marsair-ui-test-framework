package com.ma.pages.web;

import com.ma.core.ConfigManager;
import com.ma.utils.SeleniumUtils;
import com.ma.utils.SoftAssertionUtil;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

public class MarsAirTicketBookingPage {

    private static final Logger logger = LoggerFactory.getLogger(MarsAirTicketBookingPage.class);

    private final WebDriver driver;
    private String headerText = null;

    private static final Pattern PATTERN =
            Pattern.compile(ConfigManager.getProperty("promoCodePattern"));

    private final By marsAirLogoLink = By.partialLinkText("MarsAir");
    private final By departingDropdown = By.id("departing");
    private final By returningDropdown = By.id("returning");
    private final By promotionalCodeInput = By.id("promotional_code");
    private final By searchButton = By.xpath("//input[@type='submit' and @value='Search']");
    // returns more than 1 element when there are multiple messages
    private final By resultMessage = By.xpath("//h2[normalize-space()='Search Results']/following-sibling::p[not(a)]");
    private final By BackButton = By.partialLinkText("Back");
    By promoMessage = By.cssSelector("p.promo_code");



    public MarsAirTicketBookingPage(WebDriver driver) {
        this.driver = driver;
        logger.debug("MarsAirTicketBookingPage initialized");
    }


    public void verifyHomePageTitleContains() {
        String actualTitle = driver.getTitle();
        SoftAssertionUtil.assertEquals(actualTitle, ConfigManager.getProperty("homePageTitle"), "Home page title verification");
    }

    public void verifyHeadingTitlesLoaded(String headerValueActual) {
        By marsairHeaders = SeleniumUtils.getElementResolvedByVisibleText(headerValueActual);
        Boolean headingDisplayed = SeleniumUtils.isDisplayed(marsairHeaders);
        SoftAssertionUtil.assertTrue(headingDisplayed, "Home page heading  verification failed for heading: " + headerValueActual);

    }

    public void verifyLogoExist() {
        SoftAssertionUtil.assertTrue(SeleniumUtils.isDisplayed(marsAirLogoLink), "MarsAir logo verification failed");
    }

    public void verifyLabelExist(String labelValueActual) {
        By marsairHeadersLabel = SeleniumUtils.getElementResolvedByVisibleText(labelValueActual);
        SoftAssertionUtil.assertTrue(SeleniumUtils.isDisplayed(marsairHeadersLabel),
                "MarsAir label verification failed");
    }

    public void selectDepartingOptin(String month) {
        SeleniumUtils.selectDropdownByVisibleText(month, departingDropdown);
        logger.info("Selected departing city: {}", month);
    }

    public void selectReturningOption(String month) {
        SeleniumUtils.selectDropdownByVisibleText(month, returningDropdown);
        logger.info("Selected returning city: {}", month);
    }

    public void enterPromotionalCode(String code) {
        SeleniumUtils.typeText(promotionalCodeInput, code);
        logger.info("Entered PromotionalCode: {}", code);
    }

    public String getSearchResultMessageText() {
        List<WebElement> messages = SeleniumUtils.getElements(resultMessage);
        String actualmessage = messages.stream()
                .map(ele -> ele.getText().trim())
                .collect(Collectors.joining(" "));
        return actualmessage;
    }

    public void clickSearchButton() {
        SeleniumUtils.clickElement(searchButton);
        logger.info("Clicked on Search button");
    }

    public void verifySearchButtonExists() {
        SoftAssertionUtil.assertTrue(SeleniumUtils.isDisplayed(searchButton), "Search button verified");
    }

    public void clickBackButton() {
        SeleniumUtils.clickElement(BackButton);
        logger.info("Clicked on Back button");
    }

    public List<String> getDropdownOptionsForDeparture(String labelValueActual) {

        return SeleniumUtils.getDropdownOptions(departingDropdown);
    }

    public List<String> getDropdownOptionsForReturn(String labelValueActual) {
            return SeleniumUtils.getDropdownOptions(returningDropdown);

     }


        public boolean isValidCode(String code) {
            if (code == null || !PATTERN.matcher(code).matches()) {
                return false;
            }

            // remove hyphens -> AF3FJK418
            String cleaned = code.replace("-", "");

            // digits positions:
            // X X 9 X X X 9 9 9
            // we only care about digits
            int d1 = Character.getNumericValue(cleaned.charAt(2)); // discount digit
            int d2 = Character.getNumericValue(cleaned.charAt(6));
            int d3 = Character.getNumericValue(cleaned.charAt(7));
            int checkDigit = Character.getNumericValue(cleaned.charAt(8));

            int sum = d1 + d2 + d3;

            return (sum % 10) == checkDigit;
        }

        public int getDiscount(String code) {
            if (!isValidCode(code)) return 0;

            String cleaned = code.replace("-", "");
            return Character.getNumericValue(cleaned.charAt(2)) * 10;
        }




}
