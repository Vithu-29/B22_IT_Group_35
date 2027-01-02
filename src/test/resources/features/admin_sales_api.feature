@sales @sales-api
Feature: Admin Sales and Inventory Restoration API

  @SAL-API-001
  Scenario: Sell two units at the current price
    Given via API a plant "Basil" exists with price 12.50 and quantity 5
    When admin sends POST sale for plant "Basil" with quantity 2
    Then sales API response status should be 201
    And sales API response success should be true
    And sales API response message should be "Sale completed successfully"
    And the created sale should have quantity 2, unitPrice 12.50, totalPrice 25.00, and customer "Admin"
    And via API plant "Basil" should have quantity 3

  @SAL-API-002
  Scenario: Sell the final available unit
    Given via API a plant "Mint" exists with price 7.00 and quantity 1
    When admin sends POST sale for plant "Mint" with quantity 1
    Then sales API response status should be 201
    And sales API response success should be true
    And the created sale should have totalPrice 7.00
    And via API plant "Mint" should have quantity 0

  @SAL-API-003
  Scenario: Reject an out-of-stock Admin sale
    Given via API a plant "Mint" exists with price 7.00 and quantity 0
    When admin sends POST sale for plant "Mint" with quantity 1
    Then sales API response status should be 409
    And sales API response success should be false
    And sales API response message should be "This plant is out of stock"
    And via API plant "Mint" should have quantity 0

  @SAL-API-004
  Scenario: Reject a quantity above current stock
    Given via API a plant "Basil" exists with price 12.50 and quantity 3
    When admin sends POST sale for plant "Basil" with quantity 4
    Then sales API response status should be 400
    And sales API response success should be false
    And sales API response error for "quantity" should be "Only 3 items available in stock"
    And via API plant "Basil" should have quantity 3

  @SAL-API-005
  Scenario: Require a plant in an Admin sale
    When admin sends POST sale without plantId and quantity 1
    Then sales API response status should be 400
    And sales API response success should be false
    And sales API response error for "plantId" should be "Plant is required"

  @SAL-API-006
  Scenario: Require a positive sale quantity
    Given via API a plant "Basil" exists with price 12.50 and quantity 5
    When admin sends POST sale for plant "Basil" with quantity 0
    Then sales API response status should be 400
    And sales API response success should be false
    And sales API response error for "quantity" should be "Quantity must be greater than 0"

  @SAL-API-007 @manual-db-dates
  Scenario: Return sale-date endpoints inclusively
    When admin sends GET sales with soldFrom "2026-11-20" and soldTo "2026-11-21"
    Then sales API response status should be 200
    And sales API response success should be true

  @SAL-API-008
  Scenario: Reject reversed sale dates
    When admin sends GET sales with soldFrom "2026-11-22" and soldTo "2026-11-21"
    Then sales API response status should be 400
    And sales API response success should be false
    And sales API response should contain text "soldFrom must be on or before soldTo"

  @SAL-API-009 @manual-client-purchase
  Scenario: Filter sales by Client customer type
    When admin sends GET sales with customerType "CLIENT"
    Then sales API response status should be 200
    And sales API response success should be true
    And all returned sales should have customerType "CLIENT"

  @SAL-API-010
  Scenario: Find Admin sales through a customer search
    Given via API a plant "Aloe" exists with price 10.00 and quantity 5
    And via API an Admin sale exists for plant "Aloe" with quantity 1
    When admin sends GET sales with search "dMi"
    Then sales API response status should be 200
    And sales API response success should be true
    And the sales list should include the seeded sale with customer "Admin"

  @SAL-API-011
  Scenario: Preserve the original sale price
    Given via API a plant "Basil" exists with price 12.50 and quantity 5
    And via API an Admin sale exists for plant "Basil" with quantity 2
    And via API plant "Basil" is repriced to 20.00
    When admin sends GET sales with page 1 and size 50
    Then sales API response status should be 200
    And sales API response success should be true
    And the seeded sale should still have unitPrice 12.50 and totalPrice 25.00

  @SAL-API-012
  Scenario: Return only in-stock plants for the sale form
    Given via API a plant "Aloe" exists with price 10.00 and quantity 2
    And via API a plant "Basil" exists with price 12.50 and quantity 0
    And via API a plant "Mint" exists with price 7.00 and quantity 1
    When admin sends GET in-stock plants
    Then sales API response status should be 200
    And sales API response success should be true
    And the in-stock plants response should contain "Aloe" and "Mint" and exclude "Basil"

  @SAL-API-013
  Scenario: Delete a sale and restore its stock
    Given via API a plant "Basil" exists with price 12.50 and quantity 5
    And via API an Admin sale exists for plant "Basil" with quantity 2
    When admin sends DELETE for the seeded sale
    Then sales API response status should be 200
    And sales API response success should be true
    And sales API response message should be "Sale deleted successfully"
    And the deleted sale should no longer appear in GET sales
    And via API plant "Basil" should have quantity 5

  @SAL-API-014
  Scenario: Reject deletion of a missing sale
    When admin sends DELETE sale with id 987654
    Then sales API response status should be 404
    And sales API response success should be false
    And sales API response message should be "Sale not found"

  @SAL-API-015
  Scenario: Request a sales page after the final page
    When admin sends GET sales with page 999 and size 2
    Then sales API response status should be 200
    And sales API response success should be true
    And the sales list content should be empty