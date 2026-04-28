package com.st.runners;

import io.cucumber.testng.AbstractTestNGCucumberTests;
import io.cucumber.testng.CucumberOptions;
import org.testng.annotations.DataProvider;

@CucumberOptions(
        features = "src/test/resources/features/api",
        glue = {"com.ioms.steps.api"},
        plugin = {"pretty", "html:target/cucumber-html-api", "json:target/cucumber-reports/API-Cucumber.json"},
        tags = "@test"
)
public class APICucumberTestRunner extends AbstractTestNGCucumberTests {
    @Override
    @DataProvider
    public Object[][] scenarios() {
        return super.scenarios();
    }
}
