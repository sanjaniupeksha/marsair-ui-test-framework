# Execution Flow — Class & Method Call Order

Complete call chain from `mvn clean verify` to the first scenario step executing.

---

## Phase 1 — Maven Startup

```
mvn clean verify
  │
  └─► pom.xml — maven-surefire-plugin reads configuration
        │   suiteXmlFile → testng.xml
        │   systemPropertyVariables → passes -D flags to JVM
        │
        └─► TestNG Engine starts
              reads testng.xml → finds <test> blocks and <class> entries
```

---

## Phase 2 — JVM Class Loading (happens ONCE, before any test)

```
JVM loads ConfigManager class for the first time
  │
  └─► ConfigManager  [static block — runs exactly once]
        │
        ├─► System.getProperty("environment")
        │     → if set: use it as baseEnv
        │     → if not: baseEnv = "sit"
        │
        └─► ConfigManager.loadPropertiesForEnv(baseEnv, defaultProperties)
                │
                ├─► ClassLoader.getResourceAsStream("config/sit.properties")
                │     → loads base.url, webdriver.wait, webdriver.globalWait ...
                │     → stored in static defaultProperties (shared, read-only)
                │
                └─► ClassLoader.getResourceAsStream("config/passwords_sit.properties")
                      → loads admin.username, admin.password, admin.role ...
                      → stored in static defaultProperties (shared, read-only)
```

> `defaultProperties` is the static safety-net. Thread-specific overrides are stored
> in `threadProperties` (ThreadLocal) later. `getProperty()` checks thread first, then falls back here.

---

## Phase 3 — Runner Initialisation (once per `<test>` block)

```
TestNG creates instance of UICucumberTestRunner
  │
  └─► UICucumberTestRunner.setUpClass(ITestContext context)
        [@BeforeClass(alwaysRun=true) — runs before any scenario in this block]
        │
        ├─► Check System.getProperty("cucumber.filter.tags")
        │     → if CLI -Dcucumber.filter.tags already set: skip (CLI wins)
        │     → if not set:
        │           context.getCurrentXmlTest().getParameter("tags")
        │           → reads <parameter name="tags" value="@Sanity"/> from testng.xml
        │           → System.setProperty("cucumber.filter.tags", "@Sanity")
        │
        └─► super.setUpClass(context)          [AbstractTestNGCucumberTests]
              │
              └─► Cucumber Runtime created HERE
                    │
                    ├─► Scans src/test/resources/features/ui/*.feature
                    ├─► Applies cucumber.filter.tags filter → keeps only @Sanity scenarios
                    └─► Loads step definitions from glue = "com.st"
                          → scans com.st.steps.web.*
                          → scans com.st.hooks.Hooks
```

---

## Phase 4 — Scenario Discovery

```
TestNG calls UICucumberTestRunner.scenarios()
  [@DataProvider(parallel=true)]
  │
  └─► super.scenarios()           [AbstractTestNGCucumberTests]
        │
        └─► returns Object[][]
              row[0] = Scenario: "Verify Broadcast Messages page is loading"
              row[1] = Scenario: "Verify creation of a new broadcast message"
              ...
              (one row per matched scenario)

TestNG now has a list of scenarios to run.
data-provider-thread-count controls how many run simultaneously.
```

---

## Phase 5 — Per Scenario Execution (repeated for EVERY scenario)

Each scenario runs through this exact sequence on its own thread.

### 5a — Hooks @Before(order=0) · `initializeThreadConfiguration`

```
Hooks.initializeThreadConfiguration()
  │
  └─► ConfigManager.initializeForCurrentThread()
        │
        ├─► threadInitialized.get() == true? → return (already done, skip)
        │
        ├─► resolve("environment", baseEnv)
        │     └─► getXmlParameter("environment")   → testng.xml <parameter>
        │         System.getProperty("environment") → -D flag
        │         fallback                          → baseEnv ("sit")
        │
        ├─► resolve("browser", "chrome")            → same 3-step resolution
        ├─► resolve("headless", "false")            → same 3-step resolution
        │
        ├─► resolve("role", "auto")
        │     └─► resolveLoginRole(resolved)
        │           → if explicit role returned: use it (e.g. "admin")
        │           → if "auto": check -Droles pool, round-robin assign
        │           → fallback: DEFAULT_LOGIN_ROLE ("admin")
        │
        ├─► if env != baseEnv:
        │     loadPropertiesForEnv(env, props)  → load different env's properties
        │   else:
        │     props stays empty (getProperty() falls back to defaultProperties)
        │
        ├─► threadProperties.set(props)    ┐
        │   threadEnv.set(env)             │  stored in ThreadLocal
        │   threadBrowser.set(browser)     │  each thread has its own copy
        │   threadHeadless.set(headless)   │  invisible to other threads
        │   threadLoginRole.set(role)      │
        │   threadInitialized.set(true)    ┘
        │
        └─► logger.info("[Thread-X] env=sit browser=chrome headless=false role=admin")
```

### 5b — Hooks @Before(order=1) · `beforeScenario`

```
Hooks.beforeScenario()
  │
  ├─► SoftAssertionUtil.clearErrors()
  │     → ThreadLocal<List<AssertionError>> cleared for this thread
  │
  └─► logger.info("=== Scenario starting | env=sit url=https://... browser=chrome ===")
        ConfigManager.getEnv()      → threadEnv.get()
        ConfigManager.getBaseUrl()  → threadProperties.get("base.url") or defaultProperties
        ConfigManager.getBrowser()  → threadBrowser.get()
        ConfigManager.isHeadless()  → Boolean.TRUE.equals(threadHeadless.get())
        ConfigManager.getLoginRole()→ threadLoginRole.get()
```

### 5c — Hooks @Before(order=2) · `initializeDriver`

```
Hooks.initializeDriver()
  │
  ├─► DriverFactory.isDriverValid()
  │     → driverThreadLocal.get()     → checks if driver exists for this thread
  │     → driver.getWindowHandle()    → checks if browser window is still open
  │     → true?  → return (reuse browser — sequential mode)
  │     → false? → continue
  │
  ├─► DriverFactory.isUserLoggedIn()
  │     → isDriverValid() = false AND isLoggedIn.get() = true
  │     → means browser crashed → clearLoginStatus() → isLoggedIn.set(false)
  │
  └─► DriverFactory.setDriver(ConfigManager.getBrowser())
        │
        ├─► ConfigManager.isHeadless()
        │
        ├─► [chrome]
        │     ChromeOptions created
        │       --disable-gpu
        │       notifications allowed via prefs (no popup during tests)
        │       --headless=new  (if headless=true)
        │     WebDriverManager.chromedriver().cachePath("drivers").setup()
        │       → downloads / locates correct chromedriver binary
        │     new ChromeDriver(options)
        │       → browser window opens
        │     driverThreadLocal.set(driver)         → stored for THIS thread
        │     allDrivers.put(threadId, driver)      → tracked for @AfterClass cleanup
        │
        └─► [firefox] — same pattern with FirefoxOptions
```

### 5d — Hooks @Before(order=3) · `performLogin`

```
Hooks.performLogin()
  │
  ├─► DriverFactory.isUserLoggedIn()
  │     → true?  → return (already logged in — sequential mode, skip re-login)
  │     → false? → continue
  │
  ├─► DriverFactory.getDriver()
  │     → driverThreadLocal.get()   → this thread's ChromeDriver instance
  │
  ├─► ConfigManager.getLoginRole()     → "admin"
  ├─► ConfigManager.getLoginUsername() → getCredential("admin", "username")
  │     → getPropertyDecrypted("admin.username")
  │         getProperty("admin.username")  → threadProperties or defaultProperties
  │         SecretManager.decrypt("ENC(...)") → plain text username
  │
  ├─► ConfigManager.getLoginPassword() → same decrypt flow for password
  │
  ├─► driver.get(ConfigManager.getBaseUrl())   → browser navigates to app URL
  ├─► driver.manage().window().maximize()
  │
  ├─► new LoginPage(driver)
  │     LoginPage.verifyHomePageTitleContains("IOMS")
  │       → WebDriverWait → driver.getTitle().contains("IOMS")
  │     LoginPage.verifyLoginWithWogButtonVisible()
  │       → WebDriverWait → button visible
  │     LoginPage.clickLoginWithWog()
  │       → SeleniumUtils.clickElement(wogButton)
  │     LoginPage.loginWithCredentials(username, password)
  │       → type username → type password → click login
  │
  └─► DriverFactory.markUserAsLoggedIn()
        → isLoggedIn.set(true)    → stored in ThreadLocal for this thread
```

---

## Phase 6 — First Scenario Step Executes ✅

```
Cucumber matches feature step text → finds @Given/@When/@Then annotation in step class

Example:
  Feature step:  "Given user navigates to BroadcastMessages screen..."
                           │
                           ▼
  BroadcastMessagesSteps.userNavigatesToBroadcastMessagesAndClickCreate()
    │
    ├─► initializePage()
    │     DriverFactory.getDriver() → driverThreadLocal.get() → this thread's browser
    │     new BroadcastMessagesPage(driver)
    │
    └─► broadcastMessagesPage.navigateToBroadcastMessages()
          → SeleniumUtils.clickElement(sidebarLink)
               → WebDriverWait → element visible → click
```

---

## Phase 7 — @After (scenario teardown)

```
Hooks.afterScenario(scenario)
  │
  ├─► scenario.isFailed()?
  │     YES → logger.error + ScreenshotUtil.captureFailedScreenshot()
  │             → DriverFactory.getDriver().getScreenshotAs(OutputType.BYTES)
  │             → saved to target/screenshots/FAILED_<name>_<timestamp>.png
  │
  │     NO  → SoftAssertionUtil.assertAll()
  │             → if collected errors exist → captureScreenshot → throw AssertionError
  │           → ScreenshotUtil.capturePassedScreenshot()
  │
  └─► finally block (always runs):
        SoftAssertionUtil.clearErrors()
        │
        ├─► isParallelMode() = true?
        │     DriverFactory.quitCurrentThreadDriver()
        │       → driver.quit()           → browser closed
        │       → driverThreadLocal.remove()
        │       → isLoggedIn.remove()
        │       → allDrivers.remove(threadId)
        │     ConfigManager.resetThreadConfig()
        │       → threadInitialized.set(false)
        │       → threadEnv/Browser/Headless/LoginRole/Properties.remove()
        │       (thread is now clean — ready for next scenario)
        │
        └─► isParallelMode() = false (sequential)?
              nothing removed — browser stays open, login stays active
              next scenario's @Before(order=2) sees isDriverValid()=true → skip
              next scenario's @Before(order=3) sees isUserLoggedIn()=true → skip
```

---

## Phase 8 — @AfterClass (once per `<test>` block, after all scenarios)

```
UICucumberTestRunner.afterClass()
  │
  └─► DriverFactory.quitAllDrivers()
        │
        ├─► iterates allDrivers (ConcurrentHashMap<threadId, WebDriver>)
        ├─► driver.quit() for each entry
        ├─► allDrivers.clear()
        ├─► driverThreadLocal.remove()
        └─► isLoggedIn.remove()
```

---

## Complete Summary (one-page view)

```
mvn clean verify
│
├─ [ONCE] ConfigManager static block
│           → loadPropertiesForEnv("sit") → defaultProperties
│
├─ [PER BLOCK] UICucumberTestRunner.setUpClass()
│                → set cucumber.filter.tags from XML or -D
│                → super.setUpClass() → Cucumber runtime + feature scan
│
├─ [PER BLOCK] UICucumberTestRunner.scenarios()
│                → returns matched scenario rows to TestNG DataProvider
│
└─ [PER SCENARIO, PER THREAD]
     │
     ├─ Hooks @Before(order=0)  initializeThreadConfiguration()
     │    └─ ConfigManager.initializeForCurrentThread()
     │         resolve env/browser/headless/role → ThreadLocal
     │         load properties into threadProperties
     │
     ├─ Hooks @Before(order=1)  beforeScenario()
     │    └─ clearErrors + log effective config
     │
     ├─ Hooks @Before(order=2)  initializeDriver()
     │    └─ DriverFactory.setDriver(browser)
     │         WebDriverManager → chromedriver binary
     │         new ChromeDriver(options) → browser opens
     │         driverThreadLocal.set(driver)
     │
     ├─ Hooks @Before(order=3)  performLogin()
     │    └─ LoginPage(driver)
     │         driver.get(baseUrl)
     │         verifyTitle → verifyButton → clickWog
     │         loginWithCredentials(username, password)
     │         DriverFactory.markUserAsLoggedIn()
     │
     ├─ ✅ SCENARIO STEPS EXECUTE
     │    StepClass → Page.method() → SeleniumUtils → WebDriver
     │
     └─ Hooks @After  afterScenario()
          screenshot (pass or fail)
          SoftAssertionUtil.assertAll()
          parallel=true  → quitCurrentThreadDriver() + resetThreadConfig()
          parallel=false → browser stays open for next scenario
     │
     └─ [PER BLOCK AFTER ALL SCENARIOS]
          UICucumberTestRunner.afterClass()
            → DriverFactory.quitAllDrivers() → all browsers closed
```

