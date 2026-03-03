Feature: Sample API


  Scenario: Get a simple resource
    Given I send a GET request to "/"
    Then the response status should be 200