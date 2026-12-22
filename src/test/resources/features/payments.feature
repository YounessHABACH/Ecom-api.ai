Feature: Payments

  Scenario: Getting the payment of an order
    When I get the payment of order 101
    Then the request succeeds
    And the response field "paymentStatus" is "COMPLETED"
    And the payment is paid by "CREDIT_CARD" for 79.99

  Scenario: An order without payment is not found
    When I get the payment of order 999
    Then the resource is not found
    And the error message is "Payment for order 999 was not found"

  Scenario: A non numeric order id is rejected
    When I get the payment of order "abc"
    Then the request is rejected as invalid

  Scenario Outline: A pending payment can be settled
    Given the payment of order 100 is "PENDING"
    When I set the payment of order 100 to "<status>"
    Then the request succeeds
    And the response field "paymentStatus" is "<status>"
    And the payment of order 100 is "<status>"

    Examples:
      | status    |
      | COMPLETED |
      | FAILED    |

  Scenario: A settled payment cannot be settled again
    Given the payment of order 101 is "COMPLETED"
    When I set the payment of order 101 to "FAILED"
    Then the request is rejected because of a business rule
    And the error message is "Cannot change payment of order 101 from COMPLETED to FAILED"
    And the payment of order 101 is "COMPLETED"

  Scenario: A completed payment cannot be set to completed again
    When I set the payment of order 101 to "COMPLETED"
    Then the request is rejected because of a business rule
    And the payment of order 101 is "COMPLETED"

  Scenario: A failed payment is final
    Given I set the payment of order 100 to "FAILED"
    When I set the payment of order 100 to "COMPLETED"
    Then the request is rejected because of a business rule
    And the error message is "Cannot change payment of order 100 from FAILED to COMPLETED"
    And the payment of order 100 is "FAILED"

  Scenario Outline: A payment cannot be refunded directly
    When I set the payment of order <id> to "REFUNDED"
    Then the request is rejected because of a business rule
    And the error message is "Payments are refunded by cancelling the order"
    And the payment of order <id> is "<current>"

    Examples:
      | id  | current   |
      | 100 | PENDING   |
      | 101 | COMPLETED |

  Scenario: A payment cannot go back to pending
    When I set the payment of order 101 to "PENDING"
    Then the request is rejected because of a business rule
    And the payment of order 101 is "COMPLETED"

  Scenario: A refunded payment cannot change
    Given order 105 is "CANCELLED"
    And the payment of order 105 is "REFUNDED"
    When I set the payment of order 105 to "COMPLETED"
    Then the request is rejected because of a business rule
    And the error message is "Order 105 is cancelled; its payment can no longer change"
    And the payment of order 105 is "REFUNDED"

  Scenario: The payment of a cancelled order cannot be settled
    Given the payment of order 100 is "PENDING"
    And I change the status of order 100 to "CANCELLED"
    When I set the payment of order 100 to "COMPLETED"
    Then the request is rejected because of a business rule
    And the error message is "Order 100 is cancelled; its payment can no longer change"
    And the payment of order 100 is "PENDING"

  Scenario: Cancelling an order with a completed payment refunds it
    Given the payment of order 101 is "COMPLETED"
    When I change the status of order 101 to "CANCELLED"
    Then the request succeeds
    And the payment of order 101 is "REFUNDED"
    And product 101 has 4 units in stock

  Scenario: Cancelling an order with a pending payment does not refund it
    When I change the status of order 100 to "CANCELLED"
    Then the request succeeds
    And the payment of order 100 is "PENDING"

  Scenario: A payment status update without status is rejected
    When I send this payment status for order 100:
      """
      {}
      """
    Then the request is rejected as invalid
    And the invalid fields are:
      | status |
    And the payment of order 100 is "PENDING"

  Scenario: A payment status update with null status is rejected
    When I send this payment status for order 100:
      """
      { "status": null }
      """
    Then the request is rejected as invalid
    And the invalid fields are:
      | status |

  Scenario: An unknown payment status is rejected
    When I set the payment of order 100 to "PAID"
    Then the request is rejected as invalid
    And the error message is "Malformed request body"
    And the payment of order 100 is "PENDING"

  Scenario: A malformed payment status body is rejected
    When I send this payment status for order 100:
      """
      not json
      """
    Then the request is rejected as invalid
    And the error message is "Malformed request body"

  Scenario: Settling the payment of an unknown order is not found
    When I set the payment of order 999 to "COMPLETED"
    Then the resource is not found
    And the error message is "Payment for order 999 was not found"

  Scenario: Refunding the payment of an unknown order is not found
    When I set the payment of order 999 to "REFUNDED"
    Then the resource is not found
