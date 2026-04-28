package com.st.pages.ui;

import com.st.utils.SeleniumUtils;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;

public class DashBoardPage {

    private static final Logger logger = LoggerFactory.getLogger(DashBoardPage.class);

    private final WebDriver driver;

    // Locators
    private final By hamburgerMenu = By.xpath("//*[@class='flex-0 btn btn-ghost px-2 hidden' and @aria-label='Dashboard']/..//button");
    private final By hamburgerMenuClicked = By.xpath("//a[@class='flex-0 btn btn-ghost px-2 flex' and @aria-label='Dashboard']");
    private final By sidebarTitle = By.xpath("//aside//div[contains(@class,'font-title') and normalize-space()='IOMS']");
    private final By sidebarLogo = By.xpath("//aside//img[@alt='logo']");
    private final By sidebarContainer = By.xpath("//aside");
    private final By sidebarBroadcastMenu = By.xpath("//aside//*[normalize-space()='Broadcast Messages']");
    public DashBoardPage(WebDriver driver) {
        this.driver = driver;
        logger.debug("DashBoardPage initialized");
    }

    /**
     * Click the hamburger menu button to expand/collapse sidebar
     */
    public void clickHamburgerMenu() {
        SeleniumUtils.waitForPageLoad();
        // click hamburger menu only when it's not already expanded, to avoid unnecessary clicks and potential flakiness.
        if(!SeleniumUtils.iselementavailable(hamburgerMenuClicked)) {
            SeleniumUtils.clickElement(hamburgerMenu);
        }
        logger.debug("Hamburger menu clicked successfully");
    }

    private boolean clickFirstVisibleLocator(By locator) {
        try {
            List<WebElement> elements = driver.findElements(locator);
            for (WebElement element : elements) {
                if (element.isDisplayed()) {
                    SeleniumUtils.click(element);
                    return true;
                }
            }
            return false;
        } catch (Exception e) {
            logger.debug("Unable to click locator {}: {}", locator, e.getMessage());
            return false;
        }
    }

    /**
     * Check if sidebar is expanded by checking sidebar UI elements.
     */
    public boolean isSidebarExpanded() {
        logger.debug("Checking if sidebar is expanded");
        return SeleniumUtils.iselementavailable(hamburgerMenuClicked);
    }

    /**
     * Verify sidebar is expanded with currently visible sidebar elements.
     */
    public boolean isSidebarExpandedWithTitle() {
        String titleText = SeleniumUtils.getText(sidebarTitle);
         return "IOMS".equalsIgnoreCase(titleText.trim()) ? true : false;
    }

}
