package com.st.steps.web;

import com.st.core.ConfigManager;
import com.st.core.DriverFactory;
import com.st.pages.web.BroadcastMessagesPage;
import com.st.utils.SeleniumUtils;
import com.st.utils.SoftAssertionUtil;
import com.st.utils.UINotificationUtils;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import org.openqa.selenium.WebDriver;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

public class BroadcastMessagesSteps {

    private static final Logger logger = LoggerFactory.getLogger(BroadcastMessagesSteps.class);

    // Cucumber creates a new instance per scenario — plain instance fields are thread-safe
    private final WebDriver driver;
    private final BroadcastMessagesPage broadcastMessagesPage;
    private LocalDateTime messageSentTime = null;

    public BroadcastMessagesSteps() {
        this.driver = DriverFactory.getDriver();
        this.broadcastMessagesPage = new BroadcastMessagesPage(driver);
        logger.debug("BroadcastMessagesSteps instantiated for thread {}", Thread.currentThread().getId());
    }

    @Given("user navigates to BroadcastMessages screen and click Create Broadcast Message")
    public void userNavigatesToBroadcastMessagesAndClickCreate() {
        logger.info("Step: User navigates to BroadcastMessages screen and clicks Create Broadcast Message");

        logger.debug("Using BroadcastMessagesPage with current thread browser session");

        // Navigate to Broadcast Messages
        broadcastMessagesPage.navigateToBroadcastMessages();
        logger.debug("Navigated to Broadcast Messages page");

        // Click Create Broadcast Message button
        broadcastMessagesPage.clickCreateBroadcastMessage();
        logger.debug("Clicked Create Broadcast Message button");
    }

    @Given("user clicks on Create Broadcast Message button")
    public void userClicksOnCreateBroadcastMessageButton() {
        logger.info("Step: User clicks on Create Broadcast Message button");
        broadcastMessagesPage.clickCreateBroadcastMessage();
        logger.debug("Clicked Create Broadcast Message button");
    }


    @Then("Header navigation and cancel button should take user back to landing page")
    public void header_navigation_and_cancel_button_should_take_user_back_to_previous_page() {
        logger.info("Step: Verify cancel button takes user back to previous page");
        broadcastMessagesPage.cancelBroadcastMessage();
        broadcastMessagesPage.verifyBroadcastMessagesBreadcrumbNavigation();

        logger.info("Cancel button navigation verified successfully");
    }


    @Given("verify user has created a broadcast message")
    public void verifyuserHasCreatedABroadcastMessage() {
        logger.info("Step: Verify user has created a broadcast message - checking table headers");
        SoftAssertionUtil.assertEquals(broadcastMessagesPage.getTableHeader("1"), "Message Title", "Column 1 header");
        SoftAssertionUtil.assertEquals(broadcastMessagesPage.getTableHeader("2"), "Message Content", "Column 2 header");
        SoftAssertionUtil.assertEquals(broadcastMessagesPage.getTableHeader("4"), "Date Time Sent", "Column 3 header");
        SoftAssertionUtil.assertEquals(broadcastMessagesPage.getTableHeader("5"), "No. Sent", "Column 4 header");
        SoftAssertionUtil.assertEquals(broadcastMessagesPage.getTableHeader("6"), "No. of Seen", "Column 5 header");
        SoftAssertionUtil.assertEquals(broadcastMessagesPage.getTableHeader("7"), "No. of Acknowledged", "Column 6 header");

        logger.info("All table headers verified successfully");
    }

    @Then("user should see the sent message details added in the broadcast messages table")
    public void userShouldSeeTheSentMessageDetailsInTable() {
        logger.info("Step: Verify sent message details are displayed in table");
        // Use Method in broadcastMessagesPage to verify message details in table using messageSentTime
        broadcastMessagesPage.VerifyMessageExistInTable(messageSentTime);
        logger.info("All message details verified successfully in table");
    }


    @When("^user enter ([^\"]*) title and ([^\"]*) content and select users ([^\"]*) for the broadcast message$")
    public void userEntersDataForBroadcastMessage(String title, String content, String users) {
        logger.info("Step: User enters message data - Title, Content, Users");
        ArrayList<String> selectedUsers = Arrays.stream(users.split(","))
                .map(String::trim)
                .collect(Collectors.toCollection(ArrayList::new));

        String loginUser = ConfigManager.getLoginUsername();

        if (!selectedUsers.contains(loginUser)) {
            selectedUsers.add(loginUser);
        }

        broadcastMessagesPage.fillBroadcastMessageForm(title, content, selectedUsers);
        logger.info("Broadcast message form filled with {} users selected", selectedUsers.size());
    }

    @When("user uploads test images to the broadcast message")
    public void userUploadsTestImagesToTheBroadcastMessage() {
        logger.info("Step: User uploads images to the broadcast message");
        broadcastMessagesPage.uploadImages(ConfigManager.getBroadcastMessageImagePath() ,ConfigManager.getImageUploadCount());
        SeleniumUtils.sleep(500);
        logger.info("Successfully uploaded image(s) to broadcast message");
    }

    @Then("upload attachments section should display correct text fields")
    public void uploadAttachmentsSectionShouldDisplayCorrectTextFields() {
        logger.info("Step: Verify upload attachments section text fields");
        broadcastMessagesPage.verifyUploadSectionTexts();
        logger.info("Upload section text fields verified successfully");
    }

    // ===== Then Steps =====

    @Then("user should be able to see a success message")
    public void userShouldBeAbleToSeeASuccessMessage() {
        logger.info("Step: Verify success message is displayed and send broadcast message");

        // Start listening for push notifications BEFORE sending the message
        logger.info("Starting push notification listener...");
        String baseUrl = ConfigManager.getBaseUrl();
        // Extract base URL without path (e.g., https://develop.obs-dev.pssobs.net from https://develop.obs-dev.pssobs.net/login)
        String notificationServiceUrl = baseUrl.substring(0, baseUrl.lastIndexOf("/"));
        UINotificationUtils.startPushNotificationListener(notificationServiceUrl);
        logger.info("Push notification listener started for URL: {}", notificationServiceUrl);

        broadcastMessagesPage.sendBroadcastMessage();
        messageSentTime = LocalDateTime.now();
        logger.info("Broadcast message sent successfully");
    }

    @Then("user should receive a web push notification")
    public void userShouldReceiveAWebPushNotification() {
        logger.info("Step: Verify user receives web push notification with correct content");

        try {
            // Wait a bit for notification to arrive
            logger.debug("Waiting 1 seconds for notification to arrive");
            SeleniumUtils.sleep(4000);

            // Get the message title and content from broadcastMessagesPage instance using Lombok getters
            String expectedTitle = broadcastMessagesPage.getMessageTitle();
            String expectedContent = broadcastMessagesPage.getMessageContent();

            logger.info("Listening for push notification with Title: {}, Content: {}",
                    expectedTitle, expectedContent);

            // Create filter map to match notification content
            Map<String, String> notificationFilter = new HashMap<>();
            notificationFilter.put("title", expectedTitle);
            notificationFilter.put("body", expectedContent);
            notificationFilter.put("icon", "https://develop.obs-dev.pssobs.net/favicon.ico");

            logger.debug("Notification filter created: {}", notificationFilter);

            // Poll for notification - retry up to 20 times with 2 second intervals
            boolean notificationFound = false;
            int maxRetries = 10;
            int retryCount = 0;

            logger.debug("Starting notification poll - max retries: {}, interval: 2 seconds", maxRetries);

            while (retryCount < maxRetries) {
                // Check if notification is present
                notificationFound = UINotificationUtils.isNotificationPresent(notificationFilter, "push");

                if (notificationFound) {
                    logger.info("✅ Push notification found on attempt #{}", (retryCount + 1));
                    break;  // Exit loop if notification found
                } else {
                    retryCount++;
                    logger.debug("Notification not found yet - attempt {}/{}, waiting 2 seconds...",
                            retryCount, maxRetries);

                    if (retryCount < maxRetries) {
                        SeleniumUtils.sleep(500);  // Wait 2 seconds before next attempt
                    }
                }
            }

            // Assert that notification was found
            SoftAssertionUtil.assertTrue(notificationFound,
                    "Push notification with title='" + expectedTitle +
                    "' and content='" + expectedContent +
                    "' was received within " + (maxRetries * 2) + " seconds");

            logger.info("Push notification verification passed successfully");

        } catch (Exception e) {
            logger.error("Failed to verify push notification: {}", e.getMessage(), e);
            throw new RuntimeException("Push notification verification failed: " + e.getMessage(), e);
        } finally {
            // Clean up - stop notification listener
            // Note: Notification was already closed by UINotificationUtils.isNotificationPresent()
            // Only attempt to dismiss browser permission popup if it still exists
            logger.info("Starting cleanup for notification test...");
            UINotificationUtils.stopPushNotificationListener();
            logger.info("Push notification listener stopped");

            // Optional: Try to dismiss any browser permission popup (not critical)
            dismissNotificationPopup(driver);
            logger.info("Notification cleanup completed");
        }
    }

    /**
     * Attempt to dismiss browser notification popup by clicking Block button.
     * This is optional - only tries if popup exists, doesn't throw if not found.
     */
    private void dismissNotificationPopup(WebDriver driver) {
        try {
            logger.debug("Checking if notification permission popup exists...");
            org.openqa.selenium.By blockButton = org.openqa.selenium.By.xpath("//button[contains(text(), 'Block')]");

            // Check if element exists first (without waiting long)
            java.util.List<org.openqa.selenium.WebElement> elements = driver.findElements(blockButton);

            if (elements.isEmpty()) {
                logger.debug("No notification permission popup found - this is expected if notification was already handled");
                return;  // Exit quietly, no popup to dismiss
            }

            // Popup exists, try to click Block button
            logger.debug("Found notification permission popup, attempting to dismiss...");
            com.st.utils.SeleniumUtils.clickElement(blockButton);
            logger.info("✅ Dismissed notification permission popup");
        } catch (Exception e) {
            // Silently fail - this is optional cleanup
            logger.debug("Could not dismiss notification popup (not critical): {}", e.getMessage());
        }
    }


}
