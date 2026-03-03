Feature: Sample UI feature

Feature: BroadCastMessages

  @Sanity
  Scenario: Verify Broadcast Messages page is loading
    Given user navigates to BroadcastMessages screen and click Create Broadcast Message
    Then  Header navigation and cancel button should take user back to landing page

  @Sanity
  Scenario Outline: Verify creation of a new broadcast message
    Given user clicks on Create Broadcast Message button
    When  user enter <Title> title and <Content> content and select users <Users> for the broadcast message
    And  user should be able to see a success message
    Given user has created a broadcast message
    Then  user should see the sent message details added in the broadcast messages table
    Then  user should be receive a web push notification
    Examples:
      | Title              | Content                       | Users                           |
      | Title_BroadCastMsg | Message Content by Automation | testuserabc1,Sophie,Tommy,Sammy |


