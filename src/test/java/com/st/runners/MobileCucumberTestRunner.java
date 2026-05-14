package com.st.runners;

import com.st.core.DriverFactory;
import io.cucumber.testng.AbstractTestNGCucumberTests;
import io.cucumber.testng.CucumberOptions;
import org.testng.ITestContext;
import org.testng.annotations.AfterClass;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.DataProvider;

/**
 * This class is your Cucumber + TestNG runner. It is the entry point that tells Maven/TestNG
 * what tests to run, where features are, how to run them, and whether to run scenarios in parallel.
 */
@CucumberOptions(
        features = "src/test/resources/features/ui",
        glue = "com.st",
        plugin = {"pretty", "json:target/cucumber-reports/UI-Cucumber.json",
                "html:target/cucumber-reports/html-report", "timeline:target/timeline"},
        monochrome = true
)
public class MobileCucumberTestRunner extends AbstractTestNGCucumberTests {


    /**
     * Overrides parent setUpClass() to ensure tag filtering is available before
     * the Cucumber runner is created.
     * <p>
     * If a tag is passed via CLI (-Dcucumber.filter.tags=...), that value is kept.
     * If no CLI tag is provided, the method reads the "tags" parameter from
     * testng.xml and sets it as a fallback.
     * <p>
     * This allows flexible execution from both Maven command line and TestNG XML.
     */

    @Override
    @BeforeClass(alwaysRun = true)
    public void setUpClass(ITestContext context) {
        // CLI -D flag takes priority — if already set, leave it alone
        if (System.getProperty("cucumber.filter.tags") == null) {
            String xmlTag = context.getCurrentXmlTest() != null
                    ? context.getCurrentXmlTest().getParameter("tags") : null;
            if (xmlTag != null && !xmlTag.isBlank()) {
                System.setProperty("cucumber.filter.tags", xmlTag.trim());
            }
        }
        super.setUpClass(context); // parent creates the Cucumber runner — tag already set
    }

    @Override
    @DataProvider(parallel = true)
    public Object[][] scenarios() {
        return super.scenarios();
    }

    @AfterClass
    public void afterClass() {
        DriverFactory.quitAllDrivers();
    }
}
