# Automation Framework (Cucumber + Selenium + TestNG + RestAssured)

> 📌 **For quick commands and common issues, see [QUICK_START.md](QUICK_START.md)**

This is a comprehensive test automation framework supporting UI and API tests using:

- Java 11
- Maven
- Cucumber (for BDD)
- Selenium WebDriver 4 (UI)
- RestAssured + Apache HttpClient 5 (API)
- TestNG (test execution, parallelization)
- WebDriverManager (automatic driver binary management)
- Log4j2 (logging)
- SLF4J (logging facade)

## Quick Start

Run tests using Maven with environment and browser parameters:

```bash
# Default (SIT environment, Chrome, visible mode)
mvn test -Dtest=UICucumberTestRunner

# Full command with all parameters
mvn test -Dtest=UICucumberTestRunner -Denvironment=sit -Dbrowser=chrome -Dheadless=false

# API Tests (SIT environment)
mvn test -Dtest=APICucumberTestRunner -Denvironment=sit

# UAT environment
mvn test -Dtest=UICucumberTestRunner -Denvironment=uat -Dbrowser=firefox -Dheadless=true

# Headless mode
mvn test -Dtest=UICucumberTestRunner -Denvironment=sit -Dheadless=true
```

## Running UI tests (example)

Run only scenarios tagged with `@test` using the UI runner:

```powershell
mvn test -Dtest=UICucumberTestRunner -Denvironment=sit -Dbrowser=chrome -Dheadless=false
```

Notes:
- `-Denvironment` (or `-Denv`) chooses the environment properties file under `src/test/resources/config` (e.g., `sit`, `uat`). Defaults to `sit` if not provided.
- `-Dbrowser` supported values: `chrome`, `firefox`. You may see `chromemvn` in some logs — that's normalized to `chrome` by `DriverFactory`.
- `-Dheadless` can be `true` or `false`.

## Current Configuration Flow

When you run:
```bash
mvn test -Dtest=UICucumberTestRunner -Denvironment=sit -Dbrowser=chrome -Dheadless=false
```

The framework executes this flow:

```
User Command
    ↓
mvn test -Dtest=UICucumberTestRunner -Denvironment=sit -Dbrowser=chrome -Dheadless=false
    ↓
ConfigManager.java (static initializer)
    ├─ 1. Checks -Denvironment=sit property
    ├─ 2. If found → uses "sit"
    ├─ 3. If not found → checks -Denv property
    ├─ 4. If not found → defaults to "sit"
    ↓
Loads configuration files:
    ├─ src/test/resources/config/sit.properties
    └─ src/test/resources/config/passwords_sit.properties
    ↓
Hooks.java (beforeScenario)
    └─ Logs configuration info
    ↓
UISteps.java (i_open_the_application)
    ↓
DriverFactory.setDriver()
    ├─ Initializes WebDriver for browser: chrome
    ├─ Loads ConfigManager.BASE_URL
    ├─ Configures headless mode: false
    ├─ Creates ChromeDriver instance
    └─ Sets 30-second implicit wait
    ↓
Browser opens with URL
    └─ https://develop.obs-dev.pssobs.net/login
    ↓
Test Scenario Executes
    ├─ Given: I open the application ✓
    └─ Then: Verify page behavior
    ↓
Test Result: BUILD SUCCESS ✓
```

## Parameter Reference

| Parameter | Default | Values | Example |
|-----------|---------|--------|---------|
| `-Denvironment` | sit | sit, uat, reg, prod | `-Denvironment=uat` |
| `-Dbrowser` | chrome | chrome, firefox, edge | `-Dbrowser=firefox` |
| `-Dheadless` | false | true, false | `-Dheadless=true` |
| `-Dtest` | - | UICucumberTestRunner, APICucumberTestRunner | `-Dtest=UICucumberTestRunner` |

## Supported Environments

The framework comes pre-configured with these environments:

### SIT (System Integration Testing)
- **Base URL**: https://develop.obs-dev.pssobs.net/login
- **Config File**: `src/test/resources/config/sit.properties`
- **Credentials**: `src/test/resources/config/passwords_sit.properties`
- **Command**: `mvn test -Denvironment=sit`

### UAT (User Acceptance Testing)
- **Base URL**: https://uat.example.com
- **Config File**: `src/test/resources/config/uat.properties`
- **Credentials**: `src/test/resources/config/passwords_uat.properties`
- **Command**: `mvn test -Denvironment=uat`

## Supported Browsers

- `chrome` (default) - Google Chrome/Chromium
- `firefox` or `ff` - Mozilla Firefox
- `edge` or `msedge` - Microsoft Edge

## Common Commands

### UI Tests Examples

```bash
# SIT with Chrome (visible)
mvn test -Dtest=UICucumberTestRunner -Denvironment=sit -Dbrowser=chrome -Dheadless=false

# SIT with Firefox (headless)
mvn test -Dtest=UICucumberTestRunner -Denvironment=sit -Dbrowser=firefox -Dheadless=true

# UAT with Chrome (visible)
mvn test -Dtest=UICucumberTestRunner -Denvironment=uat -Dbrowser=chrome -Dheadless=false

# UAT with Edge (headless)
mvn test -Dtest=UICucumberTestRunner -Denvironment=uat -Dbrowser=edge -Dheadless=true
```

### API Tests Examples

```bash
# SIT API Tests
mvn test -Dtest=APICucumberTestRunner -Denvironment=sit

# UAT API Tests
mvn test -Dtest=APICucumberTestRunner -Denvironment=uat
```

## Environment Configuration Files

Each environment requires two configuration files:

### `{environment}.properties`
Contains application and test settings:
```properties
base.url=https://develop.obs-dev.pssobs.net/login
api.timeout=5000
browser=chrome
headless=false
remoteUrl=
webdriver.globalWait=30
webdriver.wait=30
wdm.cachePath=drivers
```

### `passwords_{environment}.properties`
Contains sensitive credentials (⚠️ DO NOT commit real credentials):
```properties
admin.username=admin
admin.password=password123
```

## Feature File Tags

Tests are filtered by the `@test` tag. Only scenarios with `@test` will execute:

```gherkin
@test
Scenario: Open home page and verify title
  Given I open the application
  Then the page title contains "Expected Title"
```

## Soft Assertions (Non-Blocking Assertions)

This framework uses **Soft Assertions** to allow all steps to execute even if some assertions fail. Instead of stopping on the first failure, the framework collects all assertion failures and reports them at the end of the scenario.

### How It Works

```
Step 1: Assertion fails → Logged but continues
Step 2: Assertion passes → Continues
Step 3: Assertion fails → Logged but continues
@After Hook: All assertions validated
    └─ If ANY failed → Scenario FAILS with full failure report
    └─ If ALL passed → Scenario PASSES
```

### Usage in Steps

Use `SoftAssertionUtil` instead of `Assert`:

```java
// ✅ CORRECT - Soft assertion
SoftAssertionUtil.assertEquals(actual, expected, "Message description");

// ❌ WRONG - Hard assertion (stops on first failure)
Assert.assertEquals(actual, expected);
```

### All Soft Assertion Methods

```java
SoftAssertionUtil.assertEquals(actual, expected, "description");
SoftAssertionUtil.assertTrue(condition, "description");
SoftAssertionUtil.assertFalse(condition, "description");
SoftAssertionUtil.assertNotNull(object, "description");
SoftAssertionUtil.assertNull(object, "description");
SoftAssertionUtil.assertContains(text, substring, "description");
```

### Failure Report Example

If multiple assertions fail, you'll see a complete report at the end:

```
=== SOFT ASSERTION FAILURES ===
Total Failures: 3

1. FAILED - Title verification. Expected: [Login] but got: [Home]
2. FAILED - Username field. Expected: [john@example.com] but got: []
3. FAILED - Button enabled. Expected true but got false

================================
```

All steps execute completely, giving you a full picture of test failures!

## Configuration Features

### Smart Environment Resolution
ConfigManager intelligently resolves the environment:
1. Checks `-Denvironment=X` parameter (user-friendly name)
2. Falls back to `-Denv=X` parameter (alternative name)
3. Defaults to `sit` if neither is provided

### WebDriver Management
- **Automatic Driver Download**: WebDriverManager automatically downloads appropriate chromedriver/geckodriver/msedgedriver
- **Driver Cache**: Drivers cached in `drivers/` folder for faster subsequent runs
- **Implicit Wait**: 30-second default implicit wait (configurable per environment)

### Logging
- **SLF4J**: Facade for logging
- **Log4j2**: Actual logging implementation
- **Configuration**: `src/test/resources/log4j2.xml`
- **Log Levels**: DEBUG, INFO, WARN, ERROR

## Per-test Environment (Advanced)

You can run different test suites against different environments within the same run using `testng.xml`:

```xml

<test name="UI Tests - SIT">
    <parameter name="env" value="sit"/>
    <classes>
        <class name="com.ioms.runners.UICucumberTestRunner"/>
    </classes>
</test>

<test name="UI Tests - UAT">
<parameter name="env" value="uat"/>
<classes>
    <class name="com.ioms.runners.UICucumberTestRunner"/>
</classes>
</test>
```

Run with: `mvn test`

## Remote Execution and Headless

Run tests on a remote Selenium Grid server:

```bash
# Remote headless Chrome
mvn test -Dtest=UICucumberTestRunner -Denvironment=sit -Dbrowser=chrome -DremoteUrl=http://grid.example.com:4444/wd/hub -Dheadless=true

# Remote visible Firefox
mvn test -Dtest=UICucumberTestRunner -Denvironment=uat -Dbrowser=firefox -DremoteUrl=http://grid.example.com:4444/wd/hub -Dheadless=false
```

## Reporting: Masterthought & ExtentReports

This framework supports both reporting solutions:

### Masterthought (Default)

```bash
mvn clean verify
```
- **Report Location**: `target/cucumber-reports/feature-overview.html`
- **Benefits**: Beautiful HTML, detailed charts, lightweight

### ExtentReports

```bash
mvn clean verify -DreportType=extent
```
- **Report Location**: `test-output/ExtentReports/ExtentHtml.html`
- **Benefits**: Interactive dashboard, screenshots, detailed logs
- **Configuration**: Customize in `extent-config.xml`

## Encrypting Usernames and Passwords

This framework includes built-in **AES-256 encryption** for credentials via the `SecretManager` utility. Passwords can be stored encrypted in `passwords_<env>.properties` files.

### How It Works

1. **Plaintext mode (Default)**: Credentials in `passwords_sit.properties` are used as-is for development.
   ```properties
   admin.username=testuser
   admin.password=testpass123
   ```

2. **Encrypted mode (Production)**: Encrypt credentials and store as `ENC(...)` format.
   ```properties
   admin.username=ENC(U2FsdGVkX1ZyNHg1K2M0...)
   admin.password=ENC(U2FsdGVkX1hzOWoyK3F...)
   ```
   At runtime, `SecretManager.decrypt()` automatically detects and decrypts them.

### Step 1: Generate Encrypted Values

First, compile the project:
```bash
mvn -DskipTests=true compile
```

Then generate an encrypted value for your password. Choose any secret key (e.g., "MySecretKey2026"):

**Option A: Using Maven**
```bash
mvn exec:java -Dexec.mainClass="com.ioms.utils.SecretManager" -Dexec.args="myPassword123 MySecretKey2026"
```

**Option B: Direct Java (after building)**
```bash
java -cp target/test-classes:target/classes com.ioms.utils.SecretManager "myPassword123" "MySecretKey2026"
```

**Output Example:**
```
=== Encryption Result ===
Plaintext: myPassword123
Secret Key: MySecretKey2026
Encrypted value is:
ENC(U2FsdGVkX1ZyNHg1K2M0cW5uUlk3aENVaWsycW15dFlkV3BZdUp0UDA9PQ==)

=== Next Steps ===
1. Copy the encrypted value above
2. Add this line to src/test/resources/config/passwords_sit.properties:
   admin.password=ENC(U2FsdGVkX1ZyNHg1K2M0cW5uUlk3aENVaWsycW15dFlkV3BZdUp0UDA9PQ==)
3. Run tests with: mvn test -Dsecrets.key=MySecretKey2026 -Dtest=UICucumberTestRunner -Denvironment=sit
```

### Step 2: Update Credentials File

Edit `src/test/resources/config/passwords_sit.properties` (or `passwords_uat.properties`):

```properties
# SIT credentials - ENCRYPTED
admin.username=ENC(U2FsdGVkX1ZyNHg1K2M0cW5uUlk3aENVaWsycW15dFlkV3BZdUp0UDA9PQ==)
admin.password=ENC(U2FsdGVkX1hzOWoyK3F0cUhOaTBUVlpVWlZKdllXSk9SRlYzVFRCRQ==)
```

Or keep using plaintext for development:
```properties
# SIT credentials - PLAINTEXT (for development only)
admin.username=testuser
admin.password=testpass123
```

### Step 3: Run Tests with Encryption Key

If you encrypted the values, provide the decryption key when running tests:

```bash
# Using environment variable
export SECRETS_KEY=MySecretKey2026
mvn test -Dtest=UICucumberTestRunner -Denvironment=sit

# OR using system property
mvn test -Dtest=UICucumberTestRunner -Denvironment=sit -Dsecrets.key=MySecretKey2026

# OR in CI/CD (never commit the key to source control)
# GitHub Actions:
env:
  SECRETS_KEY: ${{ secrets.SECRETS_KEY }}

# Azure DevOps:
variables:
  - name: SECRETS_KEY
    value: $(SecretKey)
```

### How to Change Credentials Next Time

**Scenario:** You need to update the admin password from `testpass123` to `newpass456`.

**Option 1: Keep Using Plaintext (Development)**
1. Edit `src/test/resources/config/passwords_sit.properties`:
   ```properties
   admin.password=newpass456
   ```
2. Run tests: `mvn test -Dtest=UICucumberTestRunner -Denvironment=sit`

**Option 2: Update Encrypted Credentials (Production)**
1. Generate new encrypted value:
   ```bash
   mvn exec:java -Dexec.mainClass="com.ioms.utils.SecretManager" -Dexec.args="newpass456 MySecretKey2026"
   ```
2. Copy the new `ENC(...)` value
3. Edit `src/test/resources/config/passwords_sit.properties`:
   ```properties
   admin.password=ENC(U2FsdGVkX1hzOWoyK3F0cUhOaTBUVlpVWlZKdllXSk9SRlYzVFRCRQ==)
   ```
   (Replace with the new encrypted value from step 1)
4. Run tests with the same secret key:
   ```bash
   mvn test -Dtest=UICucumberTestRunner -Denvironment=sit -Dsecrets.key=MySecretKey2026
   ```

### Security Best Practices

⚠️ **IMPORTANT**: Never commit encryption keys to source control.

**Do:**
- ✅ Store encryption keys in CI/CD secrets (GitHub Actions, Azure DevOps, Jenkins, GitLab)
- ✅ Use strong, unique keys for each environment (sit key ≠ uat key ≠ prod key)
- ✅ Rotate encryption keys periodically
- ✅ Use environment variables or secure vaults (AWS Secrets Manager, Azure Key Vault, HashiCorp Vault)
- ✅ Log decryption actions for audit trails

**Don't:**
- ❌ Commit encryption keys in `.properties` files or source code
- ❌ Use the same key for all environments
- ❌ Share keys via email or chat
- ❌ Store keys in version control (use `.gitignore` for passwords files)

**Example `.gitignore` entries:**
```gitignore
# Exclude password files from Git
src/test/resources/config/passwords_*.properties

# Exclude CI/CD files that may contain secrets
.env
.secrets
```

### Decryption in Tests

The framework automatically decrypts credentials when needed. In your test steps:

```java
// ConfigManager handles both plaintext and encrypted values transparently
String username = ConfigManager.getPropertyDecrypted("admin.username");
String password = ConfigManager.getPropertyDecrypted("admin.password");
// If values are plaintext: returns them as-is
// If values are encrypted (ENC(...)): automatically decrypts using SECRETS_KEY
```

### Troubleshooting Encryption

**Error: "Encrypted credentials found but SECRETS_KEY environment variable or -Dsecrets.key system property is not set"**
- **Cause**: You have `ENC(...)` values in the properties file but didn't provide the decryption key
- **Fix**: Run with `-Dsecrets.key=YourKey` or set `SECRETS_KEY` environment variable

**Error: "Decryption failed. Check if SECRETS_KEY is correct"**
- **Cause**: The secret key you provided doesn't match the key used to encrypt the values
- **Fix**: Use the correct key that was used during encryption

**Values work plaintext but I want to encrypt**
1. Generate encrypted versions using `SecretManager` with your secret key
2. Replace plaintext values in `passwords_*.properties` with `ENC(...)` values
3. Run tests with the secret key: `mvn test -Dsecrets.key=YourKey ...`

## 🔄 Browser Session Reuse (Multi-Feature Testing)

### What is Session Reuse?

This framework now supports **reusing the same browser session across multiple test features**. Instead of:
- Opening a new browser for each feature file ❌ (slow, resource-heavy)
- Logging in multiple times ❌ (unnecessary overhead)

You now get:
- ✅ One browser instance for all scenarios tagged with `@test`
- ✅ Single login per test run
- ✅ Faster test execution
- ✅ Shared session context across all features

### How It Works

1. **First Scenario** → Before Hook:
   - Checks if a valid WebDriver exists
   - If NO → Creates new browser instance
   - Performs login once
   - Marks user as logged in

2. **Subsequent Scenarios** → Before Hook:
   - Checks if user is already logged in
   - If YES → Skips driver initialization and login
   - Reuses the same browser session

3. **Test Completion** → After All Scenarios:
   - `@AfterClass` in `UICucumberTestRunner` cleans up the browser
   - Proper resource cleanup

### Configuration Flow

```
mvn test -Dtest=UICucumberTestRunner -Denvironment=sit -Dbrowser=chrome -Dheadless=false
         ↓
ConfigManager.java (static initializer)
         ↓
1. Checks -Denvironment=sit property
2. If found → uses "sit"
3. If not found → checks -Denv property
4. If not found → defaults to "sit"
         ↓
Loads: src/test/resources/config/sit.properties
       src/test/resources/config/passwords_sit.properties
         ↓
First Scenario:
         ↓
Hooks.initializeDriver() [order=1]
  → Checks if driver exists and user is logged in
  → If not → Creates WebDriver with Chrome + notification pre-allow
         ↓
Hooks.performLogin() [order=2]
  → Checks if user is already logged in
  → If not → Performs login
  → Sets DriverFactory.isLoggedIn = true
         ↓
Scenario Steps Execute
         ↓
Next Scenario:
         ↓
Hooks.initializeDriver() [order=1]
  → Checks if driver exists and user is logged in
  → If YES → Returns immediately (reuses session)
         ↓
Hooks.performLogin() [order=2]
  → Checks if user is already logged in
  → If YES → Returns immediately (skips login)
         ↓
Scenario Steps Execute (on existing browser)
         ↓
All Scenarios Done:
         ↓
UICucumberTestRunner.afterClass()
  → Calls DriverFactory.quitDriver()
  → Closes browser and cleans up ThreadLocal variables
```

### Key Classes Involved

| Class | Purpose |
|-------|---------|
| `DriverFactory.java` | Manages WebDriver lifecycle and session state |
| `Hooks.java` | Cucumber hooks that check for existing sessions before creating new ones |
| `UICucumberTestRunner.java` | Test runner with `@AfterClass` to cleanup driver after all scenarios |

### Session State Methods (in DriverFactory)

```java
// Check if driver exists and is responsive
boolean isDriverValid()

// Check if user is logged in
boolean isUserLoggedIn()

// Mark user as logged in (called after successful login)
void markUserAsLoggedIn()

// Clear login status when needed
void clearLoginStatus()

// Quit driver and cleanup (called at end of test run)
void quitDriver()
```

### Example: Feature Files Execution

If you have:
- `login.feature` with scenario tagged `@test`
- `broadcast_messages.feature` with scenario tagged `@test`

**Execution:**
1. **Login Feature** 
   - Browser opens → User logs in → Marks `isLoggedIn=true`
2. **Broadcast Messages Feature** 
   - Reuses same browser → User already logged in → Continues with test steps
3. **Cleanup** 
   - After all scenarios complete → Browser quits

### Benefits

| Aspect | Before | After |
|--------|--------|-------|
| Test Execution Time | ~5s per scenario (with login) | ~2-3s per scenario (reuse session) |
| Browser Instances | 1 per scenario | 1 for entire test run |
| Login Count | 1 per scenario | 1 for entire test run |
| Resource Usage | High | Low |

## Run Properties File

Centralize common settings in `src/test/resources/config/run.properties`:

```properties
# Default environment
environment=sit

# Screenshot directory
screenshotspath=Screenshots

# Driver binaries location
drivers=src/test/resources/drivers

# Defects file (optional)
defectsfilepath=src/main/resources/excelfiles/ProdDefects.xls
```

Usage:
- Automatically loaded at startup
- Override with Maven `-D` properties
- Access in code via `ConfigManager.getProperty("key")`

## Project Structure

```
st-java-ioms-automation/
├── src/
│   ├── main/
│   │   └── java/
│   └── test/
│       ├── java/
│       │   └── com/ioms/
│       │       ├── api/
│       │       │   └── APISteps.java
│       │       ├── core/
│       │       │   ├── BaseTest.java
│       │       │   ├── ConfigManager.java (⭐ Configuration hub with encryption support)
│       │       │   └── DriverFactory.java (⭐ WebDriver management with driver caching)
│       │       ├── hooks/
│       │       │   └── Hooks.java (⭐ Setup/Teardown)
│       │       ├── pages/
│       │       │   └── ui/
│       │       │       └── LoginPage.java (⭐ Page Object Model for login)
│       │       ├── runners/
│       │       │   ├── APICucumberTestRunner.java
│       │       │   └── UICucumberTestRunner.java
│       │       ├── steps/
│       │       │   ├── api/
│       │       │   │   └── APISteps.java
│       │       │   └── ui/
│       │       │       └── LoginSteps.java
│       │       └── utils/
│       │           ├── SecretManager.java (⭐ Credential encryption/decryption)
│       │           ├── SeleniumUtils.java
│       │           └── UINotificationUtils.java
│       └── resources/
│           ├── log4j2.xml (⭐ Logging config)
│           ├── cucumber.properties (⭐ Cucumber config)
│           ├── config/
│           │   ├── sit.properties (⭐ SIT config)
│           │   ├── passwords_sit.properties (⭐ SIT credentials - plaintext or encrypted)
│           │   ├── uat.properties (⭐ UAT config)
│           │   ├── passwords_uat.properties (⭐ UAT credentials - plaintext or encrypted)
│           │   └── run.properties
│           └── features/
│               ├── api/
│               │   └── sample_api.feature
│               └── ui/
│                   └── Login.feature (⭐ Login scenario with @test tag)
├── drivers/ (⭐ WebDriver binaries cached here by WebDriverManager)
│   └── chromedriver/
│       └── win64/
│           └── 145.0.7632.117/
│               └── chromedriver.exe
├── pom.xml (⭐ Maven dependencies and configuration)
├── testng.xml (⭐ TestNG configuration)
├── README.md (this file)
└── target/ (build artifacts)
```

## Troubleshooting

### Issue: "Missing required property 'base.url'"
**Solution**: Ensure environment is properly set and corresponding `.properties` file exists:
```bash
# Verify file exists
ls src/test/resources/config/sit.properties
ls src/test/resources/config/uat.properties

# Run with explicit environment
mvn test -Denvironment=sit
```

### Issue: "No SLF4J providers found"
**Solution**: Framework uses log4j2-slf4j2-impl. This warning is normal but can be suppressed by including proper log4j2.xml configuration.

### Issue: "WebDriver executable not found"
**Solution**: WebDriverManager will download the driver. Ensure `drivers/` folder is writable:
```bash
# Manual driver setup
mkdir -p drivers
chmod 755 drivers
```

### Issue: Browser doesn't open
**Solution**: Check logs for errors and verify:
1. Environment is set correctly
2. Base URL is valid
3. No other processes are using the browser port
4. Browser binary is installed on the system

## Example Test Run Output

```
mvn test -Dtest=UICucumberTestRunner -Denvironment=sit -Dbrowser=chrome -Dheadless=false

[INFO] Loading initial configuration for environment: sit
[INFO] Loaded environment properties from: config/sit.properties
[INFO] Loaded password properties from: config/passwords_sit.properties
[INFO] WebDriverManager cache path set to: drivers
[INFO] Running scenario in env: sit
[INFO] Base URL: https://develop.obs-dev.pssobs.net/login
[INFO] Browser: chrome
[INFO] Headless: false
[INFO] Setting up Chrome driver options
[INFO] Creating local ChromeDriver (WebDriverManager will download driver if needed)
[INFO] Using chromedriver 145.0.7632.117
[INFO] Chrome driver initialized successfully
[INFO] Set implicit wait to 30 seconds

@test
Scenario: Open home page and verify title
  Given I open the application                    ✓ PASSED

[INFO] Tests run: 1, Failures: 0, Errors: 0, Skipped: 0
[INFO] BUILD SUCCESS
```

## Next Steps / Suggestions

- Add Page Object Model (POM) for better maintainability
- Implement custom assertions and helper utilities
- Add API utility classes for request building
- Implement credential handling and secrets management
- Add CI/CD pipeline configuration (GitHub Actions, Azure DevOps, Jenkins)
- Implement database validation helpers
- Add visual regression testing
- Implement performance testing capabilities
- Add mobile testing support (Appium)

## Support & Documentation

- [Selenium WebDriver](https://www.selenium.dev/documentation/)
- [Cucumber](https://cucumber.io/docs/cucumber/)
- [TestNG](https://testng.org/doc/)
- [RestAssured](https://rest-assured.io/)
- [Log4j2](https://logging.apache.org/log4j/2.x/)
- [SLF4J](https://www.slf4j.org/)
- [WebDriverManager](https://github.com/bonigarcia/webdrivermanager)

## Branch Rules

1. Never push directly to main, SIT, or UAT.
2. Always create branches from SIT.
3. Branch naming must follow:

   feature/<description>
   bugfix/<description>
   hotfix/<description>

4. Merge requests must target SIT.
5. Only Maintainers promote SIT → UAT → main.

---

**Last Updated**: February 25, 2026
**Framework Status**: ✅ Production Ready
