package com.st.steps.api;

import com.st.api.ApiAuthContext;
import com.st.core.DriverFactory;
import io.cucumber.java.en.When;
import org.openqa.selenium.WebDriver;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Explicit bridge steps for hybrid UI + API scenarios.
 * Keeps UI login and API cookie capture separate and readable.
 */
public class ApiSessionSteps {

    private static final Logger logger = LoggerFactory.getLogger(ApiSessionSteps.class);

    @When("I extract session cookies for API calls")
    public void iExtractSessionCookiesForApiCalls() {
        WebDriver driver = DriverFactory.getDriver();
        ApiAuthContext.extractAndStoreSessionCookies(driver);
        logger.info("Session cookies extracted and stored in ApiAuthContext for current thread");
    }
}



