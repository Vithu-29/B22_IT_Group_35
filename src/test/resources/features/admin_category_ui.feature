@category @category-ui
Feature: Admin Category Management UI

  Background:
    Given admin is logged into the UI

  @CAT-UI-001
  Scenario: Open the Add Category form
    When admin navigates to the categories page
    And admin clicks Add Category
    Then the Add Category form should be displayed at "/admin/categories/add"

  @CAT-UI-002
  Scenario: Save a name at the three-character minimum
    Given via API no main category named "Ivy" exists
    When admin opens the Add Category form
    And admin enters category name "Ivy" and leaves parent as none
    And admin clicks Save
    Then the browser should return to "/admin/categories"
    And the page should display "Category created successfully"
    And the category "Ivy" should be listed with parent "—"

  @CAT-UI-003
  Scenario: Save a name at the ten-character maximum
    Given via API a main category "Garden" exists
    When admin opens the Add Category form
    And admin enters category name "Wildflower" and selects parent "Garden"
    And admin clicks Save
    Then the browser should return to "/admin/categories"
    And the page should display "Category created successfully"
    And the category "Wildflower" should be listed with parent "Garden"

  @CAT-UI-004
  Scenario: Display the required-name error below the field
    When admin opens the Add Category form
    And admin leaves category name empty and clicks Save
    Then the name field should show the error "Category name is required"
    And no category should have been created

  @CAT-UI-005
  Scenario: Validate length after trimming spaces
    When admin opens the Add Category form
    And admin enters category name " AB " and leaves parent as none
    And admin clicks Save
    Then the name field should show the error "Category name must be between 3 and 10 characters"
    And no category should have been created

  @CAT-UI-006
  Scenario: Show a duplicate-name error within one parent
    Given via API a main category "Garden" exists
    And via API a sub-category "Roses" exists under "Garden"
    When admin opens the Add Category form
    And admin enters category name "ROSES" and selects parent "Garden"
    And admin clicks Save
    Then the name field should show the error "Category name already exists"
    And "Garden" should still have exactly one child named "Roses"

  @CAT-UI-007
  Scenario: Filter the list to one parent
    Given via API a main category "Garden" exists
    And via API a main category "Patio" exists
    And via API a sub-category "Bulbs" exists under "Garden"
    And via API a sub-category "Herbs" exists under "Garden"
    And via API a sub-category "Pots" exists under "Patio"
    When admin navigates to the categories page
    And admin filters by parent "Garden"
    Then the category list should contain "Bulbs"
    And the category list should contain "Herbs"
    And the category list should not contain "Pots"
    And every listed category should have parent "Garden"

  @CAT-UI-008
  Scenario: Sort by parent name in ascending order
    Given via API a main category "Garden" exists
    And via API a main category "Patio" exists
    And via API a sub-category "Vines" exists under "Patio"
    And via API a sub-category "Seeds" exists under "Garden"
    When admin navigates to the categories page
    And admin clicks the Parent column header
    Then "Seeds" should appear before "Vines" in the category list
    And main categories should be listed before sub-categories
    And the Parent header should show ascending order

  @CAT-UI-009
  Scenario: Find categories using part of a name
    Given via API a main category "Roses" exists
    And via API a main category "Rosettes" exists
    And via API a main category "Tulips" exists
    When admin navigates to the categories page
    And admin searches for "rOs"
    Then the category list should contain "Roses"
    And the category list should contain "Rosettes"
    And the category list should not contain "Tulips"

  @CAT-UI-010 @empty-db
  Scenario: Show the empty category list message
    When admin navigates to the categories page
    Then the page should display "No category found"

  @CAT-UI-011
  Scenario: Show only eligible parents on Edit
    Given via API a main category "Garden" exists
    And via API a main category "Patio" exists
    And via API a sub-category "Fern" exists under "Patio"
    When admin opens the Edit form for category "Garden"
    Then the parent dropdown should list only "None (main category)" and "Patio"

  @CAT-UI-012
  Scenario: Save a category rename from Edit
    Given via API a main category "Cedar" exists
    When admin opens the Edit form for category "Cedar"
    And admin enters category name "Cedars" and leaves parent as none
    And admin clicks Save
    Then the browser should return to "/admin/categories"
    And the page should display "Category updated successfully"
    And the category list should contain "Cedars"

  @CAT-UI-013
  Scenario: Cancel an unsaved category edit
    Given via API a main category "Orchids" exists
    When admin opens the Edit form for category "Orchids"
    And admin enters category name "Ferns" and leaves parent as none
    And admin clicks Cancel
    Then the browser should return to "/admin/categories"
    And the category list should contain "Orchids"
    And the category list should not contain "Ferns"

  @CAT-UI-014
  Scenario: Display the reason a category with plants cannot be deleted
    Given via API a sub-category "Palms" under "Trees" has 2 plants
    When admin navigates to the categories page
    And admin clicks Delete on category "Palms"
    Then the confirmation dialog should ask 'Are you sure you want to delete the category "Palms"?'
    When admin confirms Delete in the dialog
    Then the page should display "Category cannot be deleted because it has 2 plants."
    And the category list should contain "Palms"

  @CAT-UI-015
  Scenario: Confirm deletion of an unused category
    Given via API a main category "Annuals" exists
    When admin navigates to the categories page
    And admin clicks Delete on category "Annuals"
    Then the confirmation dialog should ask 'Are you sure you want to delete the category "Annuals"?'
    When admin confirms Delete in the dialog
    Then the page should display "Category deleted successfully"
    And the category list should not contain "Annuals"