Feature: Orders

  Scenario: Placing an order returns the created order with its location
    Given product 100 has 10 units in stock
    When I place an order with this body:
      """
      {
        "customerId": 100,
        "shippingAddress": "1 Test Street",
        "paymentMethod": "UPI",
        "items": [ { "productId": 100, "quantity": 2 } ]
      }
      """
    Then the resource is created
    And the location points to the created order
    And the response field "orderNumber" starts with "ORD-"
    And the response field "status" is "PENDING"

  Scenario: An order body with several invalid fields reports every one of them
    When I place an order with this body:
      """
      { "shippingAddress": "", "paymentMethod": "UPI", "items": [ { "productId": 100, "quantity": 0 } ] }
      """
    Then the request is rejected as invalid
    And the error message is "Validation failed"
    And the invalid fields are:
      | customerId        |
      | shippingAddress   |
      | items[0].quantity |

  Scenario: An unknown payment method is rejected
    When I place an order with this body:
      """
      {
        "customerId": 100,
        "shippingAddress": "1 Test Street",
        "paymentMethod": "BITCOIN",
        "items": [ { "productId": 100, "quantity": 2 } ]
      }
      """
    Then the request is rejected as invalid
    And the error message is "Malformed request body"

  Scenario: Ordering more units than the stock holds is rejected
    Given product 101 has 3 units in stock
    When I place an order with this body:
      """
      {
        "customerId": 100,
        "shippingAddress": "1 Test Street",
        "paymentMethod": "UPI",
        "items": [ { "productId": 101, "quantity": 5 } ]
      }
      """
    Then the request is rejected because of a business rule
    And the error message is "Insufficient stock for product TEST-KEY-101: requested 5, available 3"
    And the error path is "/api/v1/orders"

  Scenario: Getting an order that does not exist
    When I get order 99999
    Then the resource is not found
    And the error message is "Order with id 99999 was not found"

  Scenario: A pending order can be confirmed
    Given order 100 is "PENDING"
    When I change the status of order 100 to "CONFIRMED"
    Then the request succeeds
    And the response field "status" is "CONFIRMED"

  Scenario: A delivered order cannot go back to pending
    Given order 104 is "DELIVERED"
    When I change the status of order 104 to "PENDING"
    Then the request is rejected because of a business rule

  Scenario: Listing orders by status returns a page of summaries
    When I list the orders with status "SHIPPED"
    Then the request succeeds
    And the response field "content[0].id" is the number 103
    And the response field "page.totalElements" is the number 1

  Scenario: Listing orders with an unknown status is rejected
    When I list the orders with status "LOST"
    Then the request is rejected as invalid
    And the error message is "Invalid value for parameter 'status'"
