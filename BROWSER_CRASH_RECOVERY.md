# Browser Crash Recovery - Framework Resilience

## Question: What Happens If Browser Closes Mid-Scenario?

**Short Answer**: ✅ **Yes, the framework automatically detects the crash and creates a new browser session for the next scenario.**

---

## How It Works

### The Problem

```
Scenario 1: Login Feature
    ├─ Step 1: Open browser ✅
    ├─ Step 2: Login ✅
    ├─ Step 3: Verify dashboard ✅
    └─ Browser CRASHES! 💥 (system power loss, process killed, etc.)
    
Scenario 2: Broadcast Feature
    ├─ Should we:
    │   ├─ Continue with closed browser? ❌ FAIL
    │   ├─ Skip entire feature? ❌ SKIP
    │   └─ Create new browser? ✅ CONTINUE TESTING
```

### The Solution - Crash Detection & Recovery

The framework uses a **crash detection mechanism** built into every scenario's `@Before` hook:

```java
@Before(order = 1)
public void initializeDriver() {
    // Check if driver exists and is still valid
    boolean driverValid = DriverFactory.isDriverValid();
    boolean userLoggedIn = DriverFactory.isUserLoggedIn();
    
    if (driverValid && userLoggedIn) {
        // Happy path: browser still open, reuse it
        return;
    }
    
    // Crash detected! Browser closed
    if (!driverValid && userLoggedIn) {
        logger.warn("Browser closed unexpectedly! Creating new session");
        DriverFactory.clearLoginStatus();
    }
    
    // Create new browser for next scenario
    DriverFactory.setDriver(browser);
}
```

---

## Step-by-Step Execution Flow

### Normal Flow (No Crash)
```
Scenario 1
├─ @Before(order=1): isDriverValid() = true AND isUserLoggedIn() = true
├─    → RETURN (reuse browser, skip login)
├─ @Before(order=2): User already logged in
├─    → RETURN (skip login again)
├─ Scenario steps execute ✅
└─ @After: Don't quit driver (keep for next scenario)

Scenario 2
├─ @Before(order=1): isDriverValid() = true AND isUserLoggedIn() = true
├─    → RETURN (reuse same browser, skip login)
├─ @Before(order=2): User already logged in
├─    → RETURN (skip login again)
├─ Scenario steps execute ✅ (FAST - no login needed)
└─ @After: Don't quit driver
```

---

### Crash Recovery Flow
```
Scenario 1
├─ @Before(order=1): Browser initialized ✅
├─ @Before(order=2): User logged in ✅
├─ Step 1: Do something
├─ Step 2: Browser CRASHES! 💥 (external event)
└─ Scenario fails (can't continue from this point)

Scenario 2 - AUTOMATIC RECOVERY
├─ @Before(order=1):
│  ├─ isDriverValid() = FALSE ❌ (can't access closed browser)
│  ├─ isUserLoggedIn() = TRUE (flag still set)
│  ├─ Detects crash: !driverValid && userLoggedIn
│  ├─ logger.warn("Browser closed unexpectedly!")
│  ├─ DriverFactory.clearLoginStatus() (reset flag)
│  ├─ Creates NEW browser ✅
│  └─ Ready for login
│
├─ @Before(order=2): User NOT logged in (flag was cleared)
│  ├─ Performs FULL LOGIN ✅
│  └─ Marks user as logged in
│
├─ Scenario steps execute ✅ (NEW BROWSER, FRESH LOGIN)
└─ @After: Keep browser for next scenario
```

---

## How Crash Detection Works

### isDriverValid() Method

Located in `DriverFactory.java`:

```java
public static boolean isDriverValid() {
    try {
        WebDriver driver = driverThreadLocal.get();
        if (driver != null) {
            // Try to access driver to see if it's still alive
            driver.getWindowHandle();  // This throws exception if browser is closed
            logger.debug("WebDriver is valid and responsive");
            return true;
        }
        logger.debug("No WebDriver in ThreadLocal");
        return false;
    } catch (Exception e) {
        // If exception, browser is DEAD
        logger.debug("WebDriver is not valid or responsive: {}", e.getMessage());
        return false;
    }
}
```

**How It Works**:
- Tries to get the current window handle from browser
- If successful → Browser is alive ✅
- If exception → Browser is dead/closed ❌

**What Can Close a Browser**:
- System crash
- Process killed manually
- Memory exhaustion
- Java process terminated
- Network disconnection (for remote execution)
- Browser plugin conflict

---

## Scenario Examples

### Example 1: Normal Execution (No Crash)

```
TestRun Start
    ↓
Scenario 1 (Login)
├─ @Before: Create browser
├─ @Before: Login
├─ Steps: Pass ✅
└─ @After: Keep browser

Scenario 2 (Dashboard) 
├─ @Before: Browser valid? YES → REUSE ⚡
├─ @Before: Already logged in? YES → SKIP LOGIN ⚡
├─ Steps: Pass ✅
└─ @After: Keep browser

Scenario 3 (Broadcast)
├─ @Before: Browser valid? YES → REUSE ⚡
├─ @Before: Already logged in? YES → SKIP LOGIN ⚡
├─ Steps: Pass ✅
└─ @After: Keep browser

All scenarios done
    ↓
@AfterClass: Quit browser 🛑
    ↓
Reports generated 📊
```

**Time Saved**:
- Scenario 1: 5s (login)
- Scenario 2: 3s (no login) = 2s saved! ⚡
- Scenario 3: 3s (no login) = 2s saved! ⚡
- **Total Savings**: 4 seconds per test run

---

### Example 2: Browser Crash Mid-Execution

```
TestRun Start
    ↓
Scenario 1 (Login)
├─ @Before: Create browser ✅
├─ @Before: Login ✅
├─ Step 1: Open page ✅
├─ Step 2: System crash! 💥
└─ Scenario FAILS ❌ (can't continue from here)

Scenario 2 (Dashboard) - AUTOMATIC RECOVERY
├─ @Before: Check driver validity
│  ├─ isDriverValid()? NO ❌ (browser is dead)
│  ├─ isUserLoggedIn()? YES (flag still set)
│  ├─ Crash detected! ⚠️
│  ├─ clearLoginStatus() (reset flag)
│  └─ Create NEW browser ✅
│
├─ @Before: Check if logged in
│  ├─ isUserLoggedIn()? NO (flag was cleared)
│  └─ Perform full LOGIN ✅
│
├─ Steps: Pass ✅ (WITH NEW BROWSER)
└─ @After: Keep browser

Scenario 3 (Broadcast)
├─ @Before: Browser valid? YES → REUSE ⚡
├─ @Before: Already logged in? YES → SKIP LOGIN ⚡
├─ Steps: Pass ✅
└─ @After: Keep browser

Results:
    ├─ Scenario 1: FAILED (crash occurred)
    ├─ Scenario 2: PASSED (recovered with new browser)
    └─ Scenario 3: PASSED (using recovered browser)
```

**Behavior**:
- ❌ Scenario 1 fails (crash point, nothing we can do)
- ✅ Scenario 2 automatically recovers (creates new browser)
- ✅ Scenario 3 continues normally (reuses recovered browser)
- Test suite continues, doesn't halt completely

---

## Key Code Components

### 1. DriverFactory - Crash Detection

```java
public static boolean isDriverValid() {
    try {
        WebDriver driver = driverThreadLocal.get();
        if (driver != null) {
            driver.getWindowHandle();  // Crashes if browser closed
            return true;
        }
        return false;
    } catch (Exception e) {
        return false;  // Browser is dead
    }
}

public static void clearLoginStatus() {
    isLoggedIn.set(false);  // Reset login flag for recovery
}
```

### 2. Hooks - Crash Recovery

```java
@Before(order = 1)
public void initializeDriver() {
    boolean driverValid = DriverFactory.isDriverValid();
    boolean userLoggedIn = DriverFactory.isUserLoggedIn();
    
    // Scenario 1: Browser alive, user logged in
    if (driverValid && userLoggedIn) {
        return;  // REUSE
    }
    
    // Scenario 2: Browser CRASHED, user flag still set
    if (!driverValid && userLoggedIn) {
        logger.warn("Browser crashed! Creating new session");
        DriverFactory.clearLoginStatus();  // CLEAR FLAG
    }
    
    // Scenario 3: Create new browser
    DriverFactory.setDriver(browser);  // CREATE NEW
}
```

---

## What Gets Tested After Recovery?

After automatic crash recovery:

✅ **New Browser Created**:
- Fresh Chrome/Firefox instance
- All cookies/cache cleared
- Clean state

✅ **User Re-Authenticated**:
- Full login performed (not skipped)
- Role verified
- Session valid

✅ **Scenario Continues**:
- All steps execute normally
- Soft assertions work as expected
- Reports track recovery

---

## Logs Show Recovery

When browser crashes, logs will show:

```
[INFO] === Starting Scenario (Dashboard) ===
[WARN] Browser closed unexpectedly! Driver is not valid anymore.
[WARN] Clearing login status and creating new browser session
[INFO] === Before Hook: Initializing new WebDriver ===
[DEBUG] Initializing driver with browser: chrome
[INFO] Chrome driver initialized successfully
[INFO] === Before Hook: Performing Login ===
[INFO] Navigating to: https://develop.obs-dev.pssobs.net/login
[INFO] Starting login process for user: ****
[INFO] Login successful - Username: ****, Role: IOMS Admin
[INFO] === Login completed successfully ===
[INFO] Ready to execute scenario
[INFO] Step: Dashboard scenario starts
```

---

## Important Limitations

### What Recovery CAN Do ✅

- ✅ Create new browser for next scenario
- ✅ Re-authenticate user
- ✅ Allow tests to continue
- ✅ Maintain test suite execution
- ✅ Track which scenarios affected

### What Recovery CANNOT Do ❌

- ❌ Resume from middle of failed scenario (impossible - browser was closed)
- ❌ Undo actions from crashed scenario
- ❌ Save time on scenario that crashed (full login needed)
- ❌ Prevent initial crash (external event)

**In Other Words**: Recovery helps with *next* scenarios, not the *crashed* scenario itself.

---

## Configuration

Recovery is **automatic** and **always enabled**. No configuration needed.

But you can control behavior via these settings:

### testng.xml
```xml
<suite parallel="false" thread-count="1">
    <!-- Single thread = single driver = easy crash detection -->
</suite>
```

### Hooks.java
```java
// Recovery mechanism in initializeDriver() (order=1)
// Login after recovery in performLogin() (order=2)
```

### DriverFactory.java
```java
public static boolean isDriverValid() {
    // Crash detection logic here
}
```

---

## Testing the Recovery (Manual Test)

To manually test crash recovery:

1. **Run first scenario normally**
   ```bash
   mvn clean test -Dtest=UICucumberTestRunner
   ```

2. **Wait for first scenario to complete**
   - Note the browser window

3. **Manually close the browser**
   - Close the Chrome window while test runs
   - Or kill Chrome process: `taskkill /IM chrome.exe /F`

4. **Watch next scenario**
   - Framework detects crash ✅
   - Creates new browser ✅
   - Logs show recovery ✅
   - Next scenario runs normally ✅

---

## Summary

| Aspect | Behavior |
|--------|----------|
| **Browser Crashes Mid-Test** | Current scenario fails (can't continue from crash point) |
| **Next Scenario Starts** | Framework detects browser is dead |
| **Automatic Action** | Creates new browser + performs login |
| **Subsequent Scenarios** | Run normally with recovered browser |
| **Test Suite** | Continues (doesn't halt completely) |
| **Logs** | Show crash detection and recovery |
| **Data Loss** | Only from crashed scenario, not others |

**Result**: Framework is **resilient to browser crashes** and continues testing on next scenario! 🚀


