package com.ioms.utils;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.List;

/**
 * SoftAssertionUtil provides soft assertion functionality.
 * Assertions do NOT stop execution immediately - they collect all failures.
 * At the end of the test, a single assertion error is thrown with all collected failures.
 *
 * This allows all steps to execute even if some assertions fail,
 * and provides a complete picture of all failures at once.
 */
public class SoftAssertionUtil {
    private static final Logger logger = LoggerFactory.getLogger(SoftAssertionUtil.class);

    // ThreadLocal to store errors per thread (thread-safe)
    private static final ThreadLocal<List<String>> errors = ThreadLocal.withInitial(ArrayList::new);

    /**
     * Assert that two objects are equal.
     * If they're not equal, logs the failure but continues execution.
     *
     * @param actual The actual value
     * @param expected The expected value
     * @param message Message to display on failure
     */
    public static void assertEquals(Object actual, Object expected, String message) {
        if ((actual == null && expected != null) || (actual != null && !actual.equals(expected))) {
            String errorMsg = String.format("FAILED - %s. Expected: [%s] but got: [%s]",
                message, expected, actual);
            logger.error("❌ {}", errorMsg);
            errors.get().add(errorMsg);
        } else {
            logger.info("✅ PASSED - {}", message);
        }
    }

    /**
     * Assert that condition is true.
     * If condition is false, logs the failure but continues execution.
     *
     * @param condition The condition to check
     * @param message Message to display on failure
     */
    public static void assertTrue(boolean condition, String message) {
        if (!condition) {
            String errorMsg = String.format("FAILED - %s. Expected true but got false", message);
            logger.error("❌ {}", errorMsg);
            errors.get().add(errorMsg);
        } else {
            logger.info("✅ PASSED - {}", message);
        }
    }

    /**
     * Assert that condition is false.
     * If condition is true, logs the failure but continues execution.
     *
     * @param condition The condition to check
     * @param message Message to display on failure
     */
    public static void assertFalse(boolean condition, String message) {
        if (condition) {
            String errorMsg = String.format("FAILED - %s. Expected false but got true", message);
            logger.error("❌ {}", errorMsg);
            errors.get().add(errorMsg);
        } else {
            logger.info("✅ PASSED - {}", message);
        }
    }

    /**
     * Assert that object is not null.
     * If object is null, logs the failure but continues execution.
     *
     * @param object The object to check
     * @param message Message to display on failure
     */
    public static void assertNotNull(Object object, String message) {
        if (object == null) {
            String errorMsg = String.format("FAILED - %s. Expected not null but got null", message);
            logger.error("❌ {}", errorMsg);
            errors.get().add(errorMsg);
        } else {
            logger.info("✅ PASSED - {}", message);
        }
    }

    /**
     * Assert that object is null.
     * If object is not null, logs the failure but continues execution.
     *
     * @param object The object to check
     * @param message Message to display on failure
     */
    public static void assertNull(Object object, String message) {
        if (object != null) {
            String errorMsg = String.format("FAILED - %s. Expected null but got: [%s]", message, object);
            logger.error("❌ {}", errorMsg);
            errors.get().add(errorMsg);
        } else {
            logger.info("✅ PASSED - {}", message);
        }
    }

    /**
     * Assert that string contains substring.
     * If string doesn't contain substring, logs the failure but continues execution.
     *
     * @param text The string to check
     * @param substring The substring to find
     * @param message Message to display on failure
     */
    public static void assertContains(String text, String substring, String message) {
        if (text == null || !text.contains(substring)) {
            String errorMsg = String.format("FAILED - %s. Expected [%s] to contain [%s]",
                message, text, substring);
            logger.error("❌ {}", errorMsg);
            errors.get().add(errorMsg);
        } else {
            logger.info("✅ PASSED - {}", message);
        }
    }

    /**
     * Check if any assertions have failed so far.
     *
     * @return true if there are failed assertions, false otherwise
     */
    public static boolean hasFailures() {
        return !errors.get().isEmpty();
    }

    /**
     * Get count of failed assertions so far.
     *
     * @return number of failed assertions
     */
    public static int getFailureCount() {
        return errors.get().size();
    }

    /**
     * Get all collected error messages.
     *
     * @return List of error messages
     */
    public static List<String> getErrors() {
        return new ArrayList<>(errors.get());
    }

    /**
     * Get concatenated error message with all failures.
     *
     * @return String with all error messages separated by newlines
     */
    public static String getErrorMessage() {
        List<String> errorList = errors.get();
        if (errorList.isEmpty()) {
            return "";
        }

        StringBuilder sb = new StringBuilder();
        sb.append("\n=== SOFT ASSERTION FAILURES ===\n");
        sb.append("Total Failures: ").append(errorList.size()).append("\n\n");

        for (int i = 0; i < errorList.size(); i++) {
            sb.append(i + 1).append(". ").append(errorList.get(i)).append("\n");
        }

        sb.append("================================\n");
        return sb.toString();
    }

    /**
     * Assert all collected failures at once.
     * Throws AssertionError if any assertion failed.
     * Must be called at the end of the test/scenario.
     *
     * @throws AssertionError if there are any collected failures
     */
    public static void assertAll() {
        if (hasFailures()) {
            String errorMessage = getErrorMessage();
            logger.error(errorMessage);

            // Clear errors for next test
            errors.get().clear();

            throw new AssertionError(errorMessage);
        } else {
            logger.info("\n=== ALL SOFT ASSERTIONS PASSED ===\n");
            errors.get().clear();
        }
    }

    /**
     * Clear all collected errors.
     * Useful when starting a new test scenario.
     */
    public static void clearErrors() {
        errors.get().clear();
        logger.debug("Soft assertion errors cleared");
    }
}

