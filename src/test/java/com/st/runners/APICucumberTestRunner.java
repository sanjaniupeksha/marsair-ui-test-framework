package com.st.runners;

import io.cucumber.testng.AbstractTestNGCucumberTests;
import io.cucumber.testng.CucumberOptions;
import org.testng.ITestContext;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.DataProvider;

/**
 * Runs all scenarios stored under the API features folder.
 *
 * <p>Use tags to decide what to run:</p>
 * <ul>
 *   <li>{@code @API}    → pure API scenarios (browser hooks skipped by {@code not @API})</li>
 *   <li>{@code @Hybrid} → UI + API bridge scenarios stored in the API folder</li>
 * </ul>
 */
@CucumberOptions(
        features = "src/test/resources/features/api",
        glue     = "com.st",
        plugin   = {
            "pretty",
            "html:target/cucumber-html-api",
            "json:target/cucumber-reports/API-Cucumber.json"
        },
        monochrome = true
)
public class APICucumberTestRunner extends AbstractTestNGCucumberTests {

    @Override
    @BeforeClass(alwaysRun = true)
    public void setUpClass(ITestContext context) {
        if (System.getProperty("cucumber.filter.tags") == null) {
            String xmlTag = context.getCurrentXmlTest() != null
                    ? context.getCurrentXmlTest().getParameter("tags") : null;
            if (xmlTag != null && !xmlTag.isBlank()) {
                System.setProperty("cucumber.filter.tags", xmlTag.trim());
            }
        }
        super.setUpClass(context);
    }

    @Override
    @DataProvider(parallel = true)
    public Object[][] scenarios() {
        return super.scenarios();
    }
}
