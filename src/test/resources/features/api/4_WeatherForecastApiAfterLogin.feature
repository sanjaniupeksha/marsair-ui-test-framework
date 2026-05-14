@Sanity @API
Feature: Weather forecast API after UI login

  Scenario Outline: Login to IOMS and compare 2hr weather forecast with NEA for Ang Mo Kio
    Given I navigate to IOMS Web Application with title "IOMS" as a valid user
    And I click the button "Login With W.O.G"
    When I extract session cookies for API calls
    And I send a GET request to ioms weather API "weather.forecast.2hr"
    And I send a GET request to external weather API "external.api.nea.forecast.2hr"
    And the weather forecast for area <Area> should match between internal and external APIs
    Examples:
      | Area       |
      | Ang Mo Kio |

