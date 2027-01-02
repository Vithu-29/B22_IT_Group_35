@plant @plant-ui
Feature: Admin Plant Management UI

  Background:
    Given admin is logged into the Plant UI

  @PLT-UI-001 @empty-plants-db
  Scenario: Display the empty plant list
    When admin navigates to the plants page
    Then the plant page should display "No plants found"

  @PLT-UI-002
  Scenario: Open the Add Plant form
    When admin navigates to the plants page
    And admin clicks Add Plant
    Then the Add Plant form should be displayed at "/admin/plants/add"

  @PLT-UI-003
  Scenario: Offer only sub-categories for selection
    Given via API for Plant UI a main category "Garden" with sub-category "Herbs" exists
    When admin opens the Add Plant form
    Then the category dropdown should start with "Select a category"
    And the category dropdown should group "Garden" as a non-selectable heading
    And the category dropdown should offer "Herbs" as selectable

  @PLT-UI-004
  Scenario: Show four mandatory plant-field messages
    When admin opens the Add Plant form
    And admin submits the empty Add Plant form
    Then the plant page should display "Plant name is required"
    And the plant page should display "Category is required"
    And the plant page should display "Price is required"
    And the plant page should display "Quantity is required"

  @PLT-UI-005
  Scenario: Reject a plant name below three characters
    Given via API for Plant UI a main category "Garden" with sub-category "Herbs" exists
    When admin opens the Add Plant form
    And admin fills plant form with name "Ax", category "Herbs", price "3.50", quantity "1"
    And admin clicks Save on the plant form
    Then the plant page should display "Plant name must be between 3 and 25 characters"

  @PLT-UI-006
  Scenario: Save a zero-stock plant
    Given via API for Plant UI a main category "Garden" with sub-category "Herbs" exists
    And via API for Plant UI no plant named "Thyme" exists
    When admin opens the Add Plant form
    And admin fills plant form with name "Thyme", category "Herbs", price "2.5", quantity "0"
    And admin clicks Save on the plant form
    Then the plant browser should return to "/admin/plants"
    And the plant page should display "Plant created successfully"
    And the row for plant "Thyme" should contain "2.50", "0" and "Low"

  @PLT-UI-007
  Scenario: Trim the plant name before saving
    Given via API for Plant UI a main category "Garden" with sub-category "Herbs" exists
    And via API for Plant UI no plant named "Mint" exists
    When admin opens the Add Plant form
    And admin fills plant form with name " Mint ", category "Herbs", price "7.50", quantity "6"
    And admin clicks Save on the plant form
    Then the plant page should display "Plant created successfully"
    And the plant list should contain "Mint"

  @PLT-UI-008
  Scenario: Place a price-format error under Price
    Given via API for Plant UI a main category "Garden" with sub-category "Herbs" exists
    And via API for Plant UI no plant named "Sage" exists
    When admin opens the Add Plant form
    And admin fills plant form with name "Sage", category "Herbs", price "4.567", quantity "6"
    And admin clicks Save on the plant form
    Then the plant page should display "Price can have at most 2 decimal places"

  @PLT-UI-009
  Scenario: Mark only quantities below five as Low
    Given via API for Plant UI a main category "Garden" with sub-category "Herbs" exists
    And via API for Plant UI plant "Aloe" exists in "Herbs" with price 5.0 and quantity 4
    And via API for Plant UI plant "Basil" exists in "Herbs" with price 6.0 and quantity 5
    When admin navigates to the plants page
    Then the row for plant "Aloe" should contain "Low"
    And the row for plant "Basil" should not contain "Low"

  @PLT-UI-010
  Scenario: Find plants with a partial search
    Given via API for Plant UI a main category "Garden" with sub-category "Herbs" exists
    And via API for Plant UI plant "Rose" exists in "Herbs" with price 8.0 and quantity 10
    And via API for Plant UI plant "Rosemary" exists in "Herbs" with price 9.0 and quantity 10
    And via API for Plant UI plant "Mint" exists in "Herbs" with price 4.0 and quantity 10
    When admin navigates to the plants page
    And admin searches plants for "rOs"
    Then the plant list should contain "Rose"
    And the plant list should contain "Rosemary"
    And the plant list should not contain "Mint"

  @PLT-UI-011
  Scenario: Sort plant prices numerically
    Given via API for Plant UI a main category "Garden" with sub-category "Herbs" exists
    And via API for Plant UI plant "Basil" exists in "Herbs" with price 10.0 and quantity 10
    And via API for Plant UI plant "Mint" exists in "Herbs" with price 2.5 and quantity 10
    When admin navigates to the plants page
    And admin clicks the Price column header
    Then plant "Mint" should appear before "Basil" in the plant list

  @PLT-UI-012
  Scenario: Save a quantity edit
    Given via API for Plant UI a main category "Garden" with sub-category "Herbs" exists
    And via API for Plant UI plant "Mint" exists in "Herbs" with price 8.0 and quantity 6
    When admin opens the Edit form for plant "Mint"
    And admin updates plant quantity to "4" and clicks Save
    Then the plant browser should return to "/admin/plants"
    And the plant page should display "Plant updated successfully"
    And the row for plant "Mint" should contain "4" and "Low"

  @PLT-UI-013
  Scenario: Cancel an unsaved price edit
    Given via API for Plant UI a main category "Garden" with sub-category "Herbs" exists
    And via API for Plant UI plant "Mint" exists in "Herbs" with price 8.0 and quantity 6
    When admin opens the Edit form for plant "Mint"
    And admin updates plant price to "9.00" and clicks Cancel
    Then the plant browser should return to "/admin/plants"
    And the row for plant "Mint" should contain "8.00"

  @PLT-UI-014
  Scenario: Report a missing plant on Edit
    When admin opens the Edit form for missing plant ID 987654
    Then the plant page should display "Plant not found"
    And the plant page should display "Back to Plants"

  @PLT-UI-015
  Scenario: Confirm deletion of a plant from the list
    Given via API for Plant UI a main category "Garden" with sub-category "Herbs" exists
    And via API for Plant UI plant "Marigold" exists in "Herbs" with price 5.5 and quantity 8
    When admin navigates to the plants page
    And admin clicks Delete on plant "Marigold"
    Then the plant confirmation dialog should ask 'Are you sure you want to delete the plant "Marigold"?'
    When admin confirms Delete in the plant dialog
    Then the plant page should display "Plant deleted successfully"
    And the plant list should not contain "Marigold"