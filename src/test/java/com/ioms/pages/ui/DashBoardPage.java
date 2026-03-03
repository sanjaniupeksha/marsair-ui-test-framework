package com.ioms.pages.ui;

import com.ioms.core.ConfigManager;
import com.ioms.utils.SeleniumUtils;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class DashBoardPage {

    private static final Logger logger = LoggerFactory.getLogger(DashBoardPage.class);

    private final WebDriver driver;
    private final long explicitWaitSeconds = ConfigManager.WEB_DRIVER_WAIT;

    // Locators
    private final By hamburgerMenu = By.xpath("//button[@class='btn btn-ghost']/*[@aria-hidden='true']");
    private final By sidebarTitle = By.xpath("//aside//div[contains(@class,'font-title') and normalize-space()='IOMS']");
    private final By sidebarLogo = By.xpath("//aside//img[@alt='logo']");

    public DashBoardPage(WebDriver driver) {
        this.driver = driver;
        logger.debug("DashBoardPage initialized with explicit wait: {} seconds", explicitWaitSeconds);
    }

    /**
     * Click the hamburger menu button to expand/collapse sidebar
     */
    public void clickHamburgerMenu() {
        logger.info("Clicking hamburger menu button");
        SeleniumUtils.sleep(2);
        SeleniumUtils.clickElement(hamburgerMenu);
        logger.debug("Hamburger menu clicked successfully");
        SeleniumUtils.sleep(1);
    }

    /**
     * Check if sidebar is expanded by checking dashboard link visibility
     */
    public boolean isSidebarExpanded() {
        logger.debug("Checking if sidebar is expanded");
        try {
            long startTime = System.currentTimeMillis();
            long timeoutMs = explicitWaitSeconds * 2000;
            long sleepIntervalMs = 1000;

            // Poll until sidebar is visible or timeout
            while ((System.currentTimeMillis() - startTime) < timeoutMs) {
                if (SeleniumUtils.isDisplayed(sidebarLogo)) {
                    logger.debug("Sidebar is now expanded");
                    return true;
                }
                try {
                    Thread.sleep(sleepIntervalMs);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    logger.warn("Wait interrupted: {}", e.getMessage());
                    break;
                }
            }

            logger.warn("Sidebar did not expand within {} seconds", explicitWaitSeconds);
            return false;
        } catch (Exception e) {
            logger.warn("Could not determine sidebar state: {}", e.getMessage());
            return false;
        }
    }




    /**
     * Verify sidebar is expanded with correct logo and title displayed
     */
    public boolean isSidebarExpandedWithLogoAndTitle() {
        logger.info("Verifying sidebar is expanded with logo and title");
        try {
            // Wait for sidebar title to be visible
            SeleniumUtils.waitForVisible(sidebarTitle);
            String titleText = SeleniumUtils.getText(sidebarTitle);
            System.out.println("Sidebar title text: '" + titleText + "'");
            boolean isTitleCorrect = titleText.trim().equals("IOMS");
            logger.debug("Sidebar title: {} - Correct: {}", titleText, isTitleCorrect);

            // Wait for sidebar logo to be visible
            SeleniumUtils.waitForVisible(sidebarLogo);
            boolean isLogoDisplayed = SeleniumUtils.isDisplayed(sidebarLogo);
            System.out.println("Sidebar logo displayed: '" + isLogoDisplayed + "'");
            logger.debug("Logo displayed: {}", isLogoDisplayed);


            boolean result = isTitleCorrect && isLogoDisplayed;
            logger.info("Sidebar verification result: {}", result);
            return result;
        } catch (Exception e) {
            logger.error("Error verifying sidebar: {}", e.getMessage(), e);
            return false;
        }
    }

}



