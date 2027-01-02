@sales @sales-ui
Feature: Admin Sales and Inventory Restoration UI

  @SAL-UI-001 @manual-empty-sales
  Scenario: Show an empty sales list
    Given admin is signed in via UI for sales
    When admin opens the sales list page
    Then the sales page should display "No sales found"

  @SAL-UI-002
  Scenario: Open Sell Plant from the list
    Given admin is signed in via UI for sales
    When admin opens the sales list page
    And admin clicks Sell Plant
    Then the sales browser should navigate to "/admin/sales/new"

  @SAL-UI-003
  Scenario: Show available plants with stock in the selector
    Given via UI test API a plant "Aloe" exists with price 10.00 and quantity 2
    And via UI test API a plant "Mint" exists with price 7.00 and quantity 5
    And via UI test API a plant "Basil" exists with price 12.50 and quantity 0
    And admin is signed in via UI for sales
    When admin opens the sell plant page
    Then the plant dropdown should start with "Select a plant"
    And the plant dropdown should contain seeded plant "Aloe" with stock 2 and "Mint" with stock 5
    And the plant dropdown should exclude seeded plant "Basil"

  @SAL-UI-004
  Scenario: Complete a sale from the form
    Given via UI test API a plant "Aloe" exists with price 6.00 and quantity 5
    And admin is signed in via UI for sales
    When admin opens the sell plant page
    And admin selects seeded plant "Aloe", enters quantity "2", and submits the sale
    Then the sales browser should navigate to "/admin/sales"
    And the sales page should display "Sale completed successfully"
    And via UI test API plant "Aloe" should have quantity 3

  @SAL-UI-005
  Scenario: Keep an over-stock sale on the form
    Given via UI test API a plant "Mint" exists with price 7.00 and quantity 2
    And admin is signed in via UI for sales
    When admin opens the sell plant page
    And admin selects seeded plant "Mint", enters quantity "3", and submits the sale
    Then the sales browser should remain on "/admin/sales/new"
    And the sales page should display "Only 2 items available in stock"
    And via UI test API plant "Mint" should have quantity 2

  @SAL-UI-006
  Scenario: Require a quantity on the sale form
    Given via UI test API a plant "Aloe" exists with price 6.00 and quantity 4
    And admin is signed in via UI for sales
    When admin opens the sell plant page
    And admin selects seeded plant "Aloe", enters quantity "", and submits the sale
    Then the sales browser should remain on "/admin/sales/new"
    And the sales page should display "Quantity is required"
    And via UI test API plant "Aloe" should have quantity 4

  @SAL-UI-007
  Scenario: Reject a negative quantity on the sale form
    Given via UI test API a plant "Aloe" exists with price 6.00 and quantity 4
    And admin is signed in via UI for sales
    When admin opens the sell plant page
    And admin selects seeded plant "Aloe", enters quantity "-1", and submits the sale
    Then the sales browser should remain on "/admin/sales/new"
    And the sales page should display "Quantity must be greater than 0"
    And via UI test API plant "Aloe" should have quantity 4

  @SAL-UI-008
  Scenario: Cancel an unfinished Admin sale
    Given via UI test API a plant "Aloe" exists with price 6.00 and quantity 4
    And admin is signed in via UI for sales
    When admin opens the sell plant page
    And admin selects seeded plant "Aloe", enters quantity "1", and clicks Cancel
    Then the sales browser should navigate to "/admin/sales"
    And via UI test API plant "Aloe" should have quantity 4

  @SAL-UI-009 @manual-db-dates
  Scenario: Display newest sales first
    Given admin is signed in via UI for sales
    When admin opens the sales list page
    Then the sales page should display "20 Nov 2026, 15:30"

  @SAL-UI-010
  Scenario: Filter the sales list to Admin customers
    Given via UI test API a plant "Aloe" exists with price 6.00 and quantity 5
    And via UI test API an Admin sale exists for plant "Aloe" with quantity 1
    And admin is signed in via UI for sales
    When admin opens the sales list page
    And admin selects "ADMIN" in the customer type filter
    Then the sales table should display the seeded sale with customer "Admin"

  @SAL-UI-011 @manual-client-purchase
  Scenario: Search sales by Client username
    Given admin is signed in via UI for sales
    When admin opens the sales list page
    And admin searches sales for "NILA"
    Then the sales page should display "nila_qa"

  @SAL-UI-012
  Scenario: Show a date-order error on the list
    Given via UI test API a plant "Aloe" exists with price 6.00 and quantity 5
    And via UI test API an Admin sale exists for plant "Aloe" with quantity 1
    And admin is signed in via UI for sales
    When admin opens the sales list page
    And admin sets soldFrom "2026-11-22" and soldTo "2026-11-20" and clicks Search
    Then the sales page should display "must be on or after"

  @SAL-UI-013
  Scenario: Sort by total sale price
    Given via UI test API a plant "Aloe" exists with price 18.00 and quantity 5
    And via UI test API a plant "Mint" exists with price 7.00 and quantity 5
    And via UI test API an Admin sale exists for plant "Aloe" with quantity 1
    And via UI test API an Admin sale exists for plant "Mint" with quantity 1
    And admin is signed in via UI for sales
    When admin opens the sales list page
    And admin clicks the Total price column header
    Then the seeded sale for "Mint" should appear before the seeded sale for "Aloe"

  @SAL-UI-014
  Scenario: Cancel sale deletion at confirmation
    Given via UI test API a plant "Mint" exists with price 7.00 and quantity 5
    And via UI test API an Admin sale exists for plant "Mint" with quantity 2
    And admin is signed in via UI for sales
    When admin opens the sales list page
    And admin clicks Delete on the seeded sale row for "Mint"
    Then the delete confirmation dialog should mention "Are you sure you want to delete"
    When admin cancels the delete confirmation dialog
    And admin reloads the sales list page
    Then the sales table should display the seeded sale with customer "Admin"
    And via UI test API plant "Mint" should have quantity 3

  @SAL-UI-015 @manual-client-purchase
  Scenario: Remove a deleted Client sale from purchase history
    Given admin is signed in via UI for sales
    When admin opens the sales list page
    Then the sales page should display "nila_qa"