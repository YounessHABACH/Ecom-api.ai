Feature: Categories

  Scenario: Creating a category returns it and stores it
    When I create a category with this body:
      """
      {"name": "Test Books", "slug": "test-books", "description": "Paper and ink"}
      """
    Then the resource is created
    And the response field "name" is "Test Books"
    And the response field "slug" is "test-books"
    And the response field "description" is "Paper and ink"
    And the location points to the created category
    And the created category can be read back with name "Test Books"

  Scenario: A category needs no description
    When I create a category with this body:
      """
      {"name": "Test Plain", "slug": "test-plain"}
      """
    Then the resource is created
    And the created category can be read back with name "Test Plain"

  Scenario Outline: A category with invalid data is rejected
    When I create a category with this body:
      """
      <body>
      """
    Then the request is rejected as invalid
    And the invalid fields are:
      | <field> |

    Examples:
      | body                                          | field |
      | {"slug": "ok-slug"}                           | name  |
      | {"name": "   ", "slug": "ok-slug"}            | name  |
      | {"name": "Ok name"}                           | slug  |
      | {"name": "Ok name", "slug": "Not A Slug"}     | slug  |
      | {"name": "Ok name", "slug": "-leading-dash"}  | slug  |
      | {"name": "Ok name", "slug": "double--dash"}   | slug  |
      | {"name": "Ok name", "slug": "UPPER"}          | slug  |

  Scenario: A category with every field invalid lists all of them
    When I create a category with this body:
      """
      {"name": "", "slug": "Bad Slug"}
      """
    Then the request is rejected as invalid
    And the invalid fields are:
      | name |
      | slug |

  Scenario: A name longer than 100 characters is rejected
    When I create a category with this body:
      """
      {"name": "xxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxxx", "slug": "long-name"}
      """
    Then the request is rejected as invalid
    And the invalid fields are:
      | name |

  Scenario: A malformed body is rejected
    When I create a category with this body:
      """
      {"name": "Broken
      """
    Then the request is rejected as invalid
    And the error message is "Malformed request body"

  Scenario: A category cannot reuse an existing name
    Given category 100 is named "Test Gadgets" with slug "test-gadgets"
    When I create a category with this body:
      """
      {"name": "Test Gadgets", "slug": "another-slug"}
      """
    Then the request conflicts with existing data
    And the error message is "Category with name 'Test Gadgets' already exists"

  Scenario: A category cannot reuse an existing slug
    Given category 100 is named "Test Gadgets" with slug "test-gadgets"
    When I create a category with this body:
      """
      {"name": "Another name", "slug": "test-gadgets"}
      """
    Then the request conflicts with existing data
    And the error message is "Category with slug 'test-gadgets' already exists"

  Scenario: Getting a category returns its data
    When I get category 100
    Then the request succeeds
    And the response field "name" is "Test Gadgets"
    And the response field "slug" is "test-gadgets"
    And the response field "description" is "Holds every test product"
    And the response field "id" is the number 100

  Scenario: Getting an unknown category
    When I get category 999999
    Then the resource is not found
    And the error message is "Category with id 999999 was not found"
    And the error path is "/api/v1/categories/999999"

  Scenario: Getting a category with a non numeric id
    When I get the category with the id "abc"
    Then the request is rejected as invalid
    And the error message is "Invalid value for parameter 'id'"

  Scenario: Listing categories includes the demo categories
    When I list the categories
    Then the request succeeds
    And the listed categories include 100 and 101
    And the listed categories are ordered by id

  Scenario: Listing categories one per page
    When I list the categories on page 0 with 1 category per page
    Then the request succeeds
    And the page holds 1 category

  Scenario: Listing categories sorted by name descending
    When I list the categories sorted by "name,desc"
    Then the request succeeds
    And the listed category names are in descending order

  Scenario: Replacing a category changes all its fields
    Given category 101 is named "Test Empty Category" with slug "test-empty-category"
    When I replace category 101 with this body:
      """
      {"name": "Renamed Empty", "slug": "renamed-empty", "description": "New text"}
      """
    Then the request succeeds
    And the response field "name" is "Renamed Empty"
    And category 101 is named "Renamed Empty" with slug "renamed-empty"
    And category 101 has the description "New text"

  Scenario: A category can be replaced keeping its own name and slug
    When I replace category 101 with this body:
      """
      {"name": "Test Empty Category", "slug": "test-empty-category", "description": "Only the text changes"}
      """
    Then the request succeeds
    And category 101 has the description "Only the text changes"

  Scenario: Replacing a category with invalid data
    When I replace category 101 with this body:
      """
      {"name": "", "slug": "Bad Slug"}
      """
    Then the request is rejected as invalid
    And the invalid fields are:
      | name |
      | slug |
    And category 101 is named "Test Empty Category" with slug "test-empty-category"

  Scenario: Replacing an unknown category
    When I replace category 999999 with this body:
      """
      {"name": "Ghost", "slug": "ghost"}
      """
    Then the resource is not found
    And the error message is "Category with id 999999 was not found"

  Scenario: A category cannot take the name of another category
    When I replace category 101 with this body:
      """
      {"name": "Test Gadgets", "slug": "test-empty-category"}
      """
    Then the request conflicts with existing data
    And the error message is "Category with name 'Test Gadgets' already exists"
    And category 101 is named "Test Empty Category" with slug "test-empty-category"

  Scenario: A category cannot take the slug of another category
    When I replace category 101 with this body:
      """
      {"name": "Test Empty Category", "slug": "test-gadgets"}
      """
    Then the request conflicts with existing data
    And the error message is "Category with slug 'test-gadgets' already exists"
    And category 101 is named "Test Empty Category" with slug "test-empty-category"

  Scenario: Deleting a category without products
    Given category 101 is named "Test Empty Category" with slug "test-empty-category"
    When I delete category 101
    Then the request succeeds without content
    And category 101 no longer exists

  Scenario: A category that still has products cannot be deleted
    When I delete category 100
    Then the request is rejected because of a business rule
    And the error message is "Category 100 still has products; move or delete them first"
    And category 100 still exists

  Scenario: Deleting an unknown category
    When I delete category 999999
    Then the resource is not found
    And the error message is "Category with id 999999 was not found"
