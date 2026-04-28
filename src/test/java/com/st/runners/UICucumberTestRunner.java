package com.st.runners;

import com.st.core.DriverFactory;
import io.cucumber.testng.AbstractTestNGCucumberTests;
import io.cucumber.testng.CucumberOptions;
import org.testng.ITestContext;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.AfterClass;
import org.testng.annotations.DataProvider;

/**
 * Single UI runner supporting the hybrid parallel model:
 *
 *   Level 1 – TestNG runs each <test> block in its own thread (parallel="tests").
 *   Level 2 – Inside each block, scenarios run in parallel (DataProvider parallel=true).
 *
 * Tag resolution per block: testng.xml <parameter name="tags"> → CLI -D flag (CLI wins)
 *
 * How tag filtering works:
 *   We override setUpClass so the tag is in System.setProperty BEFORE the parent
 *   creates the Cucumber runner — meaning Cucumber itself does all the filtering.
 *   No custom PickleWrapper logic needed.
 */
@CucumberOptions(
        features = "src/test/resources/features/ui",
        glue = "com.st",
        plugin = {"pretty", "json:target/cucumber-reports/UI-Cucumber.json",
                  "html:target/cucumber-reports/html-report", "timeline:target/timeline"},
        monochrome = true
)
public class UICucumberTestRunner extends AbstractTestNGCucumberTests {

    /**
     * Override parent's @BeforeClass so we can inject the per-block tag
     * BEFORE super.setUpClass() creates the Cucumber runner instance.
     * Cucumber reads cucumber.filter.tags during runner construction — so the
     * property must be set here, not in a separate @BeforeClass that would
     * fire after the parent's.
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

    /** Each scenario gets its own thread → own browser, own login, own config. */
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
