package com.ioms.pages.ui;

import com.ioms.utils.SeleniumUtils;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.interactions.Actions;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.testng.Assert;

/**
 * Page Object for Participants Absence Requests page.
 * Uses SeleniumUtils for all interactions.
 * No PageFactory - manual element locators only.
 */
public class ParticipantsAbsenceRequestsPage {
    private static final Logger logger = LoggerFactory.getLogger(ParticipantsAbsenceRequestsPage.class);

    private final WebDriver driver;
    private String participant;

    // Element locators (By locators instead of @FindBy)
    private final By absenceRequests = By.xpath("//a[@data-tip='Participants Absence Requests']");
    private final By absenceRequestsHeader = By.xpath("//h4[contains(text(),'Absence Requests')]");
    private final By createabsenceRequestBtn = By.xpath("//button[text()=' Create Absence Request']");
    private final By createabsenceRequestHeader = By.xpath("//h3[text()='Create Participant Absence Request']");
    private final By cancelButton = By.xpath("//button[text()='Close']");
    private final By courseNameDropdown = By.xpath("//span[text()='Course Name ']/ancestor::div[3]//input");
    private final By watchNameDropdown = By.xpath("//span[text()='Select watch ']/ancestor::div[3]//input");
    private final By participantNameDropdown = By.xpath("//span[text()='Select participant ']/ancestor::div[3]//input");
    private final By incidentLogDropdown = By.xpath("//span[text()='Related Medical/Non-Medical Log ']/ancestor::div[3]//input");
    private final By courseNameLabel = By.xpath("//span[text()='Course Name ']/span");
    private final By watchLabel = By.xpath("//span[text()='Select watch ']/span");
    private final By participantLabel = By.xpath("//span[text()='Select participant ']/span");
    private final By reasonLabel = By.xpath("//span[text()='Reason ']/span");
    private final By medicalNonMedicalLogLabel = By.xpath("//span[text()='Related Medical/Non-Medical Log ']/span");
    private final By remarksTextbox = By.id("Remarks");
    private final By participantNameFilter = By.id("name");
    private final By clearAll = By.xpath("//button[text()='Clear All']");
    private final By statusFilter = By.xpath("//span[text()='Status ']/ancestor::div[3]//input");
    private final By submitBtn = By.xpath("//button[text()=' Submit Request']");
    private final By respondBtn = By.xpath("//button[text()='Respond']");
    private final By approveRadioBtn = By.xpath("//label[text()=' Approved ']/input");
    private final By messageTextBox = By.id("Message");
    private final By deleteButton = By.xpath("//div[@data-tip='Delete']/button");

    /**
     * Constructor for ParticipantsAbsenceRequestsPage.
     * Initializes the page object with a WebDriver instance.
     *
     * @param driver WebDriver instance
     */
    public ParticipantsAbsenceRequestsPage(WebDriver driver) {
        this.driver = driver;
        logger.debug("ParticipantsAbsenceRequestsPage initialized");
    }

    public void navigateToAbsenceRequests() {
        logger.info("Navigating to Absence Requests");
        SeleniumUtils.clickElement(absenceRequests);
        SeleniumUtils.waitForVisible(absenceRequestsHeader);
        logger.debug("Navigated to Absence Requests page");
    }

    public void clickCreateAbsenceRequests() {
        logger.info("Clicking Create Absence Request button");
        SeleniumUtils.clickElement(createabsenceRequestBtn);
        SeleniumUtils.waitForVisible(createabsenceRequestHeader);
        boolean value = SeleniumUtils.isDisplayed(By.xpath("//span[text()='Participant Details: ']"));
        Assert.assertTrue(value, "Participant Details section should be displayed");
        logger.debug("Create Absence Request form opened successfully");
    }

    public void cancel() {
        logger.info("Canceling absence request");
        SeleniumUtils.sleep(2);
        SeleniumUtils.scrollIntoView(cancelButton);
        SeleniumUtils.sleep(1);
        SeleniumUtils.clickElement(cancelButton);
        SeleniumUtils.waitForVisible(absenceRequestsHeader);
        logger.debug("Absence request cancelled");
    }

    public void fillCreateAbsenceRequest(String courseName, String watch, String participantName) {
        logger.info("Filling absence request form - Course: {}, Watch: {}, Participant: {}", courseName, watch, participantName);
        participant = participantName;
        SeleniumUtils.sleep(1);
        selectDropdown(courseNameDropdown, courseName);
        selectDropdown(watchNameDropdown, watch);
        selectDropdown(participantNameDropdown, participantName);
        logger.debug("Absence request form filled");
    }

    public void selectReason(String reason, String log, String remarks) {
        logger.info("Selecting reason: {}, Log: {}, Remarks: {}", reason, log, remarks);
        By reasonRadio = By.xpath("//label[text()=' " + reason + " ']/input");
        SeleniumUtils.clickElement(reasonRadio);
        if (reason.equals("Incident-related")) {
            selectDropdown(incidentLogDropdown, "MED");
        }
        SeleniumUtils.typeText(remarksTextbox, remarks);
        logger.debug("Reason selected and remarks filled");
    }

    public void saveRequest() {
        logger.info("Saving absence request");
        SeleniumUtils.scrollIntoView(submitBtn);
        SeleniumUtils.clickElement(submitBtn);
        logger.debug("Submit button clicked");
    }

    public void searchRequestCreatedInTable() {
        logger.info("Searching for request in table");
        SeleniumUtils.sleep(2);
        SeleniumUtils.clickElement(clearAll);
        SeleniumUtils.sleep(2);
        SeleniumUtils.clickElement(participantNameFilter);
        SeleniumUtils.typeText(participantNameFilter, participant);
        SeleniumUtils.sleep(3);
        logger.debug("Table filtered by participant name");
    }

    public void selectStatusFilter() {
        logger.info("Selecting status filter");
        SeleniumUtils.clickElement(statusFilter);
        Actions action = new Actions(driver);
        SeleniumUtils.sleep(1);
        WebElement firstOption = SeleniumUtils.waitForVisible(By.id("data-undefined"));
        action.moveToElement(firstOption).click().perform();
        SeleniumUtils.sleep(1);
        SeleniumUtils.clickElement(statusFilter);
        SeleniumUtils.sleep(1);
        WebElement secondOption = SeleniumUtils.waitForVisible(By.id("data-0"));
        action.moveToElement(secondOption).click().perform();
        SeleniumUtils.sleep(5);
        logger.debug("Status filter applied");
    }

    public void verifySameParticipantSelection() {
        logger.info("Verifying same participant selection error");
        int size = driver.findElements(By.xpath("//span[text()='A pending or approved request exists for this participant. Please select another participant']")).size();
        Assert.assertTrue(size > 0, "Error message should be displayed");
        cancel();
        logger.debug("Same participant error verified");
    }

    public void approve() {
        logger.info("Approving request");
        SeleniumUtils.hover(respondBtn);
        SeleniumUtils.clickElement(respondBtn);
        SeleniumUtils.clickElement(approveRadioBtn);
        logger.debug("Request approved");
    }

    public void delete() {
        logger.info("Deleting request");
        SeleniumUtils.hover(deleteButton);
        SeleniumUtils.clickElement(deleteButton);
        logger.debug("Delete action performed");
    }

    public void checkMandatory() {
        logger.info("Checking mandatory fields");
        String option = "Incident-related";
        String courseNameText = SeleniumUtils.getText(courseNameLabel);
        Assert.assertEquals(courseNameText, "*", "Course Name should be marked as mandatory");
        String participantText = SeleniumUtils.getText(participantLabel);
        Assert.assertEquals(participantText, "*", "Participant should be marked as mandatory");
        String watchText = SeleniumUtils.getText(watchLabel);
        Assert.assertEquals(watchText, "*", "Watch should be marked as mandatory");
        String reasonText = SeleniumUtils.getText(reasonLabel);
        Assert.assertEquals(reasonText, "*", "Reason should be marked as mandatory");
        SeleniumUtils.clickElement(By.xpath("//label[text()=' " + option + " ']/input"));
        SeleniumUtils.sleep(1);
        String medicalText = SeleniumUtils.getText(medicalNonMedicalLogLabel);
        Assert.assertEquals(medicalText, "*", "Medical/Non-Medical Log should be marked as mandatory");
        logger.debug("All mandatory fields verified");
    }

    public void selectDropdown(By dropdownLocator, String value) {
        logger.debug("Selecting dropdown value: {}", value);
        Actions action = new Actions(driver);
        SeleniumUtils.clickElement(dropdownLocator);
        SeleniumUtils.sleep(2);
        SeleniumUtils.typeText(dropdownLocator, value);
        SeleniumUtils.sleep(3);
        WebElement option = SeleniumUtils.waitForVisible(By.id("data-0"));
        action.moveToElement(option).click().perform();
        SeleniumUtils.sleep(2);
        logger.debug("Dropdown option selected: {}", value);
    }
}
