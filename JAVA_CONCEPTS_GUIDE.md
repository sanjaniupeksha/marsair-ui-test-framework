# Java & Framework Concepts — Beginner's Reference

This guide explains the core technologies used in this framework. Read this before diving into the code.

---

## 1. Java Basics

### Classes and Objects

A **class** is a blueprint. An **object** is an instance of that blueprint.

```java
public class Car {
    String colour;          // field

    void drive() {
    }        // method
}

// Usage:
Car myCar = new Car();      // object created from the blueprint
```

### Static vs Instance

- **Instance method/field** — belongs to an object. Each object has its own copy.
- **Static method/field** — belongs to the class itself. Shared across all objects.

```java
public class Counter {
    static int total = 0;   // shared — one value for all
    int myCount = 0;        // per-object — each object has its own
}
```

In this framework, `ConfigManager` and `DriverFactory` use **static** methods so any step/page can call them without
needing an object reference.

### Inheritance

One class can extend another to inherit its fields and methods.

```java
// This framework does NOT use a shared BasePage.
// Each page class receives the WebDriver directly via constructor:

public class LoginPage {
    private final WebDriver driver;

    public LoginPage(WebDriver driver) {
        this.driver = driver;   // driver passed in, not inherited
    }
}
```

This keeps each page independent and thread-safe — no shared state between pages.

### Static Block vs Constructor

Static block and constructor are both used for initialization in Java, but they run at different times and serve
different purposes.

#### Quick Difference

| Feature                 | Static Block            | Constructor               |
|-------------------------|-------------------------|---------------------------|
| Belongs to              | Class                   | Object                    |
| Runs when               | Class loads into JVM    | Object is created (`new`) |
| Runs how many times     | **Once** per class load | Every time `new` is used  |
| Access to instance vars | ❌ No direct access      | ✅ Yes                     |
| Used for                | Static / shared setup   | Per-object initialization |

#### Code Example

```java
public class Example {

    static int sharedValue;   // belongs to the CLASS — one copy for everyone

    static {
        // STATIC BLOCK — runs ONCE when the class is first loaded by the JVM
        // Runs BEFORE any object is created, BEFORE any method is called
        sharedValue = 42;
        System.out.println("Static block ran");
    }

    int instanceValue;        // belongs to the OBJECT — each object has its own

    public Example() {
        // CONSTRUCTOR — runs every time  new Example()  is called
        instanceValue = 100;
        System.out.println("Constructor ran");
    }
}

// Usage:
Example a = new Example();   // prints: "Static block ran"  →  "Constructor ran"
Example b = new Example();   // prints: "Constructor ran" only — static block already ran
```

#### In this framework — `ConfigManager` uses a static block, not a constructor

```java
public class ConfigManager {

    static final Properties defaultProperties = new Properties();
    static final String baseEnv;

    static {
        // Runs ONCE — the very first time any code calls ConfigManager.anything()
        // Loads sit.properties + passwords_sit.properties into defaultProperties
        String envProp = System.getProperty("environment");
        baseEnv = (envProp != null) ? envProp : "sit";
        loadPropertiesForEnv(baseEnv, defaultProperties);
    }

    // No constructor — all methods are static. You never do: new ConfigManager()
    // This is the Utility Class pattern — static only, no instances needed.
}
```

Why a static block and not a constructor:

- `ConfigManager` is never instantiated — no `new ConfigManager()` anywhere in the codebase
- `defaultProperties` is shared state — belongs to the class, not to any object
- Properties must be loaded **once**, before the first test thread needs them
- A constructor would require creating an object first — unnecessary here

### `ThreadLocal<T>`

A special Java class that gives each thread its own separate copy of a variable.
Why ThreadLocal in Selenium?

Use to provide isolated WebDriver instances for each parallel thread and avoid shared-state issues.
```java
public class Example {
    static ThreadLocal<String> name = new ThreadLocal<>();

    public static void threadOneWork() {
        name.set("Alice");      // Thread 1 sets "Alice" — Thread 2 cannot see this
        System.out.println(name.get()); // prints "Alice"
    }

    public static void threadTwoWork() {
        name.set("Bob");        // Thread 2 sets "Bob" — Thread 1 cannot see this
        System.out.println(name.get()); // prints "Bob"
    }
}
```

**Why it matters here:** `ConfigManager` and `DriverFactory` use `ThreadLocal` so that two parallel threads never share
environment, browser, or WebDriver — each thread is fully isolated.

---

## 2. Maven

Maven is a **build tool**. It compiles your code, runs tests, and manages dependencies.

### pom.xml

The project configuration file. Defines:

- **Dependencies** — libraries your project needs (Selenium, Cucumber, TestNG, etc.)
- **Plugins** — tools that run during build phases (Surefire runs tests, Masterthought generates reports)
- **Properties** — reusable values like version numbers and default parameters

### Build Lifecycle

Maven has phases that run in order:

```
clean  →  compile  →  test  →  package  →  verify  →  install
```

| Command            | What it does                                                       |
|--------------------|--------------------------------------------------------------------|
| `mvn clean`        | Deletes the `target/` folder                                       |
| `mvn test`         | Compiles and runs tests                                            |
| `mvn verify`       | Runs tests **and** runs post-test plugins (e.g. report generation) |
| `mvn clean verify` | Clean first, then verify — safest option                           |

> Always use `mvn clean verify` in this framework so the Masterthought report is generated.

### Passing Parameters via `-D`

`-D` sets a **property** that Maven (and the test JVM) can read.

```powershell
mvn clean verify -Denvironment=uat -Dbrowser=chrome
```

These become available in the test JVM via:

```java
public class ReadProperties {
    static void main(String[] args) {
        String env = System.getProperty("environment"); // returns "uat"
        String browser = System.getProperty("browser");     // returns "chrome"
    }
}
```

The `pom.xml` `<systemPropertyVariables>` block maps Maven properties to JVM system properties so they reach the test
code.

### Dependencies

```xml

<dependency>
    <groupId>org.seleniumhq.selenium</groupId>
    <artifactId>selenium-java</artifactId>
    <version>4.11.0</version>
</dependency>
```

Maven downloads this library automatically from Maven Central. No manual jar downloads needed.

---

## 3. Cucumber (BDD)

### What is BDD?

**Behaviour Driven Development** — tests are written in plain English so both technical and non-technical people can
read them.

### Gherkin Syntax

```text
Feature: Login

  @Sanity
  Scenario: User logs in successfully
    Given I navigate to the IOMS login page
    When  I enter valid credentials
    Then  I should see the dashboard
```

- **Feature** — groups related scenarios
- **Scenario** — one test case
- **Given/When/Then** — steps
- **@Sanity** — a tag used to filter which scenarios run

### Step Definitions

Each Gherkin step is mapped to a Java method:

```java
package com.example;

public class LoginSteps {
    @Given("I navigate to the IOMS login page")
    public void navigateToLoginPage() {
        // implementation
    }
}
```

Cucumber matches the step text to the annotation text and calls the method.

### Glue

`glue = "com.st"` tells Cucumber which package to scan for step definitions and hooks.

### Tags

Tags control which scenarios run. On PowerShell use single quotes to prevent `@` being treated as a special character:

```powershell
mvn clean verify -Dtest=UICucumberTestRunner '-Dcucumber.filter.tags=@Sanity'
mvn clean verify -Dtest=UICucumberTestRunner '-Dcucumber.filter.tags=@Sanity and @Login'
mvn clean verify -Dtest=UICucumberTestRunner '-Dcucumber.filter.tags=@Sanity or @Regression'
```

### Hooks

Special methods that run before/after every scenario:

```java
public class Hooks {
    @Before(order = 0)
    public void firstBeforeMethod() {
    }  // runs first before scenario

    @Before(order = 1)
    public void secondBeforeMethod() {
    } // runs second

    @After
    public void afterScenario() {
    }      // runs after scenario
}
```

Lower `order` number = runs first.

---

## 4. TestNG

TestNG is a **test runner**. It controls which tests run, in what order, and how many threads.

### Annotations

```java
public class ExampleTest {
    @BeforeSuite
    public void setupSuite() {
    }    // runs once before all tests in the suite

    @BeforeClass
    public void setupClass() {
    }    // runs once before all tests in the class

    @AfterClass
    public void teardownClass() {
    } // runs once after all tests in the class

    @DataProvider(name = "data")
    public Object[][] provideData() {
        return new Object[0][];
    } // supplies data rows
}
```

> Note: `@Before` / `@After` in this framework are **Cucumber** annotations, not TestNG.

### testng.xml

Defines the test suite configuration:

```xml

<suite name="My Suite" parallel="tests" thread-count="2">
    <test name="Sanity">
        <parameter name="environment" value="sit"/>
        <parameter name="tags" value="@Sanity"/>
        <classes>
            <class name="com.st.runners.UICucumberTestRunner"/>
        </classes>
    </test>
</suite>
```

- `parallel="tests"` — each `<test>` block runs in its own thread
- `thread-count="2"` — maximum 2 threads at once
- `<parameter>` — values passed to the test class, readable via `ITestContext`

### How Cucumber + TestNG Work Together

`UICucumberTestRunner extends AbstractTestNGCucumberTests`

- TestNG calls the runner's `setUpClass()` — this creates the Cucumber runtime and applies tag filtering
- The runner's `@DataProvider scenarios()` returns all matching Cucumber scenarios as rows
- TestNG treats each scenario as a separate test case to execute
- `parallel = true` in `@DataProvider` means each scenario runs in its own thread simultaneously
- Thread count per block is controlled by `dataproviderthreadcount` in `pom.xml`

---

## 5. Selenium WebDriver

Selenium controls a real browser from Java code.

### Key operations

```java
public class SeleniumExample {
    public void demonstrate(WebDriver driver) {
        driver.get("https://example.com");                          // open URL
        driver.findElement(By.id("username")).sendKeys("admin");    // find and type
        driver.findElement(By.cssSelector(".btn")).click();         // click
        String title = driver.getTitle();                           // get page title
        driver.quit();                                              // close browser
    }
}
```

### Locators

How Selenium finds elements on the page:

| Locator          | Example                                |
|------------------|----------------------------------------|
| `By.id`          | `By.id("username")`                    |
| `By.cssSelector` | `By.cssSelector(".login-btn")`         |
| `By.xpath`       | `By.xpath("//button[@type='submit']")` |

### WebDriverWait

Waits for a condition before proceeding — prevents failures when pages load slowly:

```java
public class WaitExample {
    public void waitForButton(WebDriver driver) {
        WebDriverWait wait = new WebDriverWait(driver, Duration.ofSeconds(30));
        wait.until(ExpectedConditions.elementToBeClickable(By.id("submit")));
    }
}
```

### ThreadLocal in DriverFactory

Each test thread needs its own browser window. `ThreadLocal<WebDriver>` gives each thread its own `WebDriver` instance:

```java
public class DriverFactory {
    private static final ThreadLocal<WebDriver> driverThreadLocal = new ThreadLocal<>();

    public static void createDriver() {
        driverThreadLocal.set(new ChromeDriver()); // each thread stores its own driver
    }

    public static WebDriver getDriver() {
        return driverThreadLocal.get(); // returns THIS thread's driver only
    }
}
```

---

## 6. Multi-Threading in Tests

### What is a Thread?

A thread is an independent path of execution. Multiple threads run concurrently, like having multiple workers doing
different jobs at the same time.

### Why Parallel Tests?

Running tests in parallel saves time. 10 tests taking 1 minute each = 10 minutes sequentially, but only ~1 minute if run
in parallel with 10 threads.

### Thread Safety

When multiple threads share data, they can interfere with each other. For example, if two threads both write to the same
variable, the result is unpredictable.

**Solution:** `ThreadLocal` — each thread has its own copy, so they never interfere.

### This Framework's Thread Model

The framework uses a **hybrid two-level parallel model**:

```
Level 1 — TestNG parallelises <test> blocks (parallel="tests")
Level 2 — Inside each block, scenarios run in parallel (DataProvider parallel=true)

Admin Block (tags=@Sanity, role=admin)     Dealer Block (tags=@Regression, role=dealer)
──────────────────────────────────         ──────────────────────────────────────────
Scenario A → Thread 1                      Scenario C → Thread 3
  ConfigManager ThreadLocal                  ConfigManager ThreadLocal
    env  = sit                                 env  = sit
    role = admin                               role = dealer
  DriverFactory ThreadLocal                  DriverFactory ThreadLocal
    WebDriver = Chrome window #1               WebDriver = Chrome window #3
  Login as admin                             Login as dealer
  Run Scenario A steps                       Run Scenario C steps
  @After: quit browser #1 + reset            @After: quit browser #3 + reset

Scenario B → Thread 2                      Scenario D → Thread 4
  ConfigManager ThreadLocal                  ConfigManager ThreadLocal
    env  = sit                                 env  = sit
    role = admin                               role = dealer
  DriverFactory ThreadLocal                  DriverFactory ThreadLocal
    WebDriver = Chrome window #2               WebDriver = Chrome window #4
  Login as admin                             Login as dealer
  Run Scenario B steps                       Run Scenario D steps
  @After: quit browser #2 + reset            @After: quit browser #4 + reset
```

Each scenario is **fully independent**: its own browser, its own login, its own config.
`@After` quits the browser and resets config after every scenario so threads are clean for reuse.

### ⚠️ Parallel Execution and Single Session Policy

> **If the application allows only one active session per user account, parallel mode will cause test failures.**

Each parallel thread logs in with the same test credentials. If the application invalidates the previous session on a
new login:

```
Thread 1 → login as admin → session S1
Thread 2 → login as admin → server kills S1, creates S2
Thread 1 → next step      → session expired ❌  (kicked out mid-scenario)
```

| Situation                                      | Safe choice                                                             |
|------------------------------------------------|-------------------------------------------------------------------------|
| Single session per user                        | Sequential mode — `data-provider-thread-count="1"` + `parallel=false`   |
| Single session per user, multiple roles        | Parallel across `<test>` blocks — each block uses a different role/user |
| Dedicated test accounts provisioned per thread | Full parallel — each thread has its own credentials                     |

**Sequential mode is the safe default** for single-session applications and is fully supported by this framework with no
code changes.

### How to Enable Parallel in This Framework

In `testng.xml`:

1. Set `parallel="tests"`
2. Set `thread-count="2"` (or more) — controls how many `<test>` blocks run simultaneously
3. Add a second `<test>` block with different parameters (role, tags, environment)

`data-provider-thread-count` on `<suite>` controls how many scenarios within each block run in parallel.

Each scenario = one thread = one browser = one login session = fully independent.

### Sequential Mode — one browser for all scenarios

`@DataProvider(parallel=true)` in the runner does **not** force parallel execution — it means "capable of parallel". The
actual concurrency depends entirely on `data-provider-thread-count`:

```
data-provider-thread-count="4"  →  up to 4 threads  →  4 browsers simultaneously
data-provider-thread-count="1"  →  1 thread only     →  all scenarios on same thread
```

With `data-provider-thread-count="1"` and `<parameter name="parallel" value="false"/>`:

```java
// All scenarios run on Thread 1
// ThreadLocal<WebDriver> holds the same browser for all of them

// @Before(order=2): isDriverValid() = true  → skip (browser already open)
// @Before(order=3): isUserLoggedIn() = true → skip (already logged in)
// @After:           parallel=false          → browser stays open, config stays loaded
// @AfterClass:      quitAllDrivers()        → browser closed at the end
```

No code changes needed — the runner, Hooks, DriverFactory, and ConfigManager all adapt automatically based on
`data-provider-thread-count` and the `parallel` parameter.

---

## 7. Page Object Model (POM)

A design pattern that separates **where elements are** (Page classes) from **what the test does** (Step classes).

```
Without POM:                         With POM:
─────────────                        ──────────
Step class does everything:          Step class:
  driver.findElement(By.id("user"))    loginPage.enterUsername("admin");
  .sendKeys("admin");
  driver.findElement(By.id("pass"))  LoginPage class:
  .sendKeys("pass");                   void enterUsername(String user) {
  driver.findElement(By.id("btn"))       selenium.type(usernameField, user);
  .click();                           }
```

**In this framework:** each Page class receives a `WebDriver` via its constructor. There is no shared BasePage — this
keeps pages simple and thread-safe.

**Benefits:**

- If a locator changes, fix it in one place (the Page class), not in every test
- Tests are more readable
- Page methods are reusable across multiple scenarios

---

## 8. Soft Assertions

Normal assertions stop the test immediately on failure. Soft assertions **collect** all failures and report them at the
end.

```java
public class AssertionExample {
    public void checkValues(String actual, String expected) {
        // Normal assertion — test stops here if it fails
        Assert.assertEquals(actual, expected);

        // Soft assertion — test continues, failure is collected
        SoftAssertionUtil.assertEquals(actual, expected, "Values should match");
        // ... more steps run even if above failed ...
        SoftAssertionUtil.assertAll(); // report all collected failures at end
    }
}
```

**Why useful:** You can see ALL failures in one run instead of fixing one at a time.

---

## 9. Encryption (SecretManager)

Passwords must not be stored in plain text. This framework uses AES encryption.

```
Plain text:   myPassword123
Encrypted:    ENC(abc123xyz...)     ← stored in properties file
Decrypted:    myPassword123         ← SecretManager.decrypt() called at runtime
```

The decryption key is passed via:

- Environment variable `SECRETS_KEY`
- Or `-Dsecrets.key=MyKey` on the mvn command

---

## Summary

| Technology            | Role                                                                    |
|-----------------------|-------------------------------------------------------------------------|
| **Java**              | Language — logic, page objects, step definitions                        |
| **Maven**             | Build tool — dependencies, compile, run tests, generate reports         |
| **Cucumber**          | BDD — `.feature` files, step definitions, hooks                         |
| **TestNG**            | Test runner — parallel execution, suite configuration                   |
| **Selenium**          | Browser automation — find elements, click, type, etc.                   |
| **ThreadLocal**       | Thread safety — each parallel thread gets isolated config + WebDriver   |
| **Page Object Model** | Design pattern — separates locators from test logic, no shared BasePage |
| **Soft Assertions**   | Collect all failures instead of stopping at first                       |
