@category @category-api
Feature: Admin Category Management API

  @CAT-API-001
  Scenario: Trim a main category name before saving
    Given no main category named "Moss" exists
    When admin sends POST to create a main category named " Moss "
    Then the API response status should be 201
    And the response success should be true
    And the response message should be "Category created successfully"
    And the created category name should be "Moss" with no parent

  @CAT-API-002
  Scenario: Create a sub-category under a main category
    Given a main category "Indoor" exists
    When admin sends POST to create a sub-category named "Fern" under "Indoor"
    Then the API response status should be 201
    And the response success should be true
    And the response message should be "Category created successfully"
    And the created category name should be "Fern" with parent "Indoor"

  @CAT-API-003
  Scenario: Reject a two-character name
    When admin sends POST to create a main category named "Ab"
    Then the API response status should be 400
    And the response success should be false
    And the response message should be "Validation failed"
    And the response error for field "name" should be "Category name must be between 3 and 10 characters"

  @CAT-API-004
  Scenario: Reject an eleven-character name
    When admin sends POST to create a main category named "ABCDEFGHIJK"
    Then the API response status should be 400
    And the response success should be false
    And the response message should be "Validation failed"
    And the response error for field "name" should be "Category name must be between 3 and 10 characters"

  @CAT-API-005
  Scenario: Treat a spaces-only name as empty
    When admin sends POST to create a main category named "   "
    Then the API response status should be 400
    And the response success should be false
    And the response message should be "Validation failed"
    And the response error for field "name" should be "Category name is required"

  @CAT-API-006
  Scenario: Reject a case-insensitive sibling duplicate
    Given a main category "Indoor" exists
    And a sub-category "Herbs" exists under "Indoor"
    When admin sends POST to create a sub-category named "hERBS" under "Indoor"
    Then the API response status should be 409
    And the response success should be false
    And the response body should contain "Category name already exists"
    And "Indoor" should have exactly one sub-category named "Herbs"

  @CAT-API-007
  Scenario: Allow the same child name under another parent
    Given a main category "Indoor" exists
    And a main category "Patio" exists
    And a sub-category "Fern" exists under "Indoor"
    When admin sends POST to create a sub-category named "Fern" under "Patio"
    Then the API response status should be 201
    And the response success should be true
    And the response message should be "Category created successfully"
    And the created category name should be "Fern" with parent "Patio"

  @CAT-API-008
  Scenario: Filter the category list by parent
    Given a main category "Indoor" exists
    And a main category "Patio" exists
    And a sub-category "Fern" exists under "Indoor"
    And a sub-category "Palm" exists under "Indoor"
    And a sub-category "Aloe" exists under "Patio"
    When admin requests the category list filtered by parent "Indoor" with page 1 and size 10
    Then the API response status should be 200
    And the response success should be true
    And the response message should be "Categories retrieved successfully"
    And the returned categories should contain only "Fern" and "Palm" under "Indoor"

  @CAT-API-009
  Scenario: Exclude the current category from main-category choices
    Given a main category "Trees" exists
    And a main category "Indoor" exists
    And a sub-category "Fern" exists under "Indoor"
    When admin requests main categories excluding "Trees"
    Then the API response status should be 200
    And the response success should be true
    And the response message should be "Main categories retrieved successfully"
    And the main categories response should contain only "Indoor"

  @CAT-API-010
  Scenario: Rename a category without changing its parent
    Given a main category "Patio" exists
    And a sub-category "Leaf" exists under "Patio"
    When admin updates sub-category "Leaf" to name "Leaves" keeping parent "Patio"
    Then the API response status should be 200
    And the response success should be true
    And the response message should be "Category updated successfully"
    And the created category name should be "Leaves" with parent "Patio"
    And the returned category ID should be that of "Leaf"

  @CAT-API-011
  Scenario: Look up a category that does not exist
    When admin requests category by ID 987654
    Then the API response status should be 404
    And the response success should be false
    And the response message should be "Category not found"

  @CAT-API-012
  Scenario: Reject deletion of a parent with one child
    Given a main category "Trees" exists
    And a sub-category "Oak" exists under "Trees"
    When admin deletes category "Trees"
    Then the API response status should be 409
    And the response success should be false
    And the response message should be "Category cannot be deleted because it has 1 sub-category."
    And category "Trees" should still exist

  @CAT-API-013
  Scenario: Delete a category with no dependants
    Given a main category "Seeds" exists
    When admin deletes category "Seeds"
    Then the API response status should be 200
    And the response success should be true
    And the response message should be "Category deleted successfully"
    And the response data field should be omitted

  @CAT-API-014
  Scenario: Request the category list as a Guest
    When a guest requests the category list without a token
    Then the API response status should be 401
    And the response success should be false
    And the response message should be "Authentication required"

  @CAT-API-015
  Scenario: Request the category list as a Client
    When a client requests the category list with a client token
    Then the API response status should be 403
    And the response success should be false
    And the response message should be "You do not have permission to access this resource"