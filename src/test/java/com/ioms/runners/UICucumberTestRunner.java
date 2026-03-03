package com.ioms.runners;

import com.ioms.core.DriverFactory;
import io.cucumber.testng.AbstractTestNGCucumberTests;
import io.cucumber.testng.CucumberOptions;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.testng.annotations.AfterClass;
import org.testng.annotations.DataProvider;

@CucumberOptions(
        features = "src/test/resources/features/ui",
        glue = "com.ioms",
        plugin = {"pretty", "json:target/cucumber.json"},
        tags = "@Sanity"
)
public class UICucumberTestRunner extends AbstractTestNGCucumberTests {
    private static final Logger logger = LoggerFactory.getLogger(UICucumberTestRunner.class);

    static {
        // Allow user to choose report type via -DreportType=extent or masterthought (default: masterthought)
        String reportType = System.getProperty("reportType", "masterthought").toLowerCase();
        String plugins;
        if ("extent".equals(reportType)) {
            // ExtentReports Cucumber adapter
            plugins = "pretty, tech.grasshopper.extent.cucumber.adapter.ExtentCucumberAdapter:";
        } else {
            // Masterthought: HTML + JSON for maven-cucumber-reporting
            plugins = "pretty, html:target/cucumber-html-ui, json:target/cucumber.json";
        }
        System.setProperty("cucumber.plugin", plugins);
    }

    @Override
    @DataProvider(parallel = false)
    public Object[][] scenarios() {
        return super.scenarios();
    }

    /**
     * Clean up WebDriver after all scenarios are completed.
     * This is called at the end of the test run to ensure proper resource cleanup.
     */
    @AfterClass
    public void afterClass() {
        logger.info("=== All scenarios completed, cleaning up WebDriver ===");
        try {
            DriverFactory.quitDriver();
            logger.info("WebDriver closed successfully");
        } catch (Exception e) {
            logger.warn("Error while closing WebDriver in @AfterClass: {}", e.getMessage());
        }
    }
}
