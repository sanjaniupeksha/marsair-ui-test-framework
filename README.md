# MarsAir Java Automation

Java + Maven UI automation framework using Cucumber, TestNG, and Selenium.

## Current Scope
- Single runner: `com.ma.runners.UICucumberTestRunner`
- Web feature set only: `src/test/resources/features/web/MarsAirTicketBooking.feature`
- Environment configs:
  - `src/test/resources/config/sit.properties`
  - `src/test/resources/config/uat.properties`

## Tech Stack
- Java 11, Maven
- Cucumber + TestNG
- Selenium WebDriver 4 + WebDriverManager
- Log4j2 + SLF4J

## Run Commands

Use `mvn clean verify` to execute tests and generate the Masterthought HTML report.

```powershell
# Default run from testng.xml
mvn clean verify

# Run with explicit runtime parameters
mvn clean verify -Dtest=UICucumberTestRunner -Denvironment=sit -Dbrowser=chrome -Dheadless=false '-Dcucumber.filter.tags=@Regression'

## Reporting and Outputs

| Output | Location |
|---|---|
| Masterthought HTML report | `target/cucumber-html-reports/` |
| Cucumber JSON | `target/cucumber-reports/UI-Cucumber.json` |
| Screenshots | `target/screenshots/` |
| Surefire reports | `target/surefire-reports/` |
