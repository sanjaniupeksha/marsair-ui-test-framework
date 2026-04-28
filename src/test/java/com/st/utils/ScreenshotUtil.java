package com.st.utils;

import com.st.core.ConfigManager;
import com.st.core.DriverFactory;
import org.openqa.selenium.OutputType;
import org.openqa.selenium.TakesScreenshot;
import org.openqa.selenium.WebDriver;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * ScreenshotUtil provides screenshot capture and storage functionality.
 * <p>
 * <b>What it does:</b>
 * <ul>
 *   <li>Captures screenshots as PNG files using TakesScreenshot.</li>
 *   <li>Stores screenshots in target/screenshots directory with timestamp.</li>
 *   <li>Handles file I/O and creates directories if needed.</li>
 *   <li>Logs screenshot operations via SLF4J.</li>
 * </ul>
 * <b>When to use:</b> Call captureScreenshot() in @After hooks or specific test steps.
 * <b>Example:</b>
 * <pre>
 *   String screenshotPath = ScreenshotUtil.captureScreenshot("scenario_name");
 *   // Returns: target/screenshots/scenario_name_20260303_090000.png
 * </pre>
 */
public class ScreenshotUtil {
    private static final Logger logger = LoggerFactory.getLogger(ScreenshotUtil.class);
    private static final String SCREENSHOT_DIR = "target/screenshots";
    private static final DateTimeFormatter TIMESTAMP_FORMAT =
            DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss");

    private ScreenshotUtil() {
        // Utility class
    }

    /**
     * Captures a screenshot with the given scenario name.
     * Screenshots are stored in target/screenshots directory with timestamp.
     *
     * @param scenarioName Name of the scenario for screenshot identification
     * @return Path to the saved screenshot file, or null if capture failed
     */
    public static String captureScreenshot(String scenarioName) {
        try {
            // Check if driver exists
            WebDriver driver = DriverFactory.getDriver();
            if (driver == null) {
                logger.warn("WebDriver is null, cannot capture screenshot");
                return null;
            }

            // Create screenshots directory if it doesn't exist
            File screenshotDir = new File(SCREENSHOT_DIR);
            if (!screenshotDir.exists()) {
                if (screenshotDir.mkdirs()) {
                    logger.debug("Created screenshots directory: {}", SCREENSHOT_DIR);
                } else {
                    logger.error("Failed to create screenshots directory: {}", SCREENSHOT_DIR);
                    return null;
                }
            }

            // Generate screenshot filename with timestamp
            String timestamp = LocalDateTime.now().format(TIMESTAMP_FORMAT);
            String filename = String.format("%s_%s.png", scenarioName, timestamp);
            String filepath = SCREENSHOT_DIR + File.separator + filename;

            // Capture screenshot
            TakesScreenshot screenshot = (TakesScreenshot) driver;
            byte[] screenshotData = screenshot.getScreenshotAs(OutputType.BYTES);

            // Write screenshot to file
            try (OutputStream fileOutput = new FileOutputStream(filepath)) {
                fileOutput.write(screenshotData);
                fileOutput.flush();
            }

            logger.info("✓ Screenshot captured: {}", filepath);
            return filepath;

        } catch (IOException e) {
            logger.error("Failed to write screenshot file: {}", e.getMessage(), e);
            return null;
        } catch (Exception e) {
            logger.error("Failed to capture screenshot: {}", e.getMessage(), e);
            return null;
        }
    }

    /**
     * Captures a screenshot after a failed scenario.
     * Filename includes "FAILED" prefix for easy identification.
     *
     * @param scenarioName Name of the failed scenario
     * @return Path to the saved screenshot file, or null if capture failed
     */
    public static String captureFailedScreenshot(String scenarioName) {
        String failedScenarioName = "FAILED_" + scenarioName;
        return captureScreenshot(failedScenarioName);
    }

    /**
     * Captures a screenshot after a passed scenario.
     * Filename includes "PASSED" prefix for easy identification.
     *
     * @param scenarioName Name of the passed scenario
     * @return Path to the saved screenshot file, or null if capture failed
     */
    public static String capturePassedScreenshot(String scenarioName) {
        String passedScenarioName = "PASSED_" + scenarioName;
        return captureScreenshot(passedScenarioName);
    }
}

