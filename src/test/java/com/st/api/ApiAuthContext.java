package com.st.api;

import io.restassured.http.Cookies;
import io.restassured.http.Cookie;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.JavascriptExecutor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.List;

//
public class ApiAuthContext {

    private static final Logger logger = LoggerFactory.getLogger(ApiAuthContext.class);


    private static final ThreadLocal<Cookies> authCookies = new ThreadLocal<>();
    private static final ThreadLocal<String> sessionCookie0 = new ThreadLocal<>();
    private static final ThreadLocal<String> sessionCookie1 = new ThreadLocal<>();


    // --- UI auth cookies bridged into API layer ---

    public static void setAuthCookies(Cookies cookies) {
        authCookies.set(cookies);
    }

    public static Cookies getAuthCookies() {
        return authCookies.get();
    }

    public static void setSessionCookie0(String value) {
        sessionCookie0.set(value);
    }


    public static void setSessionCookie1(String value) {
        sessionCookie1.set(value);
    }

    /**
     * Extracts required session cookies from current browser and stores everything per thread.
     */
    public static void extractAndStoreSessionCookies(WebDriver driver) {
        String session0 = extractCookieValue(driver, "session.0");
        String session1 = extractCookieValue(driver, "session.1");

        if (session0 == null || session0.isBlank() || session1 == null || session1.isBlank()) {
            throw new IllegalStateException("Required application cookies 'session.0' and 'session.1' were not found after login.");
        }

        setSessionCookie0(session0);
        setSessionCookie1(session1);
        setAuthCookies(new Cookies(List.of(
                new Cookie.Builder("session.0", session0).build(),
                new Cookie.Builder("session.1", session1).build()
        )));
    }

    private static String extractCookieValue(WebDriver driver, String cookieName) {
        if (driver == null || cookieName == null || cookieName.isBlank()) {
            return null;
        }

        // Try Selenium API first
        // Some cookies that are HttpOnly or have certain flags may not be accessible via Selenium's getCookieNamed
        // but can still be read via document.cookie in JS if not HttpOnly.
        // This dual approach maximizes our chances of successfully retrieving the required session cookies.
        org.openqa.selenium.Cookie seleniumCookie = driver.manage().getCookieNamed(cookieName);
            if (seleniumCookie != null && seleniumCookie.getValue() != null && !seleniumCookie.getValue().isBlank()) {
                return seleniumCookie.getValue();
            }

             String script = String.format(
                    "var cookies = document.cookie.split(';'); " +
                            "for(var i = 0; i < cookies.length; i++) { " +
                            "  var cookie = cookies[i].trim(); " +
                            "  if(cookie.startsWith('%s=')) { return cookie.substring(%d); } " +
                            "} " +
                            "return null;",
                    cookieName,
                    cookieName.length() + 1
            );

            Object result = ((JavascriptExecutor) driver).executeScript(script);
            return result != null ? result.toString() : null;

    }


    /**
     * Clears ALL state for this thread. Called from Hooks @After every scenario.
     */
    public static void clear() {
        authCookies.remove();
        sessionCookie0.remove();
        sessionCookie1.remove();
    }
}

