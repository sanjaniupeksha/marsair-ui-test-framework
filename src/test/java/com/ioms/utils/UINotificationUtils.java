package com.ioms.utils;

import com.ioms.core.DriverFactory;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.WebDriver;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Utility for handling browser notifications (web and push) in Selenium tests.
 * Usage: static methods, no instance needed. Uses DriverFactory.getDriver().
/**
 * UINotificationUtils provides static methods for handling browser notifications in Selenium tests.
 * <p>
 * <b>What it does:</b>
 * <ul>
 *   <li>Supports both web and push notifications via injected JavaScript listeners.</li>
 *   <li>Allows starting/stopping listeners and checking/closing notifications by filter.</li>
 *   <li>Uses DriverFactory for driver access and SLF4J for logging.</li>
 * </ul>
 * <b>When to use:</b> Use these helpers to test browser notifications sent by your web app.
 * <b>Example:</b>
 * <pre>
 *   UINotificationUtils.startWebNotificationListener();
 *   // ... trigger notification in your app ...
 *   boolean found = UINotificationUtils.isNotificationPresent(filterMap, "web");
 *   UINotificationUtils.stopWebNotificationListener();
 * </pre>
 */

public final class UINotificationUtils {
    private static final Logger logger = LoggerFactory.getLogger(UINotificationUtils.class);

    // JavaScript to start listening for web notifications (overrides Notification API)
    private static final String startWebNotificationJsScript =
        "window.notifications = []; window.DefaultNotification = window.Notification; (function () { function notificationCallback(title, opt) { console.log(\"notification title: \", title); console.log(\"notification body: \", opt.body); console.log(\"notification tag: \", opt.tag); console.log(\"notification icon: \", opt.icon); } const handler = { construct(target, args) { notificationCallback(...args); var notification = new target(...args); window.notifications.push(notification); return notification; } }; const ProxifiedNotification = new Proxy(Notification, handler); window.Notification = ProxifiedNotification; })();";
    // JavaScript to stop listening for web notifications (restores Notification API)
    private static final String stopWebNotificationJsScript =
        "window.notifications = []; window.Notification = window.DefaultNotification;";

    // JavaScript to start listening for push notifications via Service Worker
    private static final String startPushNotificationJsScript =
        "window.notificationsMap = Object.create(null); async function getServiceWorkerRegistration(){ window.myServiceWorkerRegistration = await navigator.serviceWorker.getRegistration(\"%s\"); return window.myServiceWorkerRegistration;}; async function getNotifications() { window.myNotifications = await window.myServiceWorkerRegistration.getNotifications();}; window.notificationListener = setInterval(async function() { console.log(\"checking for notifications...\"); await getServiceWorkerRegistration(); await getNotifications(); for(var key in window.myNotifications){ window.notificationsMap[window.myNotifications[key].tag] = window.myNotifications[key]; }; }, 2000);";
    // JavaScript to stop push notification listener
    private static final String stopPushNotificationJsScript =
        "clearInterval(window.notificationListener); window.notificationsMap = Object.create(null); window.notifications = [] ;";
    // JavaScript to collect all push notifications into an array
    private static final String getPushNotificationsJsScript =
        "function getCollectedNotifications(){ window.notifications = [] ; var count = 0; for (var prop in window.notificationsMap) { count++; window.notifications.push(window.notificationsMap[prop]); } console.log(\"Total notifications count is: \" + count); return window.notifications;}; return getCollectedNotifications();";

    private UINotificationUtils() {}


    // Get the current WebDriver from the framework
    private static WebDriver getDriver() {
        return DriverFactory.getDriver();
    }

    // Helper to execute JavaScript in the browser context
    private static Object executeJavaScript(String script) {
        return ((JavascriptExecutor) getDriver()).executeScript(script);
    }


    /**
     * Start listening for web notifications (overrides Notification API in the browser).
     * Call this before triggering notifications in your app.
     */
    public static void startWebNotificationListener() {
        logger.info("Starting web notification listener");
        executeJavaScript(startWebNotificationJsScript);
    }


    /**
     * Stop listening for web notifications (restores Notification API).
     * Call this after your test is done with notifications.
     */
    public static void stopWebNotificationListener() {
        logger.info("Stopping web notification listener");
        executeJavaScript(stopWebNotificationJsScript);
    }


    /**
     * Start listening for push notifications via Service Worker.
     * @param notificationServiceURL The URL scope of the service worker (usually your app's base URL)
     */
    public static void startPushNotificationListener(String notificationServiceURL) {
        logger.info("Starting push notification listener for service URL: {}", notificationServiceURL);
        executeJavaScript(String.format(startPushNotificationJsScript, notificationServiceURL));
    }


    /**
     * Stop listening for push notifications.
     */
    public static void stopPushNotificationListener() {
        logger.info("Stopping push notification listener");
        executeJavaScript(stopPushNotificationJsScript);
    }


    /**
     * Checks if a notification matching the filter is present and closes it if found.
     * <p>
     * Example usage:
     * <pre>
     *   Map<String, String> filter = Map.of("title", "My Notification", "body", "Hello!", "icon", "icon.png");
     *   boolean found = UINotificationUtils.isNotificationPresent(filter, "web");
     * </pre>
     * @param filter Map with keys: title, body, icon (expected values to match)
     * @param notificationType "web" or "push"
     * @return true if found and closed, false otherwise
     */
    public static boolean isNotificationPresent(Map<String, String> filter, String notificationType) {
        try {
            // Get notifications from browser (web or push)
            ArrayList<Map> notifications;
            if (notificationType.equalsIgnoreCase("web")) {
                notifications = (ArrayList<Map>) executeJavaScript("return window.notifications;");
            } else {
                notifications = (ArrayList<Map>) executeJavaScript(getPushNotificationsJsScript);
            }

            if (notifications == null || notifications.isEmpty()) {
                logger.warn("No notifications found in browser");
                return false;
            }

            AtomicInteger ai = new AtomicInteger(0); // index for closing
            AtomicBoolean ab = new AtomicBoolean(false); // found flag
            logger.debug("Total notifications: {}", notifications.size());

            // Loop through notifications and check for a match
            notifications.forEach(n -> {
                String notificationTitle = (n.get("title") != null) ? n.get("title").toString().trim() : "";
                String expectedTitle = (filter.get("title") != null) ? filter.get("title").toString().trim() : "";
                String notificationBody = (n.get("body") != null) ? n.get("body").toString() : "";
                String expectedBody = (filter.get("body") != null) ? filter.get("body").toString() : "";
                String notificationIcon = (n.get("icon") != null) ? n.get("icon").toString() : "";
                String expectedIcon = (filter.get("icon") != null) ? filter.get("icon").toString() : "";

                logger.debug("Checking notification - Title: '{}', Body: '{}', Icon: '{}'",
                        notificationTitle, notificationBody, notificationIcon);

                // Check title match
                if (notificationTitle.equalsIgnoreCase(expectedTitle)) {
                    logger.info("✅ Notification title matched: {}", notificationTitle);

                    // Check body match
                    if (notificationBody.equalsIgnoreCase(expectedBody)) {
                        logger.info("✅ Notification body matched: {}", notificationBody);

                        // Check icon match (if provided in filter)
                        if (!expectedIcon.isEmpty()) {
                            if (notificationIcon.equalsIgnoreCase(expectedIcon)) {
                                logger.info("✅ Notification icon matched: {}", notificationIcon);
                                logger.info("✅ All notification fields matched! Closing notification...");
                                // Close the notification in the browser
                                try {
                                    String closeScript = String.format("if(window.notifications && window.notifications[%d]) { window.notifications[%d].close(); }", ai.get(), ai.get());
                                    executeJavaScript(closeScript);
                                    logger.info("✅ Notification closed successfully");
                                } catch (Exception e) {
                                    logger.warn("Could not close notification: {}", e.getMessage());
                                }
                                ab.set(true);
                            } else {
                                logger.debug("❌ Notification icon NOT matched. Expected: '{}' but got: '{}'",
                                        expectedIcon, notificationIcon);
                            }
                        } else {
                            // Icon not required in filter, consider it matched
                            logger.info("✅ Notification body and title matched (icon not in filter)");
                            logger.info("✅ Closing notification...");
                            try {
                                String closeScript = String.format("if(window.notifications && window.notifications[%d]) { window.notifications[%d].close(); }", ai.get(), ai.get());
                                executeJavaScript(closeScript);
                                logger.info("✅ Notification closed successfully");
                            } catch (Exception e) {
                                logger.warn("Could not close notification: {}", e.getMessage());
                            }
                            ab.set(true);
                        }
                    } else {
                        logger.debug("❌ Notification body NOT matched. Expected: '{}' but got: '{}'",
                                expectedBody, notificationBody);
                    }
                } else {
                    logger.debug("❌ Notification title NOT matched. Expected: '{}' but got: '{}'",
                            expectedTitle, notificationTitle);
                }
                ai.incrementAndGet();
            });

            return ab.get();
        } catch (Exception e) {
            logger.error("Error checking for notifications: {}", e.getMessage(), e);
            return false;
        }
    }
}
