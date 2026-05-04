package com.st.pages.web;

import com.st.utils.FileManagerUtil;
import com.st.utils.SeleniumUtils;
import com.st.utils.SoftAssertionUtil;
import lombok.Getter;
import lombok.Setter;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.interactions.Actions;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.File;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

public class BroadcastMessagesPage {

    private static final Logger logger = LoggerFactory.getLogger(BroadcastMessagesPage.class);

    private final WebDriver driver;

    private final By broadcastMessagesSidebarButton = By.xpath("//a[@data-tip='Broadcast Messages'] | //span[normalize-space()='Broadcast Messages']/ancestor::a[1]");
    private final By broadcastMessageHeader = By.xpath("//h4[text()='Broadcast Messages']");
    private final By createBroadcastMessageBtn = By.xpath("//a[text()=' Create Broadcast Message']");
    private final By createNewBroadcastMessageHeader = By.xpath("//li[text()='Create New Broadcast Message']");
    private final By textBoxMessageTitle = By.id("title");
    private final By labelMessageTitle = By.xpath("//span[text()='Message Title ']/span");
    private final By textBoxMessageContent = By.id("content");
    private final By labelMessageContent = By.xpath("//span[text()='Message Content ']/span");
    private final By labelUsers = By.xpath("//span[text()='Users ']/span");
    private final By dropdownUsers = By.xpath("//span[text()='Users ']/following::input[1]");
    private final By dropdownUsersList = By.xpath("//ul[@role='listbox' and @class=' overflow-x-auto']");
    private final By buttonSendMessage = By.xpath("//button[text()='Send Message']");
    private final By buttonCancel = By.xpath("//a[text()='Cancel']");
    private final By broadCastMessagesLinkText = By.linkText("Broadcast Messages");
    private final By successMessage = By.xpath("//span[text()='Send broadcast message successfully']");

    // Upload section elements
    private final By uploadAttachmentsHeading = By.xpath("//h2[contains(text(), 'Upload Attachments')]");
    private final By imagesSubheading = By.xpath("//h3[contains(text(), 'Images')]");
    private final By uploadLimitText = By.xpath("//p[contains(text(), 'Can upload up to 3 images')]");
    private final By fileUploadInput = By.xpath("//input[@type='file' and contains(@accept, 'image/')]");

    @Getter
    @Setter
    private String messageTitle;

    @Getter
    @Setter
    private String messageContent;

    private int NumUsersSelected;
    private final DateTimeFormatter dateTimeFormatter = DateTimeFormatter.ofPattern("dd MMM yyyy, HH:mm");

    public BroadcastMessagesPage(WebDriver driver) {
        this.driver = driver;
    }

    public void navigateToBroadcastMessages() {
        logger.info("Navigating to Broadcast Messages page");
        try {
            SeleniumUtils.waitForClickable(broadcastMessagesSidebarButton);
            SeleniumUtils.clickElement(broadcastMessagesSidebarButton);
            logger.debug("Broadcast Messages button clicked");

            SeleniumUtils.waitForVisible(broadcastMessageHeader);
            logger.info("Successfully navigated to Broadcast Messages page");
        } catch (Exception e) {
            logger.error("Failed to navigate to Broadcast Messages: {}", e.getMessage(), e);
            throw new RuntimeException("Failed to navigate to Broadcast Messages", e);
        }
    }

    public void clickCreateBroadcastMessage() {
        logger.info("Clicking Create Broadcast Message button");
        SeleniumUtils.clickElement(createBroadcastMessageBtn);
        SeleniumUtils.waitForVisible(createNewBroadcastMessageHeader);
        logger.info("Create New Broadcast Message form loaded");
    }

    public void verifyBroadcastMessagesBreadcrumbNavigation() {
        SeleniumUtils.sleep(2);
        logger.info("Clicking Create Broadcast Message button");
        SeleniumUtils.clickElement(createBroadcastMessageBtn);
        SeleniumUtils.waitForVisible(createNewBroadcastMessageHeader);
        logger.info("Create New Broadcast Message form loaded");
        SeleniumUtils.clickElement(broadCastMessagesLinkText);
        logger.debug("Broadcast Messages link clicked");
        SeleniumUtils.waitForVisible(broadcastMessageHeader);
        logger.info("Back to Broadcast Messages page");
    }

    public void fillBroadcastMessageForm(String title, String content, ArrayList<String> users) {
        logger.info("Starting to fill Broadcast Message form");

        DateTimeFormatter dtf = DateTimeFormatter.ofPattern("yyyy/MM/dd HH:mm:ss");
        LocalDateTime now = LocalDateTime.now();


        fillMessageContent(content, dtf, now);
        selectUsers(users);
        fillMessageTitle(title, dtf, now);
        logger.info("Broadcast Message form filled successfully");
        verifySelectedUsers(users);
    }

    private void fillMessageTitle(String title, DateTimeFormatter dtf, LocalDateTime now) {
        logger.debug("Filling message title field");

        String titleLabel = SeleniumUtils.getText(labelMessageTitle);
        SoftAssertionUtil.assertEquals(titleLabel, "*", "Message Title should be marked as required");

        this.messageTitle = title + "_" + dtf.format(now);
        SeleniumUtils.typeText(textBoxMessageTitle, this.messageTitle);
        logger.debug("Message title entered: {}", this.messageTitle);
    }

    private void fillMessageContent(String content, DateTimeFormatter dtf, LocalDateTime now) {
        logger.debug("Filling message content field");

        String contentLabel = SeleniumUtils.getText(labelMessageContent);
        SoftAssertionUtil.assertEquals(contentLabel, "*", "Message Content should be marked as required");

        this.messageContent = content + "_" + dtf.format(now);
        SeleniumUtils.typeText(textBoxMessageContent, this.messageContent);
        logger.debug("Message content entered: {}", this.messageContent);
    }

    private void selectUsers(ArrayList<String> users) {
        logger.info("Selecting {} users from dropdown", users.size());

        String usersLabel = SeleniumUtils.getText(labelUsers);
        SoftAssertionUtil.assertEquals(usersLabel, "*", "Users should be marked as required");

        Actions action = new Actions(driver);
        for (String user : users) {
            logger.debug("Selecting user: {}", user);

            SeleniumUtils.clickElement(dropdownUsers);
            SeleniumUtils.waitForVisible(dropdownUsersList);
            SeleniumUtils.typeText(dropdownUsers, user);

            SeleniumUtils.sleep(1000);
            WebElement userOption = SeleniumUtils.waitForClickable(By.id("data-1"));
            action.moveToElement(userOption).click().perform();

            logger.debug("User {} selected", user);
            SeleniumUtils.sleep(500);
        }

        SeleniumUtils.sleep(500);
        NumUsersSelected = users.size();
    }

    private void verifySelectedUsers(ArrayList<String> users) {
        logger.debug("Verifying selected users are displayed");
        for (String user : users) {
            SeleniumUtils.sleep(500);
              SoftAssertionUtil.assertTrue(
                    driver.findElements(By.xpath("//span[text()='" + user + "']")).size() == 1,
                    "User " + user + " should be displayed"
            );
            logger.debug("User {} verified as selected", user);
        }
        SeleniumUtils.sleep(500);
    }

    public void sendBroadcastMessage() {
        logger.info("Sending broadcast message");

        SeleniumUtils.waitForVisible(buttonCancel);
        SeleniumUtils.clickElement(buttonSendMessage);
        logger.debug("Send Message button clicked");
        SeleniumUtils.sleep(1);
        SeleniumUtils.waitForVisible(successMessage);
        logger.info("Broadcast message sent successfully");
        SeleniumUtils.sleep(1);
    }

    public void verifyUploadSectionTexts() {
        logger.info("Verifying upload section text elements");
        
        // Verify "Upload Attachments" heading
        String actualUploadHeading = SeleniumUtils.getText(uploadAttachmentsHeading);
        SoftAssertionUtil.assertEquals(actualUploadHeading, "Upload Attachments", 
            "Upload Attachments heading should be displayed");
        logger.debug("Upload Attachments heading verified");
        
        // Verify "Images" subheading
        String actualImagesSubheading = SeleniumUtils.getText(imagesSubheading);
        SoftAssertionUtil.assertEquals(actualImagesSubheading, "Images", 
            "Images subheading should be displayed");
        logger.debug("Images subheading verified");
        
        // Verify upload limit text
        String actualLimitText = SeleniumUtils.getText(uploadLimitText);
        SoftAssertionUtil.assertContains(actualLimitText, "Can upload up to 3 images", 
            "Upload limit text should indicate maximum 3 images");
        logger.debug("Upload limit text verified");
        
        logger.info("All upload section texts verified successfully");
    }

    public void uploadImages(String ImagePaths, String imagecount) {
        logger.info("Uploading {} image(s) to broadcast message");
        int count = Integer.parseInt(imagecount);
        List<File> imagesToUpload = FileManagerUtil.loadImagesByCount(ImagePaths,count);

        for (File image : imagesToUpload) {
            logger.debug("Uploading image: {}", image.getName());
            SeleniumUtils.uploadInput(fileUploadInput, image.getAbsolutePath().toString());
            SeleniumUtils.sleep(1000);
        }
            SeleniumUtils.sleep(2);
            logger.info("Image upload completed");
    }

    public void cancelBroadcastMessage() {
        SeleniumUtils.clickElement(buttonCancel);
        logger.debug("Cancel button clicked");
        SeleniumUtils.waitForVisible(broadcastMessageHeader);
        logger.info("Broadcast message cancelled, back to messages list");
    }

    public String getTableHeader(String headerIndex) {
        logger.debug("Getting table header at index: {}", headerIndex);
        String headerXpath = "(//th[@role='columnheader'])[" + headerIndex + "]";
        String headerText = SeleniumUtils.getText(By.xpath(headerXpath));
        logger.debug("Table header: {}", headerText);
        return headerText;
    }

    public String getTableValue(String columnIndex) {
        logger.debug("Getting table value at column index: {}", columnIndex);
        String cellXpath = "(//td[@role='cell'])[" + columnIndex + "]";
        String cellValue = SeleniumUtils.getText(By.xpath(cellXpath));
        logger.debug("Table cell value: {}", cellValue);
        return cellValue;
    }

    public void VerifyMessageExistInTable(LocalDateTime messageSentTime) {
        logger.info("Verifying message exists in table");

        String actualTitle = getTableValue("1");
        SoftAssertionUtil.assertEquals(actualTitle, messageTitle, "Message title in table");

        String actualContent = getTableValue("2");
        SoftAssertionUtil.assertEquals(actualContent, messageContent, "Message content in table");

        String actualDateTime = getTableValue("4");
        String expectedDateTime = dateTimeFormatter.format(messageSentTime);
        SoftAssertionUtil.assertEquals(actualDateTime.split(":")[0], expectedDateTime.split(":")[0], "Message date time in table");

        String actualNoSent = getTableValue("5");
        SoftAssertionUtil.assertEquals(actualNoSent, String.valueOf(NumUsersSelected), "Number of users sent in table");

        String actualNoSeen = getTableValue("6");
        SoftAssertionUtil.assertEquals(actualNoSeen, "0", "Number of seen in table");

        String actualNoAcknowledged = getTableValue("7");
        SoftAssertionUtil.assertEquals(actualNoAcknowledged, "0", "Number of acknowledged in table");

        logger.info("Message verification completed");
    }
}
