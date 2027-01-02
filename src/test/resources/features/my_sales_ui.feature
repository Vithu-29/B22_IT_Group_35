@my-sales-ui
Feature: Admin Sales and Inventory Restoration UI

  Scenario: Sign in as Admin and open the Sales page
    Given Admin signs in for My Sales UI
    When Admin opens the My Sales list
    Then the My Sales page heading is visible
    And the My Sales Sell Plant link is visible

  Scenario: Create a sale through the UI
    Given a My Sales UI plant "ui-create" exists with price 12.50 and stock 5
    And Admin signs in for My Sales UI
    When Admin opens the My Sales sell form
    And Admin sells 2 units of plant "ui-create" through the UI
    Then the UI sale success message is shown
    And plant "ui-create" still has stock 3

  Scenario: Verify the details of a UI-created sale
    Given a My Sales UI plant "ui-details" exists with price 12.50 and stock 5
    And Admin signs in for My Sales UI
    When Admin opens the My Sales sell form
    And Admin sells 2 units of plant "ui-details" through the UI
    Then the My Sales table shows plant "ui-details", quantity 2, total "25.00", and customer "Admin"

  Scenario: Search Sales by a unique Client username
    Given a My Sales UI plant "client-search" exists with price 8.00 and stock 3
    And a My Sales UI plant "search-other" exists with price 9.00 and stock 3
    And a temporary Client is created for My Sales UI
    And the temporary Client buys 1 unit of plant "client-search"
    And an Admin sale of 1 unit is prepared for plant "search-other"
    And Admin signs in for My Sales UI
    When Admin opens the My Sales list
    And Admin searches the My Sales list for the temporary Client username
    Then the My Sales table shows the temporary Client purchase

  Scenario: Filter Sales by customer type
    Given a My Sales UI plant "customer-filter" exists with price 9.00 and stock 5
    And a temporary Client is created for My Sales UI
    And Admin and the temporary Client each buy 1 unit of plant "customer-filter"
    And Admin signs in for My Sales UI
    When Admin opens the My Sales list
    And Admin filters the My Sales list by customer type "ADMIN"
    Then the My Sales table shows the prepared Admin sale and excludes the Client sale

  Scenario: Filter Sales with an inclusive date range
    Given a My Sales UI plant "date-sale" exists with price 11.00 and stock 3
    And an Admin sale of 1 unit is prepared for plant "date-sale"
    And Admin signs in for My Sales UI
    When Admin opens the My Sales list
    And Admin filters the My Sales list to the prepared sale date
    Then the inclusive date filter shows the prepared sale

  Scenario: Reject selling more than available stock
    Given a My Sales UI plant "over-stock" exists with price 7.00 and stock 2
    And Admin signs in for My Sales UI
    When Admin opens the My Sales sell form
    And Admin attempts to sell 3 units of plant "over-stock" through the UI
    Then the My Sales form remains open with quantity error "Only 2 items available in stock"
    And plant "over-stock" still has stock 2

  Scenario: Cancel the custom sale deletion dialog
    Given a My Sales UI plant "cancel-delete" exists with price 6.00 and stock 3
    And an Admin sale of 1 unit is prepared for plant "cancel-delete"
    And Admin signs in for My Sales UI
    When Admin opens the My Sales list
    And Admin opens the delete confirmation for the prepared sale "cancel-delete"
    Then the My Sales delete dialog mentions "Are you sure you want to delete"
    When Admin cancels the My Sales delete confirmation
    Then the prepared sale remains in the My Sales table
    And plant "cancel-delete" still has stock 2

  Scenario: Delete a sale and verify inventory is restored
    Given a My Sales UI plant "restore-stock" exists with price 10.00 and stock 4
    And an Admin sale of 2 units is prepared for plant "restore-stock"
    And Admin signs in for My Sales UI
    When Admin opens the My Sales list
    And Admin opens the delete confirmation for the prepared sale "restore-stock"
    And Admin confirms deletion of the prepared sale "restore-stock"
    Then plant "restore-stock" still has stock 4

  Scenario: Delete a sale and verify it is absent from the table
    Given a My Sales UI plant "delete-absent" exists with price 14.00 and stock 3
    And an Admin sale of 1 unit is prepared for plant "delete-absent"
    And Admin signs in for My Sales UI
    When Admin opens the My Sales list
    And Admin opens the delete confirmation for the prepared sale "delete-absent"
    And Admin confirms deletion of the prepared sale "delete-absent"
    Then the prepared sale is absent from the My Sales table
