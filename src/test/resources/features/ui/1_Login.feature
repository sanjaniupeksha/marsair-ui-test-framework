Feature: Sample UI feature

  @Sanity
  Scenario: Open home page and verify title
    Given I navigate to IOMS Web Application with title "IOMS"
    When  I click the button "Login With W.O.G"
    Then  I should be able navigate to IOMS web successfully with correct credentials
    Then  I click the sidebar and verify it is expanded and displayed


