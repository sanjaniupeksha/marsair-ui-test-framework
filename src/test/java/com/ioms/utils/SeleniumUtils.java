package com.ioms.utils;

import com.ioms.core.ConfigManager;
import com.ioms.core.DriverFactory;
import org.openqa.selenium.*;
import org.openqa.selenium.interactions.Actions;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Duration;

/**
 * Utility helper with common Selenium actions to simplify Page Objects and PageFactory usage.
 * Methods accept both WebElement and By overloads.
 */
/**
 * SeleniumUtils provides static helper methods for common Selenium actions.
 * <p>
 * <b>What it does:</b>
 * <ul>
 *   <li>Supports both By and WebElement for Page Object and PageFactory usage.</li>
 *   <li>Centralizes waits, clicks, JS actions, typing, hover, frame switching, etc.</li>
 *   <li>Uses DriverFactory and ConfigManager for driver and wait configuration.</li>
 *   <li>Uses SLF4J for logging.</li>
 * </ul>
 * <b>When to use:</b> Use these helpers in your page objects or step definitions to simplify Selenium code.
 * <b>Example:</b>
 * <pre>
 *   SeleniumUtils.click(By.id("submitBtn"));
 *   SeleniumUtils.type(myInputElement, "hello");
 *   SeleniumUtils.jsClick(By.cssSelector(".special"));
 * </pre>
 */
public final class SeleniumUtils {
    private static final Logger logger = LoggerFactory.getLogger(SeleniumUtils.class);

    private SeleniumUtils() {
        // utility
    }

    private static WebDriver getDriver() {
        return DriverFactory.getDriver();
    }

    private static WebDriverWait getWait() {
        int seconds = ConfigManager.WEB_DRIVER_WAIT > 0 ? ConfigManager.WEB_DRIVER_WAIT : 30;
        return new WebDriverWait(getDriver(), Duration.ofSeconds(seconds));
    }

    private static WebDriverWait getGlobalWait() {
        int seconds = ConfigManager.WEB_DRIVER_GLOBAL_WAIT > 0 ? ConfigManager.WEB_DRIVER_GLOBAL_WAIT : 30;
        return new WebDriverWait(getDriver(), Duration.ofSeconds(seconds));
    }

    // Wait helpers
    public static WebElement waitForVisible(By by) {
        return getWait().until(ExpectedConditions.visibilityOfElementLocated(by));
    }

    public static void sleep(int seconds) {
        try {
            Thread.sleep(seconds * 1000L);
        } catch (Exception e) {
            logger.warn("Sleep failed : {}", e.getMessage());
        }
    }

    public static WebElement waitForVisible(WebElement element) {
        return getWait().until(ExpectedConditions.visibilityOf(element));
    }

    public static WebElement waitForClickable(By by) {
        return getWait().until(ExpectedConditions.elementToBeClickable(by));
    }

    public static WebElement waitForClickable(WebElement element) {
        return getWait().until(ExpectedConditions.elementToBeClickable(element));
    }

    public static boolean waitForInvisibility(By by) {
        return getWait().until(ExpectedConditions.invisibilityOfElementLocated(by));
    }

    // Clicks
    public static void clickElement(By by) {
        WebElement el = waitForClickable(by);
        click(el);
    }

    public static void click(WebElement element) {
        try {
            waitForClickable(element).click();
        } catch (Exception e) {
            logger.debug("Regular click failed, trying JS click", e);
            jsClick(element);
        }
    }

    public static void jsClick(By by) {
        jsClick(waitForVisible(by));
    }

    public static void jsClick(WebElement element) {
        JavascriptExecutor js = (JavascriptExecutor) getDriver();
        js.executeScript("arguments[0].click();", element);
    }

    // Double click
    public static void doubleClick(By by) {
        doubleClick(waitForVisible(by));
    }

    public static void doubleClick(WebElement element) {
        Actions actions = new Actions(getDriver());
        actions.doubleClick(element).perform();
    }

    // Type into field
    public static void typeText(By by, String text) {
        typeText(waitForVisible(by), text);
    }

    public static void typeText(WebElement element, String text) {
        waitForVisible(element);
        element.clear();
        element.sendKeys(text);
    }

    // JS executor helpers
    public static Object executeJS(String script, Object... args) {
        JavascriptExecutor js = (JavascriptExecutor) getDriver();
        return js.executeScript(script, args);
    }

    public static void scrollIntoView(WebElement element) {
        executeJS("arguments[0].scrollIntoView(true);", element);
    }

    public static void scrollIntoView(By by) {
        scrollIntoView(waitForVisible(by));
    }

    // Hover
    public static void hover(By by) {
        hover(waitForVisible(by));
    }

    public static void hover(WebElement element) {
        Actions actions = new Actions(getDriver());
        actions.moveToElement(element).perform();
    }

    public static String getText(By by) {
        return waitForVisible(by).getText();
    }

    public static String getText(WebElement el) {
        waitForVisible(el);
        return el.getText();
    }

    public static boolean isDisplayed(By by) {
        try {
            return waitForVisible(by).isDisplayed();
        } catch (TimeoutException e) {
            return false;
        }
    }

    public static boolean isDisplayed(WebElement el) {
        try {
            return waitForVisible(el).isDisplayed();
        } catch (TimeoutException e) {
            return false;
        }
    }

    // Frame switching
    public static void switchToFrame(By by) {
        WebElement frame = waitForVisible(by);
        getDriver().switchTo().frame(frame);
    }

    public static void switchToDefault() {
        getDriver().switchTo().defaultContent();
    }

    // Utility for page objects: waits using global wait
    public static WebElement waitGlobal(By by) {
        return getGlobalWait().until(ExpectedConditions.presenceOfElementLocated(by));
    }
}
