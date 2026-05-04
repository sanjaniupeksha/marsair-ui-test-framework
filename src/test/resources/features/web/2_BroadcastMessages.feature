Feature: BroadCastMessages

#  Background:
#    Given user navigates to BroadcastMessages screen and click Create Broadcast Message

  @Sanity
  Scenario: Verify Broadcast Messages page is loading
    Given user navigates to BroadcastMessages screen and click Create Broadcast Message
    Then  Header navigation and cancel button should take user back to landing page

  #@Sanity
  Scenario Outline: Verify creation of a new broadcast message
    Given user clicks on Create Broadcast Message button
    When  user enter <Title> title and <Content> content and select users <Users> for the broadcast message
    Then  user should be able to see a success message
    And   verify user has created a broadcast message
    And   user should see the sent message details added in the broadcast messages table
    And   user should receive a web push notification
    Examples:
      | Title              | Content                       | Users                          |
      | Title_BroadCastMsg | Message Content by Automation | testuserabc1,Sophie,Dave,Sammy |

  @Sanity
  Scenario Outline: Verify creation of a new broadcast message with images
    Given user clicks on Create Broadcast Message button
    When  user enter <Title> title and <Content> content and select users <Users> for the broadcast message
    Then  upload attachments section should display correct text fields
    When  user uploads test images to the broadcast message
    Then  user should be able to see a success message
    And   verify user has created a broadcast message
    And   user should see the sent message details added in the broadcast messages table
    And   user should receive a web push notification
    Examples:
      | Title                   | Content                           | Users             |
      | Title_BroadCastWithImgs | Message with Images by Automation | Sophie,Dave,Sammy |



