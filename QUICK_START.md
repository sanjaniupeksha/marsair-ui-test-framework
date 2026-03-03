# QUICK START Guide

**Last Updated**: February 25, 2026  
**Status**: ✅ Production Ready

---

## 🚀 Quick Commands

### Run Tests
```bash
# Default (SIT, Chrome, Visible)
mvn test -Dtest=UICucumberTestRunner

# With all parameters
mvn test -Dtest=UICucumberTestRunner -Denvironment=sit -Dbrowser=chrome -Dheadless=false

# UAT environment
mvn test -Dtest=UICucumberTestRunner -Denvironment=uat

# Headless mode (CI/CD)
mvn test -Dtest=UICucumberTestRunner -Dheadless=true

# API tests
mvn test -Dtest=APICucumberTestRunner -Denvironment=sit

# Firefox browser
mvn test -Dtest=UICucumberTestRunner -Dbrowser=firefox
```

### Encrypt Passwords
```bash
# Generate encrypted value
mvn exec:java -Dexec.mainClass="com.ioms.utils.SecretManager" -Dexec.args="MyPassword MySecretKey"

# Or after building
java -cp target/test-classes:target/classes com.ioms.utils.SecretManager "MyPassword" "MySecretKey"
```

### Run with Encrypted Credentials
```bash
mvn test -Dtest=UICucumberTestRunner -Denvironment=sit -Dsecrets.key=MySecretKey
# OR
export SECRETS_KEY=MySecretKey
mvn test -Dtest=UICucumberTestRunner -Denvironment=sit
```

### Build & Compile
```bash
mvn -DskipTests=true compile        # Compile only
mvn clean install -DskipTests=true  # Clean rebuild
```

---

## 📝 Update Credentials

### Plaintext Mode (Development)
Edit `src/test/resources/config/passwords_sit.properties` (or `passwords_uat.properties`):
```properties
admin.username=newuser
admin.password=newpass123
admin.role=IOMS Admin

user1.username=user1name
user1.password=user1pass
user1.role=IOMS User

user2.username=user2name
user2.password=user2pass
user2.role=IOMS Viewer
```
Then run: `mvn test -Dtest=UICucumberTestRunner -Denvironment=sit`

### Encrypted Mode (Production)
1. Generate encrypted value:
   ```bash
   mvn exec:java -Dexec.mainClass="com.ioms.utils.SecretManager" -Dexec.args="newpass MyKey"
   ```

2. Update `passwords_sit.properties`:
   ```properties
   admin.password=ENC(U2FsdGVkX1...)
   ```

3. Run with decryption key:
   ```bash
   mvn test -Dtest=UICucumberTestRunner -Dsecrets.key=MyKey
   ```

---

## 🔍 Common Issues & Fixes

| Issue | Solution |
|-------|----------|
| "Missing required property 'base.url'" | Check `src/test/resources/config/sit.properties` exists |
| "Encrypted credentials but SECRETS_KEY not set" | Run with: `-Dsecrets.key=YourKey` |
| "WebDriver executable not found" | WebDriverManager auto-downloads; ensure `drivers/` is writable |
| Browser doesn't open | Verify `-Dheadless=false` and browser binary is installed |
| Tests timeout | Increase wait time: modify `webdriver.wait` in properties file |
| "NoClassDefFound ConfigManager" | Run `mvn clean compile` and verify all imports |
| Passwords visible in logs | Update to encrypted mode using SecretManager |

---

## 📂 File Locations & Access

### Configuration Files
| File | Purpose | Access |
|------|---------|--------|
| `src/test/resources/config/sit.properties` | SIT environment config | `ConfigManager.BASE_URL`, etc. |
| `src/test/resources/config/passwords_sit.properties` | SIT credentials | `ConfigManager.getPropertyDecrypted("admin.username")` |
| `src/test/resources/config/uat.properties` | UAT environment config | `ConfigManager.BASE_URL`, etc. |
| `src/test/resources/config/passwords_uat.properties` | UAT credentials | `ConfigManager.getPropertyDecrypted("admin.username")` |

### Key Java Classes
| File | Purpose | Location |
|------|---------|----------|
| ConfigManager.java | Configuration loader + decryption | `src/test/java/com/ioms/core/` |
| DriverFactory.java | WebDriver management | `src/test/java/com/ioms/core/` |
| SecretManager.java | AES-128 encryption/decryption | `src/test/java/com/ioms/utils/` |
| LoginPage.java | Login page object | `src/test/java/com/ioms/pages/ui/` |
| LoginSteps.java | Login step definitions | `src/test/java/com/ioms/steps/ui/` |
| UICucumberTestRunner.java | UI test runner | `src/test/java/com/ioms/runners/` |
| APICucumberTestRunner.java | API test runner | `src/test/java/com/ioms/runners/` |

### WebDriver Drivers
| Browser | Location |
|---------|----------|
| Chrome | `drivers/chromedriver/win64/.../chromedriver.exe` |
| Firefox | `drivers/geckodriver/win64/.../geckodriver.exe` |

---

## 🔐 Multiple Users & Roles

### Available Users in Configuration

**SIT Environment** (`passwords_sit.properties`):
```properties
admin.username=testuserabc1      # IOMS Admin
user1.username=testuser2         # IOMS User
user2.username=testviewer1       # IOMS Viewer
```

**UAT Environment** (`passwords_uat.properties`):
```properties
admin.username=uat_admin         # IOMS Admin
user1.username=uat_user          # IOMS User
user2.username=uat_viewer        # IOMS Viewer
```

### Access Different Users in Tests
```java
// Admin
String admin = ConfigManager.getPropertyDecrypted("admin.username");
String adminRole = ConfigManager.getPropertyDecrypted("admin.role");

// User 1
String user1 = ConfigManager.getPropertyDecrypted("user1.username");
String user1Role = ConfigManager.getPropertyDecrypted("user1.role");

// User 2
String user2 = ConfigManager.getPropertyDecrypted("user2.username");
String user2Role = ConfigManager.getPropertyDecrypted("user2.role");
```

---

## ⚙️ Configuration Parameters

| Parameter | Default | Values | Example |
|-----------|---------|--------|---------|
| `-Denvironment` | sit | sit, uat | `-Denvironment=uat` |
| `-Dbrowser` | chrome | chrome, firefox | `-Dbrowser=firefox` |
| `-Dheadless` | false | true, false | `-Dheadless=true` |
| `-Dtest` | - | UICucumberTestRunner, APICucumberTestRunner | `-Dtest=UICucumberTestRunner` |
| `-Dsecrets.key` | - | Any string | `-Dsecrets.key=MySecretKey` |

---

## 🔄 How Credentials are Loaded

```
mvn test -Denvironment=uat
    ↓
ConfigManager reads "uat"
    ↓
Loads: src/test/resources/config/uat.properties
    ↓
Loads: src/test/resources/config/passwords_uat.properties
    ↓
Stores in static Properties object
    ↓
LoginSteps calls: ConfigManager.getPropertyDecrypted("admin.username")
    ↓
Returns: "uat_admin" (or decrypted if ENC format)
    ↓
LoginPage enters credentials on form
    ↓
Retrieves and asserts role matches expected
    ↓
✅ Test passes
```

---

## 🔐 Encryption Guide

### When to Use Encryption
- ✅ Production/CI environments (sensitive data)
- ✅ Credentials stored in version control
- ❌ Local development (plaintext is fine)

### Generate Encrypted Values
```bash
mvn exec:java -Dexec.mainClass="com.ioms.utils.SecretManager" -Dexec.args="myPassword MySecretKey"
```

Output:
```
Encrypted value is:
ENC(U2FsdGVkX1ZyNHg1K2M0cW5uUlk3aENVaWsycW15dFlkV3BZdUp0UDA9PQ==)
```

### Store in Config File
```properties
admin.password=ENC(U2FsdGVkX1ZyNHg1K2M0cW5uUlk3aENVaWsycW15dFlkV3BZdUp0UDA9PQ==)
```

### Run Tests with Encrypted Credentials
```bash
# Method 1: System property
mvn test -Dsecrets.key=MySecretKey

# Method 2: Environment variable
export SECRETS_KEY=MySecretKey
mvn test

# Method 3: CI/CD secret (GitHub Actions)
env:
  SECRETS_KEY: ${{ secrets.SECRETS_KEY }}

# Method 4: CI/CD secret (Azure DevOps)
variables:
  - name: SECRETS_KEY
    value: $(SecretKey)
```

### How Decryption Works
1. ConfigManager reads `admin.password=ENC(...)`
2. Detects `ENC(` prefix and `)` suffix
3. Extracts ciphertext from middle
4. Reads `SECRETS_KEY` from environment or system property
5. Uses AES-128 decryption
6. Returns plaintext password
7. If plain text (no `ENC`), returns as-is

---

## 🎯 CI/CD Setup Examples

### GitHub Actions
```yaml
name: Automation Tests

on: [push, pull_request]

jobs:
  test:
    runs-on: ubuntu-latest
    steps:
      - uses: actions/checkout@v2
      - uses: actions/setup-java@v2
        with:
          java-version: '11'
      - name: Run Tests
        env:
          SECRETS_KEY: ${{ secrets.SECRETS_KEY }}
        run: mvn test -Dtest=UICucumberTestRunner -Denvironment=uat -Dheadless=true
```

### Azure DevOps
```yaml
trigger:
  - main

pool:
  vmImage: 'ubuntu-latest'

variables:
  - name: SECRETS_KEY
    value: $(SecretKeyVariable)

steps:
  - task: Maven@3
    inputs:
      mavenPomFile: 'pom.xml'
      goals: 'test'
      options: '-Dtest=UICucumberTestRunner -Denvironment=uat -Dheadless=true'
```

### Jenkins
```groovy
pipeline {
    agent any
    
    environment {
        SECRETS_KEY = credentials('secrets-key')
    }
    
    stages {
        stage('Test') {
            steps {
                sh 'mvn test -Dtest=UICucumberTestRunner -Denvironment=uat -Dheadless=true'
            }
        }
    }
}
```

---

## 📋 Testing Different Users

### Test with Admin User
```bash
mvn test -Dtest=UICucumberTestRunner -Denvironment=sit
# Uses: admin.username, admin.password, admin.role
```

### Test with User 1
Create a new step or modify LoginSteps to use:
```java
String username = ConfigManager.getPropertyDecrypted("user1.username");
String password = ConfigManager.getPropertyDecrypted("user1.password");
String role = ConfigManager.getPropertyDecrypted("user1.role");
```

### Test with User 2
```java
String username = ConfigManager.getPropertyDecrypted("user2.username");
String password = ConfigManager.getPropertyDecrypted("user2.password");
String role = ConfigManager.getPropertyDecrypted("user2.role");
```

---

## 🔧 Framework Features

✅ **Multi-Environment Support**: SIT, UAT (easily add more)  
✅ **Multiple Users**: Admin, User1, User2 with different roles  
✅ **AES-128 Encryption**: Secure credential storage  
✅ **Configurable Waits**: Load from properties per environment  
✅ **Driver Caching**: Faster test execution (drivers/ folder)  
✅ **Comprehensive Logging**: SLF4J with masked passwords  
✅ **Page Object Model**: Clean, maintainable code  
✅ **CI/CD Ready**: Works with GitHub, Azure, Jenkins, etc.  
✅ **BDD Support**: Cucumber with @test tags  
✅ **Parallel Execution**: TestNG data-driven execution  

---

## ⚡ Quick Tips

1. **Default environment is SIT**: No need to specify `-Denvironment=sit`
2. **Plaintext works by default**: No encryption key needed for plaintext passwords
3. **Driver cache speeds up runs**: First run downloads drivers, subsequent runs reuse
4. **Passwords masked in logs**: Even in plaintext mode, logs show `****`
5. **Change wait times in config**: No need to modify code, edit properties file
6. **Multiple users available**: Access user1 and user2 from same config file
7. **Role assertion included**: Test verifies user role after login
8. **Headless mode for CI**: Use `-Dheadless=true` in pipelines

---

## 📞 Need More Help?

**See README.md for:**
- Complete framework overview
- Detailed encryption tutorial (280+ lines)
- Security best practices
- Project structure explanation
- Troubleshooting guide

**This file (QUICK_START.md) has:**
- All essential commands
- Configuration file locations
- Common issues and fixes
- Multiple users reference
- CI/CD examples
- Encryption guide

---

## 🎉 Ready to Go!

Your automation framework is fully set up and ready to use!

```bash
# Test it now:
mvn test -Dtest=UICucumberTestRunner -Denvironment=sit

# Expected output:
# [INFO] Running com.ioms.runners.UICucumberTestRunner
# @test
# Scenario: Open home page and verify title
# [INFO] Tests run: 1, Failures: 0, Errors: 0, Skipped: 0
# [INFO] BUILD SUCCESS ✅
```

---

**Status**: ✅ **100% COMPLETE**  
**Date**: February 25, 2026  
**Version**: 1.0-SNAPSHOT

