@my-sales @my-sales-api
Feature: My Admin Sales and Inventory Restoration API

  @MY-SAL-API-001
  Scenario: Sell two units at the current plant price
    Given a fresh test plant "target" with unit price 12.50 and stock 5
    When Admin sells 2 units of test plant "target"
    Then My Sales API response status should be 201
    And My Sales API response success should be true
    And My Sales API response message should be "Sale completed successfully"
    And the created sale should show quantity 2, unit price 12.50, total price 25.00, and customer "Admin"
    And test plant "target" should have stock 3

  @MY-SAL-API-002
  Scenario: Sell the final available unit
    Given a fresh test plant "target" with unit price 7.00 and stock 1
    When Admin sells 1 unit of test plant "target"
    Then My Sales API response status should be 201
    And My Sales API response success should be true
    And the created sale should show total price 7.00
    And test plant "target" should have stock 0

  @MY-SAL-API-003
  Scenario: Reject a sale when the plant is out of stock
    Given a fresh test plant "target" with unit price 7.00 and stock 0
    When Admin attempts to sell 1 unit of test plant "target"
    Then My Sales API response status should be 409
    And My Sales API response success should be false
    And My Sales API response message should be "This plant is out of stock"
    And test plant "target" should have stock 0

  @MY-SAL-API-004
  Scenario: Reject a quantity greater than available stock
    Given a fresh test plant "target" with unit price 12.50 and stock 3
    When Admin attempts to sell 4 units of test plant "target"
    Then My Sales API response status should be 400
    And My Sales API response success should be false
    And My Sales API quantity error should be "Only 3 items available in stock"
    And test plant "target" should have stock 3

  @MY-SAL-API-005
  Scenario: Reject a sale without a plant ID
    Given a fresh test plant "target" with unit price 12.50 and stock 3
    When Admin submits a sale for test plant "target" without its plant ID
    Then My Sales API response status should be 400
    And My Sales API response success should be false
    And My Sales API plant ID error should be "Plant is required"
    And test plant "target" should have stock 3

  @MY-SAL-API-006
  Scenario Outline: Reject a non-positive sale quantity
    Given a fresh test plant "target" with unit price 12.50 and stock 5
    When Admin attempts to sell <quantity> units of test plant "target"
    Then My Sales API response status should be 400
    And My Sales API response success should be false
    And My Sales API quantity error should be "Quantity must be greater than 0"
    And test plant "target" should have stock 5

    Examples:
      | quantity |
      | 0        |
      | -1       |

  @MY-SAL-API-007
  Scenario: Include sales on both ends of a date range
    Given a fresh test plant "target" with unit price 10.00 and stock 2
    And Admin has sold 1 unit of test plant "target"
    When Admin filters sales from and through the created sale's Sri Lanka date
    Then My Sales API response status should be 200
    And My Sales API response success should be true
    And the date-filtered sales should contain the created sale

  @MY-SAL-API-008
  Scenario: Reject a reversed sale date range
    Given a fresh test plant "target" with unit price 10.00 and stock 2
    And Admin has sold 1 unit of test plant "target"
    When Admin filters sales with a reversed range based on the created sale date
    Then My Sales API response status should be 400
    And My Sales API response success should be false
    And My Sales API response body should contain "soldFrom must be on or before soldTo"

  @MY-SAL-API-009
  Scenario: Filter sales by Client customer type
    Given a fresh test plant "target" with unit price 10.00 and stock 2
    And a unique temporary Client account is registered
    And that temporary Client buys 1 unit of test plant "target"
    When Admin filters sales by Client type and the temporary Client username
    Then My Sales API response status should be 200
    And My Sales API response success should be true
    And the Client-filtered sales should contain only the created Client sale

  @MY-SAL-API-010
  Scenario: Search sales by a unique Client username
    Given a fresh test plant "target" with unit price 10.00 and stock 2
    And a unique temporary Client account is registered
    And that temporary Client buys 1 unit of test plant "target"
    When Admin searches sales for the temporary Client username
    Then My Sales API response status should be 200
    And My Sales API response success should be true
    And the customer search results should contain the created Client sale

  @MY-SAL-API-011
  Scenario: Keep historical prices after repricing a plant
    Given a fresh test plant "target" with unit price 12.50 and stock 5
    And Admin has sold 2 units of test plant "target"
    When Admin reprices test plant "target" to 20.00
    And Admin searches sales for test plant "target"
    Then My Sales API response status should be 200
    And My Sales API response success should be true
    And the created sale should retain unit price 12.50 and total price 25.00

  @MY-SAL-API-012
  Scenario: Return only plants with available stock
    Given a fresh test plant "available" with unit price 10.00 and stock 2
    And a fresh test plant "empty" with unit price 12.50 and stock 0
    When Admin requests plants available for sale
    Then My Sales API response status should be 200
    And My Sales API response success should be true
    And the in-stock plants should include "available" and exclude "empty"

  @MY-SAL-API-013
  Scenario: Delete a sale and restore its inventory
    Given a fresh test plant "target" with unit price 12.50 and stock 5
    And Admin has sold 2 units of test plant "target"
    Then test plant "target" should have stock 3
    When Admin deletes the created sale
    Then My Sales API response status should be 200
    And My Sales API response success should be true
    And My Sales API response message should be "Sale deleted successfully"
    And the deleted sale should not appear in the sales list
    And test plant "target" should have stock 5

  @MY-SAL-API-014
  Scenario: Reject deleting the same sale a second time
    Given a fresh test plant "target" with unit price 8.00 and stock 4
    And Admin has sold 1 unit of test plant "target"
    When Admin deletes the created sale
    Then My Sales API response status should be 200
    And My Sales API response success should be true
    And the deleted sale should not appear in the sales list
    And test plant "target" should have stock 4
    When Admin deletes that same sale again
    Then My Sales API response status should be 404
    And My Sales API response success should be false
    And My Sales API response message should be "Sale not found"

  @MY-SAL-API-015
  Scenario: Request a sales page after the available records
    Given a fresh test plant "target" with unit price 9.00 and stock 2
    And Admin has sold 1 unit of test plant "target"
    When Admin requests the first page of sales for test plant "target"
    Then My Sales API response status should be 200
    And My Sales API response success should be true
    And the first page should contain the created sale
    When Admin requests the page after the last page for test plant "target"
    Then My Sales API response status should be 200
    And My Sales API response success should be true
    And the sales page content should be empty
