Feature: MarsAir Web Application

  Background: User navigates to the MarsAir home page
    Given The user navigates to the MarsAir home page

  @Sanity
  Scenario: Verify MarsAir page loaded correctly
    And The user should see the MarsAir logo with heading text "Welcome to MarsAir!"
    And  The user should see the subheading text "Book a ticket to the red planet now!"
    Then the user should see a "Departing" dropdown containing all months
      | Select...                     |
      | July                          |
      | December                      |
      | July (next year)              |
      | December (next year)          |
      | July (two years from now)     |
      | December (two years from now) |
    Then  the user should see a "Returning" dropdown containing all months
      | Select...                     |
      | July                          |
      | December                      |
      | July (next year)              |
      | December (next year)          |
      | July (two years from now)     |
      | December (two years from now) |
    Then User should see a "Promotional Code" text field with search button


  @Regression
  Scenario Outline: verify bookings with valid booking schedules with 1 year apart
    When  The user selects departure date <Departure Date> and return date <Return Date> and <PromoCode> PromoCode
    And   The user clicks on the search button
    Then  The user should see <SearchResultMessage> search result message
    Examples:
      | Departure Date | Return Date                   | PromoCode | SearchResultMessage                                |
      | July           | December (two years from now) | Empty     | Seats available! Call now on 0800 MARSAIR to book! |
      | July           | July (next year)              | Empty     | Seats available! Call now on 0800 MARSAIR to book! |
# As per spec message is to be "Seats available! Call 0800 MARSAIR to book!"
#      | July           | December (two years from now) | Empty     | Seats available! Call 0800 MARSAIR to book! |
#      | July           | July (next year)              | Empty     | Seats available! Call 0800 MARSAIR to book! |

  @Regression
  Scenario Outline: Verify bookings with invalid return date less than 1 year from departure
    When  The user selects departure date <Departure Date> and return date <Return Date> and <PromoCode> PromoCode
    And   The user clicks on the search button
    Then  The user should see <SearchResultMessage> search result message
    Examples:
      | Departure Date | Return Date | PromoCode | SearchResultMessage                                             |
      | July           | July        | Empty     | Unfortunately, this schedule is not possible. Please try again. |
      | July           | December    | Empty     | Unfortunately, this schedule is not possible. Please try again. |

  @Regression
  Scenario Outline:  Verify bookings with Promotional Code
    When  The user selects departure date <Departure Date> and return date <Return Date> and <PromoCode> PromoCode
    And   The user clicks on the search button
    Then  The user should see <SearchResultMessage> search result message for <validity> PromoCode <PromoCode>
    Examples:
      | Departure Date | Return Date | PromoCode   | SearchResultMessage                                          | validity |
      | July           | July        | AF3-FJK-418 | Promotional code {promoCode} used: {discount}% discount!” message | valid    |
      | July           | December    | 444         | Sorry, code {promoCode} is not valid                              | invalid  |

  @Regression
  #better if can mark these fields as Mandatory fields in the UI and then we can validate the error message for mandatory fields.
  Scenario Outline: Search tickets with departure as <Departure Date> and return as <Return Date>
    When  The user selects departure date <Departure Date> and return date <Return Date> and <PromoCode> PromoCode
    And   The user clicks on the search button
    Then  The user should see <SearchResultMessage> search result message
    Examples:
      | Departure Date | Return Date      | PromoCode | SearchResultMessage                            |
      | July           | Empty            | Empty     | Please select a return date!.                  |
      | Empty          | July (next year) | Empty     | Please select a Depature date!                 |
      | Empty          | Empty            | Empty     | Please select a Depature date and return date! |


