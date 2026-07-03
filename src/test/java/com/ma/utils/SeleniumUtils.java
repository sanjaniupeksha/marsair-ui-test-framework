package com.ma.utils;

import com.ma.core.ConfigManager;
import com.ma.core.DriverFactory;
import org.openqa.selenium.*;
import org.openqa.selenium.interactions.Actions;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.Select;
import org.openqa.selenium.support.ui.UnexpectedTagNameException;
import org.openqa.selenium.support.ui.WebDriverWait;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Duration;
import java.util.List;
import java.util.stream.Collectors;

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
    public static void waitForPageLoad() {
        WebDriverWait wait = new WebDriverWait(DriverFactory.getDriver(), Duration.ofMillis(500));

        wait.until(webDriver ->
                ((JavascriptExecutor) webDriver)
                        .executeScript("return document.readyState")
                        .equals("complete")
        );
    }

    public static List<WebElement> getElements(By element)
    {
        return getDriver().findElements(element);
    }

    public static WebElement getElement(By element)
    {
        return getDriver().findElement(element);
    }


    private static WebDriver getDriver() {
        return DriverFactory.getDriver();
    }

    private static WebDriverWait getWait() {
        return new WebDriverWait(getDriver(), Duration.ofSeconds(ConfigManager.getWdWait()));
    }

    // Wait helpers
    public static WebElement waitForVisible(By by) {
        return getWait().until(ExpectedConditions.visibilityOfElementLocated(by));
    }

    public static void selectDropdownByVisibleText(String text , By element)
    {
        new Select(getDriver().findElement(element)).selectByVisibleText(text);
    }

    public static List<String> getDropdownOptions(By element) {
        if (element == null) {
            throw new IllegalArgumentException("Dropdown locator must not be null");
        }

        try {
            WebElement dropdown = waitForVisible(element);
            return new Select(dropdown)
                    .getOptions()
                    .stream()
                    .map(WebElement::getText)
                    .collect(Collectors.toList());
        } catch (NoSuchElementException | TimeoutException e) {
            throw new NoSuchElementException("Dropdown not found for locator: " + element, e);
        } catch (UnexpectedTagNameException e) {
            throw new IllegalArgumentException("Element located by " + element + " is not a <select> element", e);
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
        clickElement(el);
    }

    public static void clickElement(WebElement element) {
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
        } catch (TimeoutException | NoSuchElementException | StaleElementReferenceException e) {
            return false;
        }
    }

    public static boolean iselementExist(By by) {
        return getDriver().findElements( by).size() >=1 ? true  : false;
    }


    public static By getElementResolvedByVisibleText(String text) {
        return By.xpath("//*[normalize-space()='" + text + "']");
    }



}
