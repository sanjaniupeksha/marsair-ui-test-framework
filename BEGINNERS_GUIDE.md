# Beginner's Guide

This guide explains framework concepts and execution flow.

## Read Order
1. `QUICK_START.md` if you just want to run tests immediately.
2. `JAVA_CONCEPTS_GUIDE.md` if you are new to Java, Maven, Cucumber, TestNG or threading concepts.
3. `README.md` for full run commands, parameters and config reference.
4. This file for architecture and framework understanding.

## Core Concepts

### Cucumber + BDD
- Features are written in business-readable steps.
- Step definitions map those steps to Java methods.

### Page Object Model
- Page classes keep locators and page actions.
- Step classes should call page methods, not direct locators.

### Thread-Safe Execution
- `ConfigManager` stores per-thread values with `ThreadLocal`.
- Each thread can have separate `environment`, `browser`, `headless`, and `role`.
- Config is reset after every scenario (in `@After`) so threads pick up fresh parameters for the next scenario — this is required for parallel scenario execution.

### One Browser Per Scenario (Parallel Mode)
- Each scenario starts with a fresh browser and a fresh login.
- The `@After` hook quits the browser and resets config after every scenario.
- This ensures scenarios are fully independent — no shared state between them.
- Required for safe parallel execution: threads are reused by TestNG's DataProvider and must be clean before each new scenario.

### One Browser For All Scenarios (Sequential Mode)
- Set `data-provider-thread-count="1"` in testng.xml → all scenarios run on **one thread**.
- Set `<parameter name="parallel" value="false"/>` → `@After` keeps the browser open (no quit, no reset).
- Because all scenarios share the same thread, they share the same `ThreadLocal` — same browser, same login session.
- `@Before(order=2)` sees `isDriverValid()=true` → skips creating a new browser.
- `@Before(order=3)` sees `isUserLoggedIn()=true` → skips login.
- The runner's `@DataProvider(parallel=true)` annotation does **not** force parallel — it means "capable of parallel". The actual concurrency is entirely controlled by `data-provider-thread-count`. With count=1 it is sequential.

```
data-provider-thread-count="1"  →  one thread  →  ThreadLocal shared
parallel=false                  →  @After keeps browser open

Scenario A → Thread 1 → browser opens, login
Scenario B → Thread 1 → browser reused, already logged in  ✅
Scenario C → Thread 1 → browser reused, already logged in  ✅
@AfterClass → quitAllDrivers() → browser closed
```

### Tag Filtering
- Tags are **not hardcoded** in the runner.
- Pass `-Dcucumber.filter.tags="@Sanity"` via mvn, or set `<parameter name="tags" value="@Sanity"/>` in testng.xml.
- You can combine tags: `@Sanity and @Login`, `@Sanity or @Regression`.

### Soft Assertions
- Assertions are collected during scenario execution.
- Scenario is failed at the end if any collected assertion failed.

## Execution Modes

The framework supports three modes — all controlled from `testng.xml`, no code changes needed.

### Mode 1 — Sequential (one browser, all scenarios share it)

```
data-provider-thread-count="1"  +  parallel=false

Scenario A → Thread 1 → browser opens, login
Scenario B → Thread 1 → same browser, already logged in  ✅
Scenario C → Thread 1 → same browser, already logged in  ✅
@AfterClass → browser closed
```

### Mode 2 — Parallel (each scenario owns its browser)

```
data-provider-thread-count="4"  +  parallel=true

Scenario A → Thread 1 → own browser, own login
Scenario B → Thread 2 → own browser, own login
Scenario C → Thread 3 → own browser, own login
(run simultaneously, each @After quits its own browser)
```

### ⚠️ Parallel Mode Requires Independent User Sessions

> **If the application enforces one active session per user account, parallel mode will cause test failures.**

When multiple threads log in with the same credentials simultaneously, the application kills the first session when the second one is created. The first thread then fails mid-scenario with a session-expired error.

| Situation | Use |
|---|---|
| 1 active session per user | **Sequential** (`data-provider-thread-count="1"` + `parallel=false`) |
| 1 session per user, multiple roles available | **Parallel across blocks** — each `<test>` block with a different `role` |
| Dedicated test accounts per thread | **Full parallel** — each thread authenticates with its own account |

Sequential mode (the default in this framework) is the correct and safe choice for single-session applications.

### Mode 3 — Hybrid (parallel blocks + parallel scenarios within each block)

```
thread-count="2"  +  data-provider-thread-count="4"  +  parallel=true

  Admin Block (Thread Group A)       Dealer Block (Thread Group B)
  tags=@Sanity, role=admin           tags=@Regression, role=dealer
        │                                      │
        ├── Scenario A → Thread 1              ├── Scenario C → Thread 3
        └── Scenario B → Thread 2              └── Scenario D → Thread 4
            (own browser per scenario)             (own browser per scenario)
```

- Each `<test>` block → its own Cucumber runner instance → its own tag filter
- `data-provider-thread-count` controls how many scenarios run in parallel within each block

## End-to-End Flow

```text
mvn clean verify ...
  -> Surefire starts TestNG with testng.xml
  When you run mvn clean verify, Maven's Surefire plugin reads testng.xml and hands it to TestNG.
  -> For each <test> block, TestNG creates a UICucumberTestRunner instance and calls setUpClass():
       our override sets cucumber.filter.tags from testng.xml <parameter name="tags">
         (skipped if -Dcucumber.filter.tags already set via CLI — CLI wins)
       super.setUpClass() creates the Cucumber runner — reads tag filter right now
  -> Cucumber runner loads features filtered by tag (per block)
  -> @DataProvider scenarios() returns matched scenarios — each dispatched to its own thread
  -> For each scenario, in its own thread:
       @Before(order=0): reset-safe config init (env/browser/headless/role from XML or -D)
       @Before(order=1): log effective config
       @Before(order=2): create new WebDriver (browser window)
       @Before(order=3): perform role-based login
       -> scenario steps execute
       @After: soft assert check + screenshot + quit browser + reset config
  -> verify phase: Masterthought report generation
```

> **Config resolution order per thread (from Hooks @Before(order=0)):**
> - `environment`, `browser`, `headless`, `role`: testng.xml `<parameter>` → `-D` flag → default
> - `tags`: `-D` flag → testng.xml `<parameter>` *(CLI wins for tags)*
>
> | Scenario | How tags are set |
> |---|---|
> | `mvn clean verify '-Dcucumber.filter.tags=@Sanity'` | CLI flag, Cucumber reads it directly |
> | `mvn clean verify` (testng.xml has `tags` param) | setUpClass override sets it before Cucumber runner is created |
> | Both set | CLI wins (system property already present, override skips) |

## Method Flow — Start to First Scenario Step

```
Two ways to start:

──────────────────────────────────────────────────────────────────
PATH A: Full mvn command (testng.xml is bypassed)
──────────────────────────────────────────────────────────────────
mvn clean verify
  -Dtest=UICucumberTestRunner
  -Denvironment=uat
  -Dbrowser=chrome
  -Dheadless=true
  -Drole=user1
  '-Dcucumber.filter.tags=@Sanity'
│
│   Surefire reads -Dtest=UICucumberTestRunner
│   → runs that class directly, testng.xml NOT used
│   → all config comes from -D flags above
│
└─► UICucumberTestRunner
    │
    ├─► setUpClass() override
    │       cucumber.filter.tags already set via -D → override skips tag setting
    │       super.setUpClass() creates Cucumber runner with @Sanity already in system props
    │
    └─► Cucumber uses -Dcucumber.filter.tags="@Sanity" directly

──────────────────────────────────────────────────────────────────
PATH B: mvn clean verify only (testng.xml is used)
──────────────────────────────────────────────────────────────────
mvn clean verify
│
│   Surefire reads testng.xml
│   → parameters (environment, browser, role, tags) come from XML
│
└─► UICucumberTestRunner
    │
    ├─► setUpClass() override
    │       reads testng.xml <parameter name="tags" value="@Sanity"/>
    │       sets System.setProperty("cucumber.filter.tags", "@Sanity")
    │       calls super.setUpClass() — Cucumber runner created with @Sanity filter
    │
    └─► Cucumber uses cucumber.filter.tags="@Sanity"

══════════════════════════════════════════════════════════════════
Both paths continue the same way from here:
══════════════════════════════════════════════════════════════════

├─► Cucumber scans features/ui/*.feature — filters by tag
│
└─► For each matched scenario — TestNG dispatches to its own thread via DataProvider
    │
    ├─► Hooks @Before(order=0): initializeThreadConfiguration()
    │   └─► ConfigManager.initializeForCurrentThread()
    │           runs once per scenario (config was reset by previous scenario's @After)
    │           PATH A: reads from -D flags
    │           PATH B: reads from testng.xml <parameter> first, then -D
    │           loads: config/{env}.properties
    │                  config/passwords_{env}.properties → ThreadLocal
    │
    ├─► Hooks @Before(order=1): beforeScenario()
    │       clears soft assertion errors, logs effective config
    │
    ├─► Hooks @Before(order=2): initializeDriver()
    │   └─► DriverFactory.setDriver(browser)
    │           WebDriverManager sets up driver binary
    │           creates ChromeDriver / FirefoxDriver
    │           stores in ThreadLocal<WebDriver>
    │
    ├─► Hooks @Before(order=3): performLogin()
    │   │   ConfigManager.getLoginUsername/Password() → decrypt via SecretManager
    │   └─► LoginPage(driver)
    │           driver.get(baseUrl)
    │           verifyHomePageTitleContains("IOMS")
    │           clickLoginWithWog()
    │           loginWithCredentials(username, password)
    │           DriverFactory.markUserAsLoggedIn()
    │
    ├─► ✅ Scenario steps execute
    │
    └─► Hooks @After: afterScenario()
            if failed  → log error + capture screenshot
            if passed  → validate soft assertions + capture screenshot
            always (finally):
              SoftAssertionUtil.clearErrors()
              DriverFactory.quitCurrentThreadDriver()  → closes this thread's browser
              ConfigManager.resetThreadConfig()        → marks thread as uninitialized
                                                         → next scenario re-reads XML params
```

## Important Code Locations
- `src/test/java/com/ioms/core/ConfigManager.java`
- `src/test/java/com/ioms/core/DriverFactory.java`
- `src/test/java/com/ioms/hooks/Hooks.java`
- `src/test/java/com/ioms/pages/ui/`
- `src/test/java/com/ioms/steps/ui/`
- `src/test/java/com/ioms/runners/UICucumberTestRunner.java`
- `testng.xml`

## New Joiner Checklist
- Open one `.feature` file and its mapped step definitions.
- Trace one step into a page method and locator usage.
- Run one UI command from `README.md`.
- Check generated outputs in `target/`:
  - `target/cucumber-html-reports/`
  - `target/screenshots/`
  - `target/surefire-reports/`

## FAQs

### Which command should I use?
Use `mvn clean verify` so reports are generated.

### How do I run only @Sanity tests?
See `README.md` for the full command reference. On PowerShell use single quotes:
```powershell
mvn clean verify -Dtest=UICucumberTestRunner -Denvironment=sit -Dbrowser=chrome -Dheadless=false -Drole=admin '-Dcucumber.filter.tags=@Sanity'
```

### How do I run via testng.xml?
Set `<parameter name="tags" value="@Sanity"/>` (and other params) in `testng.xml`, then run `mvn clean verify`.

### How do I run as another user?
Pass `-Drole=user1` (or `admin`, `user2`) and keep matching keys in `passwords_{env}.properties`.

### Why does each scenario open a new browser?
Because `@After` quits the browser and resets config after every scenario. This ensures full scenario independence — required for safe parallel execution where TestNG reuses threads across scenarios.

### Why do parallel threads stay isolated?
Because both config and WebDriver are stored in `ThreadLocal` — each thread gets its own independent values. Config is reset between scenarios so threads never carry state from one scenario to the next.

### How do I run two tag sets in parallel?
Uncomment the second `<test>` block in `testng.xml` and set its `tags` and `role` parameters. Both blocks run simultaneously, each with their own scenarios running in parallel within the block.

### How do I tag a scenario?
Add `@TagName` above the `Scenario:` or `Feature:` line in the `.feature` file.
