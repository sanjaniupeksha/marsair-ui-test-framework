# 🎓 Beginner's Guide to IOMS Automation Framework

**Welcome to the IOMS Automation Framework!** 🚀

This guide is for **anyone new to test automation, Selenium, and Java**. Don't worry if you've never written automation code before—we'll explain everything step by step.

---

## 📚 Table of Contents

1. [What is Test Automation?](#what-is-test-automation)
2. [Framework Overview](#framework-overview)
3. [Core Concepts Explained](#core-concepts-explained)
4. [How the Framework Works](#how-the-framework-works)
5. [Your First Test](#your-first-test)
6. [Understanding testng.xml & Tags](#understanding-testngxml--tags)
7. [Concepts as We Go](#concepts-as-we-go)
8. [Common Questions](#common-questions)

---

## What is Test Automation?

### Traditional Testing (Manual)
```
Tester opens browser
    ↓
Clicks buttons manually
    ↓
Reads values on screen
    ↓
Verifies if correct
    ↓
Repeats for each test case
```
**Problem**: Slow, error-prone, boring, can't run 100 tests overnight

### Automated Testing
```
Write test code once
    ↓
Computer runs tests automatically
    ↓
Tests click buttons
    ↓
Tests read values
    ↓
Tests verify if correct
    ↓
Runs 100 times instantly
```
**Benefit**: Fast, reliable, runs 24/7, saves time and money

---

## Framework Overview

### What is This Framework?

Think of it as a **toolbox for writing tests**. It has:

```
┌─────────────────────────────────────────┐
│     IOMS Automation Framework           │
├─────────────────────────────────────────┤
│                                         │
│  ✓ Browser automation (Selenium)        │
│  ✓ Test scenarios (Cucumber)            │
│  ✓ Test execution (TestNG)              │
│  ✓ API testing (RestAssured)            │
│  ✓ Configuration management             │
│  ✓ Logging & Reporting                  │
│  ✓ Soft assertions (non-blocking)       │
│                                         │
└─────────────────────────────────────────┘
```

### What Does Each Part Do?

| Component | Purpose | Real-World Analogy |
|-----------|---------|-------------------|
| **Selenium** | Automates browser interactions | Remote control for website |
| **Cucumber** | Writes tests in human language | Recipe for a dish |
| **TestNG** | Runs tests and reports results | Project manager organizing tasks |
| **RestAssured** | Tests APIs (backend) | Testing raw data without UI |
| **ConfigManager** | Stores settings & credentials | Address book with passwords |
| **DriverFactory** | Creates browser instances | Factory that builds car engines |
| **Page Objects** | Represent web pages in code | Map of a building's layout |
| **Soft Assertions** | Check results without stopping | Inspector checking all issues before report |

---

## Core Concepts Explained

### 1. **Selenium WebDriver** - Automating the Browser

#### What is it?
Selenium is a tool that **remote controls** a real web browser (Chrome, Firefox, etc.) just like you would with a mouse and keyboard.

#### How It Works
```java
// Tell Selenium to open Google Chrome
WebDriver driver = new ChromeDriver();

// Tell Chrome to go to a website
driver.get("https://example.com");

// Tell Chrome to find and click a button
WebElement button = driver.findElement(By.id("submitBtn"));
button.click();

// Tell Chrome to get the text from a label
String text = driver.findElement(By.xpath("//h1")).getText();
System.out.println(text);  // Print what we found
```

#### Real-World Example
```
You want to test Google Search:

Step 1: Open browser → driver.get("https://google.com")
Step 2: Find search box → driver.findElement(By.name("q"))
Step 3: Type "selenium" → element.sendKeys("selenium")
Step 4: Click search → element.click()
Step 5: Check results → driver.findElement(By.xpath("//h3")).getText()
```

---

### 2. **Cucumber & BDD** - Writing Tests Like Stories

#### Traditional Test (Hard to Read)
```java
public void testLogin() {
    WebDriver driver = new ChromeDriver();
    driver.get("https://example.com/login");
    driver.findElement(By.id("username")).sendKeys("john");
    driver.findElement(By.id("password")).sendKeys("pass123");
    driver.findElement(By.id("loginBtn")).click();
    String title = driver.getTitle();
    Assert.assertEquals(title, "Dashboard");
}
```

**Problem**: Only developers understand this. Business people can't read it.

#### Cucumber Test (Anyone Can Read)
```gherkin
@test
Scenario: User logs in successfully
    Given I open the application
    When I enter username "john"
    And I enter password "pass123"
    And I click the login button
    Then I should see the dashboard
```

**Benefit**: Looks like English! Non-technical people can read and understand.

#### How It Works
```
Feature File (Gherkin/English)     Step Definition (Java Code)
─────────────────────────────────────────────────────────────────
                                   
Scenario: User logs in             @Scenario
    Given I open app     ━━━━→  public void iOpenApp() {
    When I enter user         driver.get(url);
    And I click login    ━━━━→  loginPage.clickLogin();
    Then I see dashboard ━━━━→  assert(dashboardVisible);
```

#### Real-World Analogy
- **Feature File** = Recipe (instructions anyone can read)
- **Step Definition** = Actual cooking (the real work)

---

### 3. **Page Object Model** - Organizing Test Code

#### Without Page Objects (Messy)
```java
public void testLogin() {
    driver.findElement(By.id("username")).sendKeys("john");
    driver.findElement(By.id("password")).sendKeys("pass123");
    driver.findElement(By.xpath("//button[@class='submit']")).click();
}

public void testForgotPassword() {
    driver.findElement(By.id("username")).sendKeys("john");
    driver.findElement(By.xpath("//a[@class='forgot']")).click();  // Same locator, different usage!
}
```

**Problem**: Locators repeated everywhere. If website changes, update 100 places!

#### With Page Objects (Clean)
```java
// LoginPage.java - Represents the login page
public class LoginPage {
    private WebDriver driver;
    private By usernameField = By.id("username");
    private By passwordField = By.id("password");
    private By loginButton = By.xpath("//button[@class='submit']");
    
    public void login(String username, String password) {
        driver.findElement(usernameField).sendKeys(username);
        driver.findElement(passwordField).sendKeys(password);
        driver.findElement(loginButton).click();
    }
}

// LoginSteps.java - Uses the page object
public class LoginSteps {
    private LoginPage loginPage;
    
    @When("I enter credentials and login")
    public void i_login() {
        loginPage.login("john", "pass123");
    }
}
```

**Benefit**: Change locators in ONE place, not 100!

#### Real-World Analogy
- **Without Page Objects** = Random documents scattered everywhere
- **With Page Objects** = Organized filing system

---

### 4. **Static Page Objects** - Reusing Objects Across Tests

#### The Problem
```
Test 1 (Login feature)
    └─ Creates LoginPage instance
    └─ Creates BrowserDriver instance
    └─ Logs in successfully
    └─ Closes (driver is lost)
    
Test 2 (Broadcast feature)
    └─ Needs to use same browser session from Test 1
    └─ But driver is GONE! 😞
    └─ Has to login AGAIN (wastes 5 seconds × 100 tests = 500 seconds!)
```

#### The Solution - Static Objects
```
Test 1 (Login feature)
    └─ Creates static LoginPage instance
    └─ Creates static WebDriver instance
    └─ Logs in successfully
    └─ KEEPS driver and page objects (stored in STATIC memory)
    
Test 2 (Broadcast feature)
    └─ Reuses same static driver from Test 1
    └─ Reuses same static LoginPage
    └─ NO NEED TO LOGIN AGAIN! ✅
    └─ Saves 5 seconds × 100 tests = 500 seconds total!
```

#### Real-World Analogy
- **Instance Objects** = Disposable coffee cup (use once, throw away)
- **Static Objects** = Permanent toolbox (use forever, save time/money)

---

### 5. **Soft Assertions** - Multiple Checks Without Stopping

#### Hard Assertions (Traditional)
```java
Assert.assertEquals(title, "Dashboard");  // ❌ FAILS → STOPS HERE
Assert.assertEquals(username, "John");    // ⏸️ NEVER RUNS
Assert.assertEquals(role, "Admin");       // ⏸️ NEVER RUNS
```

**Problem**: Test stops on first failure. You don't see all failures!

#### Soft Assertions (Smart)
```java
SoftAssertionUtil.assertEquals(title, "Dashboard");     // ❌ FAILS → Continue
SoftAssertionUtil.assertEquals(username, "John");       // ❌ FAILS → Continue
SoftAssertionUtil.assertEquals(role, "Admin");          // ✅ PASSES → Continue

// At end of test:
SoftAssertionUtil.assertAll();  // Report ALL 3 issues at once!
```

**Benefit**: See ALL failures at once, not just the first one!

#### Real-World Analogy
- **Hard Assertions** = Inspector stops after finding first broken window
- **Soft Assertions** = Inspector checks everything, then reports all issues

---

## How the Framework Works

### The Complete Flow - Step by Step

```
┌─────────────────────────────────────────────────────────────┐
│ YOU RUN THIS COMMAND:                                       │
│ mvn test -Dtest=UICucumberTestRunner -Denvironment=sit     │
└─────────────────────────────────────────────────────────────┘
                        ↓
        ┌───────────────────────────────────┐
        │ Maven Reads Command               │
        │ - Environment: SIT                 │
        │ - Test Runner: UICucumberTestRunner│
        │ - Browser: Chrome (default)        │
        └───────────────────────────────────┘
                        ↓
        ┌───────────────────────────────────┐
        │ ConfigManager Loads Config         │
        │ 1. Read src/test/resources/config/ │
        │    sit.properties                  │
        │ 2. Load base.url, browser type     │
        │ 3. Load src/test/resources/config/ │
        │    passwords_sit.properties        │
        │ 4. Decrypt passwords if needed     │
        │ 5. Store in memory                 │
        └───────────────────────────────────┘
                        ↓
        ┌───────────────────────────────────┐
        │ @Before Hook (Hooks.java)         │
        │ 1. Runs BEFORE each scenario      │
        │ 2. Initializes WebDriver          │
        │ 3. Opens browser                  │
        │ 4. Performs login                 │
        │ 5. Gets user role                 │
        │ 6. Verifies login success         │
        └───────────────────────────────────┘
                        ↓
        ┌───────────────────────────────────┐
        │ Cucumber Reads Feature File       │
        │ Finds @test tagged scenarios      │
        │ Parses each step                  │
        └───────────────────────────────────┘
                        ↓
        ┌───────────────────────────────────┐
        │ SCENARIO RUNS:                    │
        │                                   │
        │ Step 1: Given...                  │
        │   └─ Calls matching step method   │
        │   └─ Uses page objects            │
        │   └─ Soft assertion collects any  │
        │      failures                     │
        │                                   │
        │ Step 2: When...                   │
        │   └─ Calls matching step method   │
        │   └─ More soft assertions         │
        │                                   │
        │ Step 3: Then...                   │
        │   └─ Verification step            │
        │   └─ More soft assertions         │
        └───────────────────────────────────┘
                        ↓
        ┌───────────────────────────────────┐
        │ @After Hook (Hooks.java)          │
        │ 1. Calls SoftAssertionUtil.       │
        │    assertAll()                    │
        │ 2. If any soft assertions failed: │
        │    └─ Throws AssertionError       │
        │    └─ Scenario FAILS ❌           │
        │ 3. If all soft assertions passed: │
        │    └─ Clears errors for next test │
        │    └─ Scenario PASSES ✅          │
        │ 4. Does NOT quit browser (reuse  │
        │    for next scenario)             │
        └───────────────────────────────────┘
                        ↓
        ┌───────────────────────────────────┐
        │ NEXT SCENARIO:                    │
        │ 1. @Before Hook runs again        │
        │ 2. Browser already open           │
        │ 3. User already logged in         │
        │ 4. Scenario uses same browser     │
        │    session (saves login time!)    │
        └───────────────────────────────────┘
                        ↓
        ┌───────────────────────────────────┐
        │ ALL SCENARIOS COMPLETE:           │
        │ 1. @AfterClass in test runner     │
        │ 2. Calls DriverFactory.quitDriver│
        │ 3. Closes browser                 │
        │ 4. Generates reports              │
        └───────────────────────────────────┘
                        ↓
        ┌───────────────────────────────────┐
        │ REPORTS GENERATED:                │
        │ - HTML report                     │
        │ - JSON data                       │
        │ - Masterthought report            │
        │ - Test execution summary          │
        └───────────────────────────────────┘
                        ↓
        ┌───────────────────────────────────┐
        │ CONSOLE OUTPUT:                   │
        │ Tests run: 5                      │
        │ Failures: 0 ✅ (all soft assertions passed)
        │ Errors: 0                         │
        │ BUILD SUCCESS                     │
        └───────────────────────────────────┘
```

---

## Your First Test

### Step 1: Understand the Feature File

**File**: `src/test/resources/features/ui/login.feature`

```gherkin
@test
Scenario: User logs in successfully
    Given I open the application
    When I enter username and password
    And I click the login button
    Then I should see the dashboard
```

**What This Means**:
- `@test` = Tag to identify this test
- `Scenario` = One test case
- `Given` = Setup (prepare for test)
- `When` = Action (what we're testing)
- `Then` = Verification (check results)

---

### Step 2: Find the Step Definition Code

**File**: `src/test/java/com/ioms/steps/ui/LoginSteps.java`

```java
public class LoginSteps {
    private static LoginPage loginPage;
    
    @Given("I open the application")
    public void i_open_the_application() {
        logger.info("Opening application");
        // Code that opens the browser
    }
    
    @When("I enter username and password")
    public void i_enter_credentials() {
        logger.info("Entering credentials");
        // Code that enters username/password
    }
    
    @Then("I should see the dashboard")
    public void i_should_see_dashboard() {
        logger.info("Verifying dashboard");
        // Code that checks if dashboard is visible
    }
}
```

**How Cucumber Connects Them**:
```
Feature File Step        →  Step Definition Method
"Given I open..."        →  @Given("I open the application")
"When I enter..."        →  @When("I enter username and password")
"Then I should see..."   →  @Then("I should see the dashboard")
```

---

### Step 3: Understand the Page Object

**File**: `src/test/java/com/ioms/pages/ui/LoginPage.java`

```java
public class LoginPage {
    private WebDriver driver;
    
    // Element locators (CSS selectors or XPath)
    private By usernameInput = By.id("username");
    private By passwordInput = By.id("password");
    private By loginButton = By.xpath("//button[text()='Login']");
    private By dashboardHeading = By.xpath("//h1[text()='Dashboard']");
    
    // Methods
    public void enterUsername(String username) {
        SeleniumUtils.type(usernameInput, username);  // Type text
    }
    
    public void enterPassword(String password) {
        SeleniumUtils.type(passwordInput, password);
    }
    
    public void clickLogin() {
        SeleniumUtils.clickElement(loginButton);  // Click button
    }
    
    public boolean isDashboardVisible() {
        return SeleniumUtils.isDisplayed(dashboardHeading);  // Check if element exists
    }
}
```

**How It's Used in Steps**:
```java
@When("I enter username and password")
public void i_enter_credentials() {
    loginPage.enterUsername("testuser");
    loginPage.enterPassword("password123");
}

@Then("I should see the dashboard")
public void i_should_see_dashboard() {
    SoftAssertionUtil.assertTrue(
        loginPage.isDashboardVisible(),
        "Dashboard should be visible"
    );
}
```

---

### Step 4: Run the Test

```bash
mvn clean test -Dtest=UICucumberTestRunner -Denvironment=sit -Dbrowser=chrome -Dheadless=false
```

**What This Command Does**:
- `mvn clean` = Delete old build files (ensures fresh start)
- `test` = Run tests
- `-Dtest=UICucumberTestRunner` = Run only UI tests (not API tests)
- `-Denvironment=sit` = Use SIT environment config
- `-Dbrowser=chrome` = Use Chrome browser
- `-Dheadless=false` = Show the browser window (not headless)

**What Happens**:
1. ✅ Cleans previous build
2. ✅ Compiles code
3. ✅ Browser opens (Chrome)
4. ✅ Goes to login page
5. ✅ Enters credentials
6. ✅ Clicks login
7. ✅ Checks dashboard is visible
8. ✅ Test passes (BUILD SUCCESS)

---

## Understanding testng.xml & Tags

### What is testng.xml?

**testng.xml** is a configuration file that tells TestNG how to run tests. Think of it as a **master control panel**.

**File Location**: `testng.xml` (in project root)

```xml
<?xml version="1.0" encoding="UTF-8"?>
<suite name="Automation Suite" parallel="false" thread-count="1">
    <test name="UI Tests">
        <parameter name="env" value="sit"/>
        <classes>
            <class name="com.ioms.runners.UICucumberTestRunner" />
        </classes>
    </test>
</suite>
```

**What Each Part Means**:
- `<suite>` = Entire test suite (all tests)
- `parallel="false"` = Run tests one at a time (not in parallel)
- `thread-count="1"` = Use 1 thread (1 browser instance)
- `<test name="UI Tests">` = One test group
- `<parameter env="sit">` = Default environment
- `<class>` = Which test runner to use

---

### When Do We Use testng.xml?

#### Scenario 1: Run from Command Line (Most Common)
```bash
mvn clean test -Dtest=UICucumberTestRunner -Denvironment=sit
```
**What Happens**:
- testng.xml is **IGNORED**
- Uses command-line parameters instead
- You control everything via `-D` parameters

#### Scenario 2: Run Without Parameters (Using testng.xml)
```bash
mvn test
```
**What Happens**:
- testng.xml is **USED**
- Uses the settings in testng.xml
- Default: environment=sit, UI tests

**Real-World Analogy**:
- **Command Line** = You telling someone exactly what to do
- **testng.xml** = Default instructions they follow if you don't tell them

---

### Understanding Tags in the Runner

#### What Are Tags?

Tags are **labels** on test scenarios that tell Cucumber which tests to run.

**File**: `src/test/java/com/ioms/runners/UICucumberTestRunner.java`

```java
@CucumberOptions(
    features = "src/test/resources/features/ui",
    glue = "com.ioms",
    plugin = {"pretty", "json:target/cucumber.json"},
    tags = "@Sanity"    // ← THIS IS THE TAG FILTER
)
public class UICucumberTestRunner extends AbstractTestNGCucumberTests {
    // ...
}
```

**What `tags = "@Sanity"` Means**:
- Run ONLY scenarios with `@Sanity` tag
- Ignore all other scenarios
- Ignore scenarios without tags

---

### How Tags Work

#### Feature File (Where Tags Are Defined)
```gherkin
@Sanity
Scenario: User logs in successfully
    Given I open the application
    When I enter username and password
    Then I should see the dashboard

@Regression
Scenario: Invalid login shows error
    Given I open the application
    When I enter wrong credentials
    Then I should see error message

Scenario: Remember me checkbox works
    Given I open the application
    Then I should see remember me checkbox
```

#### What Gets Run
```
Using: tags = "@Sanity"
    ├─ @Sanity Scenario → RUNS ✅
    ├─ @Regression Scenario → SKIPPED ❌
    └─ No tag Scenario → SKIPPED ❌
    
Result: Only 1 test runs
```

---

### Common Tag Examples

#### Example 1: Run Only Sanity Tests
```java
@CucumberOptions(tags = "@Sanity")
```
**Effect**: Runs only scenarios marked with `@Sanity`

#### Example 2: Run Sanity OR Regression
```java
@CucumberOptions(tags = "@Sanity or @Regression")
```
**Effect**: Runs scenarios with `@Sanity` OR `@Regression` (or both)

#### Example 3: Run Sanity AND High Priority
```java
@CucumberOptions(tags = "@Sanity and @HighPriority")
```
**Effect**: Runs only scenarios with BOTH tags

#### Example 4: Run Everything EXCEPT Smoke
```java
@CucumberOptions(tags = "not @Smoke")
```
**Effect**: Skips all `@Smoke` tests, runs everything else

---

### Current Framework Configuration

#### What Tags Are Currently Used?

**In UICucumberTestRunner**:
```java
tags = "@Sanity"
```
**Means**: Only scenarios with `@Sanity` tag run

#### How to Change Tags

**Option 1: Change in Code**
```java
// Before
@CucumberOptions(tags = "@Sanity")

// After - to run @test scenarios
@CucumberOptions(tags = "@test")
```

**Option 2: Override via Command Line**
```bash
# Change tag without editing code
mvn test -Dcucumber.filter.tags="@test"
```

---

### Practical Example: Multiple Test Suites

**Scenario**: You want different test runners for different purposes.

**File 1: UICucumberTestRunner.java**
```java
@CucumberOptions(
    features = "src/test/resources/features/ui",
    tags = "@Sanity"  // Quick tests for daily runs
)
public class UICucumberTestRunner extends AbstractTestNGCucumberTests {
}
```

**File 2: UIRegressionTestRunner.java** (hypothetical)
```java
@CucumberOptions(
    features = "src/test/resources/features/ui",
    tags = "@Regression"  // Complete tests before release
)
public class UIRegressionTestRunner extends AbstractTestNGCucumberTests {
}
```

**Usage**:
```bash
# Quick daily sanity tests
mvn test -Dtest=UICucumberTestRunner

# Complete regression before release
mvn test -Dtest=UIRegressionTestRunner
```

---

### Priority Order: Command Line vs testng.xml vs Code

When you run tests, they're checked in this order:

```
1. Command Line Parameters (-D flags)
   └─ Highest priority! Overrides everything
   └─ Example: mvn test -Dtest=UICucumberTestRunner -Dcucumber.filter.tags="@test"

2. testng.xml Configuration
   └─ Used if no command-line parameters
   └─ <parameter env="sit"/>

3. Code Defaults (@CucumberOptions)
   └─ Used if nothing else specified
   └─ tags = "@Sanity"
```

**Real-World Analogy**:
- **Command Line** = Urgent instruction from boss (highest priority)
- **testng.xml** = Standing orders for the day
- **Code Defaults** = Default procedures if nothing else says

---

## Common Task Examples

### Task 1: Run Only Sanity Tests (Quick Check)
```bash
mvn clean test -Dtest=UICucumberTestRunner -Dcucumber.filter.tags="@Sanity"
```

### Task 2: Run Sanity OR Smoke Tests
```bash
mvn clean test -Dtest=UICucumberTestRunner -Dcucumber.filter.tags="@Sanity or @Smoke"
```

### Task 3: Run All Tests EXCEPT Slow Tests
```bash
mvn clean test -Dtest=UICucumberTestRunner -Dcucumber.filter.tags="not @Slow"
```

### Task 4: Run Everything
```bash
mvn clean test -Dtest=UICucumberTestRunner
# Runs all @Sanity tests (the default tag in runner)
```

### Task 5: Use testng.xml Defaults (No Command Line)
```bash
mvn clean test
# Uses testng.xml → runs UICucumberTestRunner → uses @Sanity tag
```

---

## Concepts as We Go

### Concept 1: XPath & CSS Selectors

**What Are They?** Ways to find elements on a web page.

#### CSS Selector (Simpler)
```
By.cssSelector("input#username")
     └─ Finds <input> with id="username"

By.cssSelector("button.submit-btn")
     └─ Finds <button> with class="submit-btn"

By.cssSelector("div > p.title")
     └─ Finds <p> inside <div> with class="title"
```

#### XPath (More Powerful)
```
By.xpath("//input[@id='username']")
     └─ Finds <input> with id="username"

By.xpath("//button[text()='Login']")
     └─ Finds <button> with text "Login"

By.xpath("//div[@class='container']//span")
     └─ Finds any <span> inside <div> with class="container"
```

**Real-World Analogy**:
- CSS = Address: "123 Main Street, Apt 5"
- XPath = Detailed directions: "On Main Street, go to house with red door"

---

### Concept 2: Waits - Making Tests Reliable

**The Problem**:
```
Website loads slowly
Test runs fast
Test looks for element before it appears
Test fails ❌ (but website works fine)
```

**The Solution - Explicit Wait**:
```java
// Wait UP TO 30 seconds for element to appear
WebElement element = SeleniumUtils.waitForVisible(By.id("dashboard"));

// Then use it
element.getText();
```

**Real-World Analogy**:
- **No Wait** = Looking for your friend, not seeing them, leaving immediately
- **With Wait** = Looking for your friend, waiting 30 seconds, then leaving

---

### Concept 3: Logging - Debugging Tests

**Why Log?**
When test fails, you need to know what happened.

```java
logger.debug("Clicking login button");          // Minor detail
logger.info("User logged in successfully");     // Important info
logger.warn("Element took 25 seconds to appear");// Warning
logger.error("Failed to click button");         // Error
```

**Console Output**:
```
[DEBUG] Entering username: john
[INFO] User logged in successfully
[INFO] Dashboard is visible
[DEBUG] Checking for notifications
✅ TEST PASSED
```

---

### Concept 4: Configuration Files - Not Hardcoding

**Bad Way** (Hardcoded):
```java
driver.get("https://sit.example.com");  // ❌ Hardcoded URL
String username = "testuser";            // ❌ Hardcoded credentials
```

**Good Way** (Configuration):
```java
// properties file:
// base.url=https://sit.example.com
// admin.username=testuser

driver.get(ConfigManager.getBaseUrl());
String username = ConfigManager.getPropertyDecrypted("admin.username");
```

**Why?**
- Change URL without touching code
- Run tests against different environments
- Keep credentials secure

---

### Concept 5: ThreadLocal - Thread-Safe Storage

**What's a Thread?**
When tests run in parallel, each test runs on its own "thread" (like separate workers).

**Problem Without ThreadLocal**:
```
Test 1 (Thread A)          Test 2 (Thread B)
  └─ Set driver = Chrome     └─ Set driver = Firefox
  └─ Read driver (Chrome) ✓  └─ Read driver (Firefox) ✓
  └─ But sometimes...        
     └─ Reads Firefox ❌      └─ Reads Chrome ❌
```

**Solution With ThreadLocal**:
```
ThreadLocal<WebDriver> driver = ThreadLocal.withInitial(...);

Test 1 (Thread A)          Test 2 (Thread B)
  └─ driver.set(Chrome)      └─ driver.set(Firefox)
  └─ driver.get() = Chrome   └─ driver.get() = Firefox
  └─ Always correct! ✅      └─ Always correct! ✅
```

---

### Concept 6: Soft Assertions - Collecting Failures

**Flow**:
```
Step 1: Check title
    └─ Expected: "Dashboard", Got: "Home"
    └─ Soft Assert: Records failure, continues

Step 2: Check username
    └─ Expected: "John", Got: "John"
    └─ Soft Assert: Passes, continues

Step 3: Check role
    └─ Expected: "Admin", Got: "User"
    └─ Soft Assert: Records failure, continues

@After Hook: assertAll()
    └─ Found 2 failures
    └─ Throws AssertionError with both failures
    └─ Test FAILS with complete report
```

---

## Common Questions

### Q1: Where Do I Write Tests?

**A**: In feature files in human language:
```
src/test/resources/features/ui/
├── login.feature
├── broadcast_messages.feature
└── dashboard.feature
```

### Q2: Do I Need to Know Java?

**A**: A little bit! You'll need to write step definitions in Java. But you don't need to be a Java expert. Just:
- Know what variables are
- Know how methods work
- Know if/else statements

### Q3: What if a Test Fails?

**A**: 
1. Read the error message (it tells you what's wrong)
2. Check the logs (stored in `target/logs/`)
3. Look at the HTML report (`target/cucumber-reports/`)
4. Trace through your step definitions and page objects

### Q4: How Long Does a Test Take?

**A**: Depends on website speed. Usually:
- Simple test: 5-10 seconds
- Complex test: 30-60 seconds
- 100 tests: 30-60 minutes

With session reuse, subsequent tests are faster!

### Q5: What's "Session Reuse"?

**A**: Instead of:
```
Test 1: Login (5s) → Run test (5s) → Logout (1s) = 11s
Test 2: Login (5s) → Run test (5s) → Logout (1s) = 11s
Test 3: Login (5s) → Run test (5s) → Logout (1s) = 11s
─────────────────────────────────────────────────
Total: 33 seconds
```

We do:
```
Test 1: Login (5s) → Run test (5s) = 10s [Keep browser open]
Test 2: [Browser already logged in] → Run test (5s) = 5s
Test 3: [Browser already logged in] → Run test (5s) = 5s
─────────────────────────────────────────────────
Total: 20 seconds (saves 13 seconds!)
```

### Q6: What's a "Page Object"?

**A**: A Java class that represents a web page. It has:
- Element locators (how to find buttons, inputs, etc.)
- Methods (what you can do on that page)

Example:
```
LoginPage
├─ usernameField
├─ passwordField
├─ loginButton
├─ login(username, password)
└─ isLoginSuccessful()
```

### Q7: What Does "@test" Mean?

**A**: It's a tag that marks which tests to run:

```bash
# Run only @test scenarios
mvn test -Dtest=UICucumberTestRunner

# This runs any scenario with @test tag
@test
Scenario: Login  ← This runs

# This won't run (no @test tag)
Scenario: Logout ← This doesn't run
```

### Q8: What's "Cucumber"?

**A**: A tool that lets you write tests in **English-like language** instead of code:

```gherkin
# English-like (Cucumber reads this)
Given I am on the login page
When I enter credentials
Then I should see the dashboard

# vs Code way (traditional, hard to read)
public void testLogin() {
    driver.get("login.html");
    driver.findElement(By.id("user")).sendKeys("john");
    // ... 50 more lines of code
}
```

### Q9: What's "TestNG"?

**A**: A tool that **runs** tests and **reports** results:
- Runs tests in sequence or parallel
- Generates test reports
- Tracks pass/fail
- Integrates with CI/CD

### Q10: Where Do I Find Errors?

**A**: Three places:

1. **Console Output** (while test runs)
   ```bash
   mvn test
   # Watch for [ERROR] messages
   ```

2. **Log File** (`target/logs/test.log`)
   ```bash
   tail -f target/logs/test.log
   ```

3. **HTML Report** (`target/cucumber-reports/index.html`)
   - Open in browser
   - See detailed failure report

---

## Next Steps

### 1. **Run Your First Test**
```bash
mvn clean test -Dtest=UICucumberTestRunner -Denvironment=sit -Dbrowser=chrome -Dheadless=false
```

**Simpler Version** (uses defaults):
```bash
mvn clean test -Dtest=UICucumberTestRunner
# Uses: environment=sit, browser=chrome, headless=false (defaults)
```

### 2. **Look at Existing Tests**
- Open `src/test/resources/features/ui/`
- Read a feature file
- Find matching step in `src/test/java/com/ioms/steps/ui/`
- Follow the code flow

### 3. **Write Your First Step**
1. Add a scenario in a feature file
2. Create a step definition method
3. Create a page object method
4. Run the test

### 4. **Understand the Reports**
- After running tests, open `target/cucumber-reports/index.html`
- See what passed, what failed
- Check logs for details

### 5. **Read the Full Documentation**
- **QUICK_START.md**: Fast commands reference
- **README.md**: Complete documentation
- **Code comments**: Explanations in actual code

---

## Key Takeaways

✅ **Tests are just code**: Selenium controls browser, Cucumber makes it readable  
✅ **Page Objects organize code**: One place to change if website changes  
✅ **Static objects save time**: Reuse browser across tests  
✅ **Soft Assertions catch all errors**: See complete failure report  
✅ **Configuration is flexible**: Same tests, different environments  
✅ **Logging helps debugging**: Always know what went wrong  
✅ **This framework does it right**: Best practices built-in  

---

## You're Ready! 🎉

You now understand:
- What test automation is
- How this framework works
- What each component does
- How tests flow from start to end
- Key concepts you'll encounter

**Next**: Run a test and explore the code!

```bash
mvn clean test -Dtest=UICucumberTestRunner -Denvironment=sit -Dbrowser=chrome -Dheadless=false
```

Happy testing! 🚀

---

**Questions?** Check the code comments—they explain everything!  
**Want more?** Read README.md for complete documentation.


