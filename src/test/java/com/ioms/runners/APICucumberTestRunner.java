package com.ioms.runners;

import io.cucumber.testng.AbstractTestNGCucumberTests;
import io.cucumber.testng.CucumberOptions;
import org.testng.annotations.DataProvider;

@CucumberOptions(
        features = "src/test/resources/features/api",
        glue = {"com.ioms.steps.api", "com.ioms.hooks"},
        tags = "@test"
)
public class APICucumberTestRunner extends AbstractTestNGCucumberTests {
    static {
        // Allow user to choose report type via -DreportType=extent or masterthought (default: masterthought)
        String reportType = System.getProperty("reportType", "masterthought").toLowerCase();
        String plugins;
        if ("extent".equals(reportType)) {
            // ExtentReports Cucumber adapter
            plugins = "pretty, tech.grasshopper.extent.cucumber.adapter.ExtentCucumberAdapter:";
        } else {
            // Masterthought: HTML + JSON for maven-cucumber-reporting
            plugins = "pretty, html:target/cucumber-html-api, json:target/cucumber.json";
        }
        System.setProperty("cucumber.plugin", plugins);
    }
    @Override
    @DataProvider(parallel = false)
    public Object[][] scenarios() {
        return super.scenarios();
    }
}
