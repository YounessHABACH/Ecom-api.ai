Feature: Products

  Scenario: Creating a product returns it with its location and stores it
    When I create a product with this body:
      """
      { "name": "New Headset", "description": "Wireless", "price": 59.90, "sku": "NEW-HEAD-1",
        "stockQuantity": 7, "categoryId": 100 }
      """
    Then the resource is created
    And the location points to the created product
    And the response field "name" is "New Headset"
    And the response field "sku" is "NEW-HEAD-1"
    And the response field "categoryName" is "Test Gadgets"
    And the response field "stockQuantity" is the number 7
    And the product in the response is active
    And the product price is 59.90
    And fetching that product again returns the name "New Headset"

  Scenario: A product created with active false stays inactive
    When I create a product with this body:
      """
      { "name": "Hidden", "price": 1.00, "sku": "HIDDEN-1", "stockQuantity": 0, "active": false, "categoryId": 100 }
      """
    Then the resource is created
    And the product in the response is inactive
    And the response field "stockQuantity" is the number 0

  Scenario: A product body with several invalid fields reports every one of them
    When I create a product with this body:
      """
      { "name": "", "price": 0, "sku": "", "stockQuantity": -1 }
      """
    Then the request is rejected as invalid
    And the error message is "Validation failed"
    And the invalid fields are:
      | name          |
      | price         |
      | sku           |
      | stockQuantity |
      | categoryId    |

  Scenario: A product price with too many decimals is rejected
    When I create a product with this body:
      """
      { "name": "Precise", "price": 1.999, "sku": "PRECISE-1", "stockQuantity": 1, "categoryId": 100 }
      """
    Then the request is rejected as invalid
    And the invalid fields are:
      | price |

  Scenario: A product body that is not valid JSON is rejected
    When I create a product with this body:
      """
      { "name": 
      """
    Then the request is rejected as invalid

  Scenario: A product cannot be created in an unknown category
    When I create a product with this body:
      """
      { "name": "Orphan", "price": 5.00, "sku": "ORPHAN-1", "stockQuantity": 1, "categoryId": 999999 }
      """
    Then the resource is not found
    And the error message is "Category with id 999999 was not found"

  Scenario: A product cannot reuse the sku of another product
    When I create a product with this body:
      """
      { "name": "Clone", "price": 5.00, "sku": "TEST-MOU-100", "stockQuantity": 1, "categoryId": 100 }
      """
    Then the request conflicts with existing data
    And the error message is "Product with sku 'TEST-MOU-100' already exists"

  Scenario: Getting a product returns its details
    When I get product 100
    Then the request succeeds
    And the response field "name" is "Test Mouse"
    And the response field "sku" is "TEST-MOU-100"
    And the response field "categoryName" is "Test Gadgets"
    And the response field "stockQuantity" is the number 10
    And the product price is 24.99

  Scenario: Getting an unknown product fails
    When I get product 999999
    Then the resource is not found
    And the error message is "Product with id 999999 was not found"
    And the error path is "/api/v1/products/999999"

  Scenario: A product id that is not a number is rejected
    When I get product "abc"
    Then the request is rejected as invalid

  Scenario: Listing the products of a category returns them ordered by id
    When I list the products with query "categoryId=100"
    Then the request succeeds
    And the listed product ids are:
      | 100 |
      | 101 |
      | 102 |
    And every listed product is in category 100

  Scenario: Listing only active products hides deactivated ones
    When I list the products with query "categoryId=100&activeOnly=true"
    Then the request succeeds
    And the listed product ids are:
      | 100 |
      | 101 |
    And every listed product is active

  Scenario: Listing all active products never returns the inactive demo product
    When I list the products with query "activeOnly=true&size=100"
    Then the request succeeds
    And every listed product is active

  Scenario: Listing products of a category without products is empty
    When I list the products with query "categoryId=101"
    Then the request succeeds
    And the product list has 0 products on the page

  Scenario: Listing products is paginated
    When I list the products with query "categoryId=100&size=2&page=1"
    Then the request succeeds
    And the listed product ids are:
      | 102 |

  Scenario: Listing products can be sorted descending
    When I list the products with query "categoryId=100&sort=id,desc"
    Then the request succeeds
    And the listed product ids are:
      | 102 |
      | 101 |
      | 100 |

  Scenario: A malformed list filter is rejected
    When I list the products with query "categoryId=abc"
    Then the request is rejected as invalid

  Scenario: Replacing a product changes its data and keeps it readable
    When I replace product 101 with this body:
      """
      { "name": "Renamed Keyboard", "description": "Updated", "price": 89.50, "sku": "TEST-KEY-101",
        "stockQuantity": 3, "categoryId": 100 }
      """
    Then the request succeeds
    And the response field "name" is "Renamed Keyboard"
    And the product price is 89.50
    And product 101 is named "Renamed Keyboard"
    And product 101 has 3 units in stock

  Scenario: Replacing a product can move it to another category
    When I replace product 100 with this body:
      """
      { "name": "Test Mouse", "price": 24.99, "sku": "TEST-MOU-100", "stockQuantity": 10, "categoryId": 101 }
      """
    Then the request succeeds
    And the response field "categoryName" is "Test Empty Category"
    And product 100 is in category 101

  Scenario: Replacing a product without the active flag leaves it unchanged
    Given product 102 is inactive
    When I replace product 102 with this body:
      """
      { "name": "Test Webcam", "price": 49.99, "sku": "TEST-CAM-102", "stockQuantity": 20, "categoryId": 100 }
      """
    Then the request succeeds
    And product 102 is now inactive

  Scenario: Replacing a product with active true reactivates it
    Given product 102 is inactive
    When I replace product 102 with this body:
      """
      { "name": "Test Webcam", "price": 49.99, "sku": "TEST-CAM-102", "stockQuantity": 20, "active": true, "categoryId": 100 }
      """
    Then the request succeeds
    And product 102 is now active

  Scenario: A product can keep its own sku when it is replaced
    When I replace product 100 with this body:
      """
      { "name": "Test Mouse v2", "price": 25.00, "sku": "TEST-MOU-100", "stockQuantity": 10, "categoryId": 100 }
      """
    Then the request succeeds
    And product 100 is named "Test Mouse v2"

  Scenario: Replacing a product with the sku of another product conflicts
    When I replace product 100 with this body:
      """
      { "name": "Test Mouse", "price": 24.99, "sku": "TEST-KEY-101", "stockQuantity": 10, "categoryId": 100 }
      """
    Then the request conflicts with existing data
    And the error message is "Product with sku 'TEST-KEY-101' already exists"
    And product 100 is named "Test Mouse"

  Scenario: Replacing a product with invalid data is rejected
    When I replace product 100 with this body:
      """
      { "name": "Test Mouse", "price": -5, "sku": "TEST-MOU-100", "stockQuantity": 10, "categoryId": 100 }
      """
    Then the request is rejected as invalid
    And the invalid fields are:
      | price |
    And product 100 is named "Test Mouse"

  Scenario: Replacing an unknown product fails
    When I replace product 999999 with this body:
      """
      { "name": "Ghost", "price": 5.00, "sku": "GHOST-1", "stockQuantity": 1, "categoryId": 100 }
      """
    Then the resource is not found
    And the error message is "Product with id 999999 was not found"

  Scenario: Moving a product to an unknown category fails
    When I replace product 100 with this body:
      """
      { "name": "Test Mouse", "price": 24.99, "sku": "TEST-MOU-100", "stockQuantity": 10, "categoryId": 999999 }
      """
    Then the resource is not found
    And the error message is "Category with id 999999 was not found"
    And product 100 is in category 100

  Scenario: Deleting a product deactivates it instead of removing it
    Given product 100 is active
    When I delete product 100
    Then the request succeeds without content
    And product 100 is now inactive
    And product 100 is named "Test Mouse"
    And product 100 has 10 units in stock

  Scenario: A deactivated product disappears from the active list
    When I delete product 101
    Then the request succeeds without content
    When I list the products with query "categoryId=100&activeOnly=true"
    Then the listed product ids are:
      | 100 |

  Scenario: Deleting an already inactive product still succeeds
    Given product 102 is inactive
    When I delete product 102
    Then the request succeeds without content
    And product 102 is now inactive

  Scenario: Deleting an unknown product fails
    When I delete product 999999
    Then the resource is not found
    And the error message is "Product with id 999999 was not found"
