@plant @plant-api
Feature: Admin Plant Management API

  Background:
    Given admin is authenticated for the Plant API

  @PLT-API-001
  Scenario: Accept the maximum plant price
    Given a main category "Garden" with sub-category "Herbs" exists for Plant API
    And no plant named "Basil" exists via Plant API
    When admin sends POST plant with name "Basil", category "Herbs", price 10000 and quantity 5
    Then plant API response status should be 201
    And plant API response success should be true
    And plant API response message should be "Plant created successfully"
    And plant API response data.price should equal 10000.0

  @PLT-API-002
  Scenario: Reject a price one cent above the limit
    Given a main category "Garden" with sub-category "Herbs" exists for Plant API
    When admin sends POST plant with name "Basil", category "Herbs", price 10000.01 and quantity 5
    Then plant API response status should be 400
    And plant API response success should be false
    And plant API response error for "price" should be "Price cannot exceed 10000.00"

  @PLT-API-003
  Scenario: Accept trailing zeros in the price
    Given a main category "Garden" with sub-category "Herbs" exists for Plant API
    And no plant named "Basil" exists via Plant API
    When admin sends POST plant with raw price "10.500" and quantity "5" for name "Basil" in category "Herbs"
    Then plant API response status should be 201
    And plant API response success should be true
    And plant API response data.price should equal 10.5

  @PLT-API-004
  Scenario: Reject three significant decimal places
    Given a main category "Garden" with sub-category "Herbs" exists for Plant API
    When admin sends POST plant with name "Basil", category "Herbs", price 10.501 and quantity 5
    Then plant API response status should be 400
    And plant API response success should be false
    And plant API response error for "price" should be "Price can have at most 2 decimal places"

  @PLT-API-005
  Scenario: Reject a zero price
    Given a main category "Garden" with sub-category "Herbs" exists for Plant API
    When admin sends POST plant with name "Basil", category "Herbs", price 0 and quantity 5
    Then plant API response status should be 400
    And plant API response success should be false
    And plant API response error for "price" should be "Price must be greater than 0"

  @PLT-API-006
  Scenario: Accept numeric text for price and quantity
    Given a main category "Garden" with sub-category "Herbs" exists for Plant API
    And no plant named "Basil" exists via Plant API
    When admin sends POST plant with text price "7.00" and text quantity "3" for name "Basil" in category "Herbs"
    Then plant API response status should be 201
    And plant API response success should be true
    And plant API response data.price should equal 7.0
    And plant API response data.quantity should equal 3

  @PLT-API-007
  Scenario: Reject a fractional stock quantity
    Given a main category "Garden" with sub-category "Herbs" exists for Plant API
    When admin sends POST plant with name "Basil", category "Herbs", price 12.5 and raw quantity "2.5"
    Then plant API response status should be 400
    And plant API response success should be false
    And plant API response error for "quantity" should be "Quantity must be a whole number"

  @PLT-API-008
  Scenario: Reject negative stock
    Given a main category "Garden" with sub-category "Herbs" exists for Plant API
    When admin sends POST plant with name "Basil", category "Herbs", price 12.5 and raw quantity "-1"
    Then plant API response status should be 400
    And plant API response success should be false
    And plant API response error for "quantity" should be "Quantity cannot be negative"

  @PLT-API-009
  Scenario: Require a sub-category for a plant
    Given a main category "Garden" with sub-category "Herbs" exists for Plant API
    When admin sends POST plant with name "Basil", category "Garden", price 12.5 and quantity 5
    Then plant API response status should be 400
    And plant API response success should be false
    And plant API response body should contain "Category must be a sub-category"

  @PLT-API-010
  Scenario: Reject a duplicate plant name across categories
    Given a main category "Garden" with sub-category "Herbs" exists for Plant API
    And a main category "Patio" with sub-category "Succulents" exists for Plant API
    And a plant "Basil" exists in sub-category "Succulents" via Plant API
    When admin sends POST plant with name "bASIL", category "Herbs", price 12.5 and quantity 5
    Then plant API response status should be 409
    And plant API response success should be false
    And plant API response body should contain "Plant name already exists"

  @PLT-API-011
  Scenario: Filter plant list by a main category
    Given a main category "Garden" with sub-category "Herbs" exists for Plant API
    And a sub-category "Bulbs" exists under "Garden" for Plant API
    And a main category "Patio" with sub-category "Succulents" exists for Plant API
    And a plant "Basil" exists in sub-category "Herbs" via Plant API
    And a plant "Lily" exists in sub-category "Bulbs" via Plant API
    And a plant "Aloe" exists in sub-category "Succulents" via Plant API
    When admin sends GET plants filtered by category "Garden"
    Then plant API response status should be 200
    And plant API response success should be true
    And plant API list should contain "Basil" and "Lily"
    And plant API list should not contain "Aloe"

  @PLT-API-012
  Scenario: Return plants in default name order
    Given a main category "Garden" with sub-category "Herbs" exists for Plant API
    And plants "Zinnia", "Aloe", "Basil" exist in sub-category "Herbs" in that order via Plant API
    When admin sends GET plants with no query parameters
    Then plant API response status should be 200
    And plant API response success should be true
    And plants should appear in order "Aloe", "Basil", "Zinnia"

  @PLT-API-013
  Scenario: Update a plant and retain its identity
    Given a main category "Garden" with sub-category "Herbs" exists for Plant API
    And no plant named "Sage" exists via Plant API
    And a plant "Mint" exists in sub-category "Herbs" via Plant API
    When admin sends PUT to update plant "Mint" to name "Sage", category "Herbs", price 8.50 and quantity 4
    Then plant API response status should be 200
    And plant API response success should be true
    And plant API response message should be "Plant updated successfully"
    And plant API response data.id should match updated plant "Mint"
    And plant API response data.name should be "Sage"
    And plant API response data.quantity should equal 4
    And plant API response data.lowStock should be true

  @PLT-API-014
  Scenario: Remove an unused plant
    Given a main category "Garden" with sub-category "Herbs" exists for Plant API
    And a plant "Parsley" exists in sub-category "Herbs" via Plant API
    When admin sends DELETE for plant "Parsley"
    Then plant API response status should be 200
    And plant API response success should be true
    And plant API response message should be "Plant deleted successfully"
    And subsequent GET for deleted plant "Parsley" should return 404

  @PLT-API-015
    Scenario: Protect a plant with a sales record
      Given admin is authenticated for the Plant API
      And a main category "Herbs" with sub-category "MintSub" exists for Plant API
      And a plant "MintProtected" exists in sub-category "MintSub" via Plant API
      And a sale exists for plant "MintProtected" with quantity 1 via Plant API
      When admin sends DELETE for plant "MintProtected"
      Then plant API response status should be 409
      And plant API response success should be false
      And plant API response message should be "Plant cannot be deleted because it has sales records."
      And subsequent GET for deleted plant "MintProtected" should return 200