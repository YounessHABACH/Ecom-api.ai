Feature: Customers

  Scenario: Registering a customer returns it with its location and it can be read back
    When I register a customer with this body:
      """
      {
        "firstName": "Carol",
        "lastName": "Newbie",
        "email": "carol.newbie@test.example",
        "phone": "+1-202-555-0199",
        "address": "9 Fresh Road"
      }
      """
    Then the resource is created
    And the location points to the created customer
    And the response field "firstName" is "Carol"
    And the response field "email" is "carol.newbie@test.example"
    And the response field "phone" is "+1-202-555-0199"
    And the response field "address" is "9 Fresh Road"
    And the created customer can be read back with email "carol.newbie@test.example"

  Scenario: Phone and address are optional when registering
    When I register a customer with this body:
      """
      { "firstName": "Dan", "lastName": "Minimal", "email": "dan.minimal@test.example" }
      """
    Then the resource is created
    And the created customer can be read back with email "dan.minimal@test.example"

  Scenario: Registering with an email that is already used is a conflict
    Given customer 100 is registered with email "alice.buyer@test.example"
    When I register a customer with this body:
      """
      { "firstName": "Other", "lastName": "Alice", "email": "alice.buyer@test.example" }
      """
    Then the request conflicts with existing data
    And the error message is "Customer with email 'alice.buyer@test.example' already exists"

  Scenario: A customer body with several invalid fields reports every one of them
    When I register a customer with this body:
      """
      { "firstName": "", "lastName": "   ", "email": "not-an-email" }
      """
    Then the request is rejected as invalid
    And the error message is "Validation failed"
    And the invalid fields are:
      | firstName |
      | lastName  |
      | email     |

  Scenario: A customer body without any field is rejected
    When I register a customer with this body:
      """
      {}
      """
    Then the request is rejected as invalid
    And the invalid fields are:
      | firstName |
      | lastName  |
      | email     |

  Scenario Outline: A customer value that is too long is rejected
    When I register a customer with this body:
      """
      { "firstName": "<firstName>", "lastName": "Long", "email": "<email>", "phone": "<phone>" }
      """
    Then the request is rejected as invalid
    And the invalid fields are:
      | <field> |

    Examples:
      | field     | firstName                                                                                              | email                    | phone                  |
      | firstName | AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA | long.name@test.example   | 123                    |
      | phone     | Ok                                                                                                     | long.phone@test.example  | 1234567890123456789012 |

  Scenario: A malformed customer body is rejected
    When I register a customer with this body:
      """
      { "firstName": "Broken",
      """
    Then the request is rejected as invalid
    And the error message is "Malformed request body"

  Scenario: Getting a customer returns its details
    When I get customer 100
    Then the request succeeds
    And the response field "firstName" is "Alice"
    And the response field "lastName" is "Buyer"
    And the response field "email" is "alice.buyer@test.example"
    And the response field "phone" is "+1-202-555-0100"
    And the response field "address" is "1 Test Street, Testville"

  Scenario: Getting an unknown customer is not found
    When I get customer 999999
    Then the resource is not found
    And the error message is "Customer with id 999999 was not found"
    And the error path is "/api/v1/customers/999999"

  Scenario: A customer id that is not a number is rejected
    When I get the customer with id "abc"
    Then the request is rejected as invalid
    And the error message is "Invalid value for parameter 'id'"

  Scenario: Listing customers returns a page with the demo customers
    When I list the customers on page 0 with size 1000
    Then the request succeeds
    And the page contains the customer with email "alice.buyer@test.example"
    And the page contains the customer with email "bob.newcomer@test.example"

  Scenario: Listing customers honours the page size
    When I list the customers on page 0 with size 1
    Then the request succeeds
    And the page contains 1 customers
    And there are at least 2 customers in total

  Scenario: Replacing a customer changes all its data
    Given customer 101 is registered with email "bob.newcomer@test.example"
    When I replace customer 101 with this body:
      """
      {
        "firstName": "Robert",
        "lastName": "Renamed",
        "email": "robert.renamed@test.example",
        "phone": "+1-202-555-0101",
        "address": "2 New Street"
      }
      """
    Then the request succeeds
    And the response field "firstName" is "Robert"
    And the response field "email" is "robert.renamed@test.example"
    And customer 101 is now named "Robert" "Renamed"
    And customer 101 now has email "robert.renamed@test.example"

  Scenario: A customer can be replaced keeping its own email
    When I replace customer 101 with this body:
      """
      { "firstName": "Bobby", "lastName": "Newcomer", "email": "bob.newcomer@test.example" }
      """
    Then the request succeeds
    And customer 101 is now named "Bobby" "Newcomer"
    And customer 101 now has email "bob.newcomer@test.example"

  Scenario: Replacing a customer with the email of another customer is a conflict
    When I replace customer 101 with this body:
      """
      { "firstName": "Bob", "lastName": "Newcomer", "email": "alice.buyer@test.example" }
      """
    Then the request conflicts with existing data
    And the error message is "Customer with email 'alice.buyer@test.example' already exists"
    And customer 101 now has email "bob.newcomer@test.example"

  Scenario: Replacing a customer with invalid data is rejected and changes nothing
    When I replace customer 101 with this body:
      """
      { "firstName": "", "lastName": "Newcomer", "email": "bad" }
      """
    Then the request is rejected as invalid
    And the invalid fields are:
      | firstName |
      | email     |
    And customer 101 is now named "Bob" "Newcomer"

  Scenario: Replacing an unknown customer is not found
    When I replace customer 999999 with this body:
      """
      { "firstName": "Ghost", "lastName": "User", "email": "ghost@test.example" }
      """
    Then the resource is not found
    And the error message is "Customer with id 999999 was not found"

  Scenario: Deleting a customer who never ordered removes it
    When I delete customer 101
    Then the request succeeds without content
    And customer 101 no longer exists

  Scenario: A customer with orders cannot be deleted
    Given customer 100 owns order 100
    When I delete customer 100
    Then the request is rejected because of a business rule
    And the error message is "Customer 100 has orders and cannot be deleted"
    And customer 100 still exists

  Scenario: Deleting an unknown customer is not found
    When I delete customer 999999
    Then the resource is not found
    And the error message is "Customer with id 999999 was not found"
