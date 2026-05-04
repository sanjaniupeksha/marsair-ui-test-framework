Feature: IOMS Login

  Background: Login to IOMS web application
    Given I navigate to IOMS Web Application with title "IOMS" as a valid user
    And  I click the button "Login With W.O.G"

  @Sanity @role:admin @regression
  Scenario: Open home page and verify title as admin user
    Then  I should be able navigate to IOMS web successfully with correct credentials
    Then  I click the sidebar and verify it is expanded and displayed

 @Sanity
  Scenario: Verify logout functionality on Sidebar
    And    I click on the logout button
    When   I click the confirm logout button
    Then   I should be able to successfully log out of IOMS web application
    And    I Should be able to login again as configured user


  @Sanity
  Scenario: Verify logout functionality on top menu
    And  I click on the second logout button on the top Menu
    When   I click the confirm logout button
    Then   I should be able to successfully log out of IOMS web application
    And    I Should be able to login again as configured user


