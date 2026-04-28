# Quick Start

## Run Tests

Always use `mvn clean verify` — this runs tests **and** generates the HTML report.

```powershell
# Simplest — uses testng.xml for all settings
mvn clean verify

# Override all parameters from CLI (backtick ` = PowerShell line continuation)
mvn clean verify `
  -Dtest=UICucumberTestRunner `
  -Denvironment=sit `
  -Dbrowser=chrome `
  -Dheadless=false `
  -Drole=admin `
  '-Dcucumber.filter.tags=@Sanity' `
  -Dparallel=true `
  '-Dparallel.threads=4'
```

> **PowerShell:** single-quote any `-D` flag containing `@` or `.`
> `'-Dcucumber.filter.tags=@Sanity'`  `'-Dparallel.threads=4'`

---

## Two Execution Modes

> `@DataProvider(parallel=true)` in the runner means **"capable of parallel"** — not forced.
> Actual concurrency is controlled entirely by `data-provider-thread-count` in testng.xml.

### Sequential — one browser shared across all scenarios

Edit `testng.xml`:
```xml
<suite name="IOMS Automation Suite" parallel="tests"
       thread-count="1" data-provider-thread-count="1">
    <test name="Admin Sanity Tests">
        ...
        <parameter name="parallel" value="false"/>
        ...
    </test>
</suite>
```

```powershell
mvn clean verify                  # use testng.xml defaults
mvn clean verify -Dparallel=false # override from CLI
```

What happens:
```
data-provider-thread-count="1"  → 1 thread → all scenarios share the same ThreadLocal
parallel=false                  → @After keeps browser open between scenarios

Scenario A → Thread 1 → browser opens, login
Scenario B → Thread 1 → browser reused, already logged in  ✅
Scenario C → Thread 1 → browser reused, already logged in  ✅
@AfterClass → browser closed
```

### Parallel — each scenario gets its own browser

Edit `testng.xml`:
```xml
<suite name="IOMS Automation Suite" parallel="tests"
       thread-count="1" data-provider-thread-count="4">
    <test name="Admin Sanity Tests">
        ...
        <parameter name="parallel" value="true"/>
        ...
    </test>
</suite>
```

```powershell
mvn clean verify                                         # use testng.xml defaults
mvn clean verify -Dparallel=true '-Dparallel.threads=4' # override from CLI
```

What happens:
```
data-provider-thread-count="4"  → 4 threads → each has its own ThreadLocal
parallel=true                   → @After quits browser + resets config after each scenario

Scenario A → Thread 1 → own browser, own login → @After: quit
Scenario B → Thread 2 → own browser, own login → @After: quit   (all simultaneously)
Scenario C → Thread 3 → own browser, own login → @After: quit
```

---

## 🚫 Never Touch the Runner

> **`UICucumberTestRunner.java` is infrastructure — treat it as read-only.**

The runner (`src/test/java/com/ioms/runners/UICucumberTestRunner.java`) is a
**one-time wiring class**. It connects TestNG ↔ Cucumber and enables the hybrid
parallel model. Everything you need to change day-to-day is already exposed as
external parameters — **you never need to open this file**.

### What the runner does internally (for reference only)

```
@CucumberOptions(features, glue, plugin)   ← fixed wiring, never changes
@DataProvider(parallel = true)             ← "capable of parallel"; actual threads
                                             come from data-provider-thread-count in testng.xml
setUpClass()                               ← injects the per-block tag from testng.xml
                                             BEFORE Cucumber builds its runner;
                                             CLI -Dcucumber.filter.tags always wins
@AfterClass  afterClass()                  ← safety net: quits any leftover browsers
```

### Where to make changes instead

| You want to change…           | Edit this, NOT the runner                          |
|-------------------------------|----------------------------------------------------|
| Tags / scenarios to run       | `testng.xml` → `<parameter name="tags" …>`  **or** CLI `-Dcucumber.filter.tags=@Tag` |
| Environment (sit / uat)       | `testng.xml` → `<parameter name="environment" …>` **or** CLI `-Denvironment=uat`     |
| Browser / headless            | `testng.xml` → `<parameter name="browser" …>`     **or** CLI `-Dbrowser=chrome`      |
| Role (admin / dealer / …)     | `testng.xml` → `<parameter name="role" …>`        **or** CLI `-Drole=dealer`         |
| Sequential vs parallel        | `testng.xml` → `data-provider-thread-count` + `<parameter name="parallel" …>` **or** CLI `-Dparallel=true '-Dparallel.threads=4'` |
| Add a second test block       | `testng.xml` → copy-paste a `<test>` block with its own `<parameter>` set           |

### Correct mental model

```
testng.xml   ←── the only config file you ever edit
     │
     └──► UICucumberTestRunner  ←── never touch; reads params injected by testng.xml/CLI
               │
               └──► Cucumber reads cucumber.filter.tags, features, glue
```

> **Rule of thumb:** if a change can be expressed as a `<parameter>` in `testng.xml`
> or a `-D` flag on the CLI, it belongs there — not in the runner.

---

## ⚠️ Parallel Mode & Single Session Policy

> **If the application enforces one active session per user account, parallel mode will break your tests.**

When two threads log in with the same credentials simultaneously:
```
Thread 1 → logs in as admin → session S1 created
Thread 2 → logs in as admin → server kills S1, creates S2
Thread 1 → next step runs  → "session expired" / redirected to login ❌
```

### What to do

| Your situation | Recommended mode |
|---|---|
| App allows only 1 active session per user | **Sequential** — `data-provider-thread-count="1"` + `parallel=false` |
| App allows 1 session per user, but you have multiple roles | **Parallel across blocks, sequential within** — each `<test>` block uses a different `role` |
| Dedicated test accounts per thread (`admin_t1`, `admin_t2` …) | **Full parallel** — safe, each thread has its own account |

The sequential mode built into this framework is the correct default for single-session applications.
Each scenario reuses the same browser and login — no competing sessions, no flaky failures.

---

## Key Parameters

| Where                    | Parameter                          | Effect                                   |
|--------------------------|------------------------------------|------------------------------------------|
| testng.xml `<suite>`     | `data-provider-thread-count`       | Scenarios per block in parallel          |
| testng.xml `<suite>`     | `thread-count`                     | `<test>` blocks in parallel              |
| testng.xml `<parameter>` | `parallel=true/false`              | Fresh browser per scenario vs shared     |
| testng.xml `<parameter>` | `tags`                             | Cucumber tag filter for this block       |
| testng.xml `<parameter>` | `environment`                      | `sit` / `uat`                            |
| testng.xml `<parameter>` | `role`                             | Which user logs in                       |
| CLI `-D`                 | `parallel.threads`                 | Override `data-provider-thread-count`    |
| CLI `-D`                 | `parallel`                         | Override `parallel` parameter (CLI wins) |
| CLI `-D`                 | `cucumber.filter.tags`             | Override tag filter (CLI wins)           |
| CLI `-D`                 | `environment` / `browser` / `role` | Override per run                         |

---

## Reports

After `mvn clean verify`:

| Output      | Path                                                  |
|-------------|-------------------------------------------------------|
| HTML report | `target/cucumber-html-reports/overview-features.html` |
| Screenshots | `target/screenshots/`                                 |
| Raw JSON    | `target/cucumber-reports/`                            |

---

## Common Issues

| Error                                  | Fix                                                         |
|----------------------------------------|-------------------------------------------------------------|
| `Unknown lifecycle phase ".threads=2"` | Use single quotes: `'-Dparallel.threads=2'`                 |
| `No scenarios found`                   | Check tag in `.feature` file matches `cucumber.filter.tags` |
| `Report missing`                       | Use `mvn clean verify`, not `mvn test`                      |
| `Missing base.url`                     | Check `src/test/resources/config/{env}.properties`          |

