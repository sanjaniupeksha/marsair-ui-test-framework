# API Automation Guide

This document explains how API automation is implemented and executed in this framework.

## 1) Scope

The API suite supports API scenarios under:

- `src/test/resources/features/api`

Current tagging uses `@Sanity` for execution filtering.

Scenario style is determined by steps:
- If UI login/cookie steps are present, scenario is UI-login + API flow.
- If UI steps are removed, scenario is pure API flow.

Runner:
- `src/test/java/com/st/runners/APICucumberTestRunner.java`

Feature folder:
- `src/test/resources/features/api`

## 2) Key Components

- `src/test/java/com/st/api/ApiClient.java`
  - Handles GET requests
  - Applies default headers (`Content-Type`, `Accept`)
  - Adds auth cookies from `ApiAuthContext` when available
  - Supports optional query params and optional extra headers

- `src/test/java/com/st/api/ApiAuthContext.java`
  - Thread-local holder for authentication cookies used by API requests

- `src/test/java/com/st/steps/api/weatherForecastAPISteps.java`
  - Step definitions for API flow
  - Internal API call + external API call + value comparison

- `src/test/resources/config/api.properties`
  - Internal and external endpoint mappings

## 3) URL Handling

### Internal endpoints
For internal calls, only endpoint/path is needed in feature-driven config. `ApiClient` automatically prepends base URL from config.

- Base URL source: `ConfigManager.getApiBaseUrl()`
- Internal endpoint source: `api.properties` (for example, `internal.weather.forecast.2hr`)

Example:

- Base URL (from env config): `https://develop.obs-dev.pssobs.net`
- Endpoint (from `api.properties`): `/external-system-data?type=weather_forecast_2hr`
- Final URL: `https://develop.obs-dev.pssobs.net/external-system-data?type=weather_forecast_2hr`

### External URLs
For external calls, pass full URL directly. `ApiClient` does not prepend internal base URL.

## 4) Configuration Files

- Environment config:
  - `src/test/resources/config/sit.properties`
  - `src/test/resources/config/uat.properties`
- API endpoints:
  - `src/test/resources/config/api.properties`
- Cucumber/TestNG wiring:
  - `testng.xml`

## 5) Run API Scenarios

Use PowerShell commands below.

```powershell
# Run API runner with SIT environment
mvn clean verify -Dtest=APICucumberTestRunner -Denvironment=sit

# Run only @Sanity scenarios in API runner
mvn clean verify -Dtest=APICucumberTestRunner -Denvironment=sit '-Dcucumber.filter.tags=@Sanity'

# Run API runner in UAT
mvn clean verify -Dtest=APICucumberTestRunner -Denvironment=uat
```

If the scenario contains UI login steps, include browser-related runtime flags:

```powershell
mvn clean verify -Dtest=APICucumberTestRunner -Denvironment=sit -Dbrowser=chrome -Dheadless=false -Drole=programmes_development '-Dcucumber.filter.tags=@Sanity'
```

## 6) Adding a New API Scenario

1. Add scenario in `src/test/resources/features/api`.
2. Use or add endpoint key in `src/test/resources/config/api.properties`.
3. Resolve URL in step class via `ConfigManager.getExternalApiUrl("<key>")`.
4. Call `ApiClient` method based on need:
   - Internal endpoint, no params: `sendGetRequestWithoutParameters(...)`
   - External full URL + params: `sendGetRequestWithParameters(...)`
   - With extra headers: `sendGetRequestWithExtraHeaders(...)` or `sendGetRequestWithParametersAndExtraHeaders(...)`
5. Add assertions using `SoftAssertionUtil`.
6. For pure API scenarios, remove UI steps and cookie-extraction dependencies.

## 7) Reporting

After successful `mvn clean verify`, check:

- API JSON report: `target/cucumber-reports/API-Cucumber.json`
- API HTML report: `target/cucumber-html-api`
- Masterthought report: `target/cucumber-html-reports`

## 8) Troubleshooting

- No scenarios executed:
  - Verify tag expression in `-Dcucumber.filter.tags`.
  - Ensure scenarios are under `src/test/resources/features/api`.

- Internal API URL looks wrong:
  - Check `api.base.url` in environment properties.
  - Check endpoint key/value in `api.properties`.

- Auth/session issues in UI-login API flow:
  - Ensure login steps run before API steps.
  - Ensure cookies are extracted and stored in `ApiAuthContext`.

- Missing report:
  - Use `mvn clean verify` (not only `mvn test`).
