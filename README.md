# IOMS Automation Framework

Java + Maven automation using Cucumber, Selenium, TestNG and RestAssured.

## Tech Stack
- Java 11, Maven
- Cucumber + TestNG, Selenium WebDriver 4
- RestAssured, WebDriverManager, Log4j2 + SLF4J

---

## Run Commands

Use `mvn clean verify` — runs tests **and** generates the Masterthought report.

```powershell
# Sanity tests - SIT, admin
mvn clean verify -Dtest=UICucumberTestRunner -Denvironment=sit -Dbrowser=chrome -Dheadless=false -Drole=admin '-Dcucumber.filter.tags=@Sanity'

# Regression tests - SIT, admin
mvn clean verify -Dtest=UICucumberTestRunner -Denvironment=sit -Dbrowser=chrome -Dheadless=false -Drole=admin '-Dcucumber.filter.tags=@Regression'

# Sanity tests - UAT, user1, headless
mvn clean verify -Dtest=UICucumberTestRunner -Denvironment=uat -Dbrowser=chrome -Dheadless=true -Drole=user1 '-Dcucumber.filter.tags=@Sanity'

# Run via testng.xml (tags/role/env set inside the XML)
mvn clean verify

# API tests
mvn clean verify -Dtest=APICucumberTestRunner -Denvironment=sit
```

> **PowerShell note:** Use single quotes around `-Dcucumber.filter.tags=...` to prevent PowerShell treating `@` as a special character.
> On Linux/Mac bash, double quotes work fine: `-Dcucumber.filter.tags="@Sanity"`

## Parameters

| Parameter | Default | Values |
|---|---|---|
| `-Denvironment` | `sit` | `sit`, `uat` |
| `-Dbrowser` | `chrome` | `chrome`, `firefox` |
| `-Dheadless` | `false` | `true`, `false` |
| `-Drole` | `admin` | `admin`, `user1`, `user2`, `programmes_development` |
| `-Dcucumber.filter.tags` | none (run all) | `@Sanity`, `@Regression`, `@Sanity and @Login` |
| `-Dparallel.threads` | `1` | number of parallel scenarios per block |
| `-Dparallel` | `true` | `true` = fresh browser per scenario, `false` = shared browser |
| `-Dtest` | suite config | `UICucumberTestRunner`, `APICucumberTestRunner` |
| `-Dsecrets.key` | none | decryption key |

> **Config resolution order per thread:**
> - `environment`, `browser`, `headless`, `role`, `parallel`: `testng.xml <parameter>` → JVM `-D` flag → default
> - `tags` (cucumber.filter.tags): JVM `-D` flag → `testng.xml <parameter>` *(CLI wins for tags)*

---

## testng.xml

Use testng.xml when you want to set parameters without typing them on the command line, or to run multiple tag sets / roles in parallel (hybrid model).

### Sequential mode — one browser shared across all scenarios

```xml

<suite name="IOMS Automation Suite" parallel="tests" thread-count="1" data-provider-thread-count="1">
    <test name="Admin Sanity Tests">
        <parameter name="environment" value="sit"/>
        <parameter name="browser" value="chrome"/>
        <parameter name="headless" value="false"/>
        <parameter name="role" value="admin"/>
        <parameter name="tags" value="@Sanity"/>
        <parameter name="parallel" value="false"/>
        <classes>
            <class name="com.st.runners.UICucumberTestRunner"/>
        </classes>
    </test>
</suite>
```

### Parallel mode — each scenario gets its own browser

```xml

<suite name="IOMS Automation Suite" parallel="tests" thread-count="1" data-provider-thread-count="4">
    <test name="Admin Sanity Tests">
        <parameter name="environment" value="sit"/>
        <parameter name="browser" value="chrome"/>
        <parameter name="headless" value="false"/>
        <parameter name="role" value="admin"/>
        <parameter name="tags" value="@Sanity"/>
        <parameter name="parallel" value="true"/>
        <classes>
            <class name="com.st.runners.UICucumberTestRunner"/>
        </classes>
    </test>
</suite>
```

### Hybrid mode — multiple blocks running simultaneously, scenarios parallel within each

```xml
<suite name="IOMS Automation Suite" parallel="tests" thread-count="2" data-provider-thread-count="4">
    <test name="Admin Sanity Tests">
        <parameter name="role" value="admin"/>  <parameter name="tags" value="@Sanity"/>
        <parameter name="parallel" value="true"/>
        ...
    </test>
    <test name="Dealer Regression Tests">
        <parameter name="role" value="dealer"/>  <parameter name="tags" value="@Regression"/>
        <parameter name="parallel" value="true"/>
        ...
    </test>
</suite>
```

Override `data-provider-thread-count` from CLI without editing testng.xml:
```powershell
mvn clean verify '-Dparallel.threads=4'
```

> **⚠️ Single Session Policy Warning**
> If the application allows only one active session per user account, parallel mode will cause failures —
> the second login kills the first thread's session mid-scenario.
> Use **sequential mode** (`data-provider-thread-count="1"` + `parallel=false`) for single-session applications,
> or run parallel blocks with **different roles** so each block authenticates as a different user.

---

## Configuration Files

```text
src/test/resources/config/
├── sit.properties           # base.url, browser, wait timeouts
├── uat.properties
├── passwords_sit.properties # encrypted credentials per role
└── passwords_uat.properties
```

Credential key format in `passwords_{env}.properties`:

```properties
admin.username=ENC(...)
admin.password=ENC(...)
admin.role=IOMS Admin
user1.username=ENC(...)
user1.password=ENC(...)
user1.role=...
```

## Encryption

```powershell
# Generate an encrypted value
mvn exec:java -Dexec.mainClass="com.st.utils.SecretManager" -Dexec.args="MyPassword MySecretKey"

# Run with encryption key
mvn clean verify -Dtest=UICucumberTestRunner '-Dcucumber.filter.tags=@Sanity' -Dsecrets.key=MySecretKey
```

---

## Reporting and Outputs

| Output | Location |
|---|---|
| Masterthought HTML report | `target/cucumber-html-reports/` |
| Cucumber JSON | `target/cucumber-reports/UI-Cucumber.json` |
| Screenshots | `target/screenshots/` |
| Surefire reports | `target/surefire-reports/` |

---

## Troubleshooting

- `Missing required property 'base.url'` — check `src/test/resources/config/{env}.properties`
- `Wrong credentials` — check `-Drole` matches keys in `passwords_{env}.properties`
- `Report missing` — use `mvn clean verify`, not `mvn test`
- `No scenarios found` — check `-Dcucumber.filter.tags` matches tags used in `.feature` files
- `No WebDriver for this thread` — verify Hooks `@Before(order=2)` is running before steps
- `Scenarios running with wrong tag` — if using testng.xml with two `<test>` blocks, ensure each block has its own distinct `<parameter name="tags">` value
