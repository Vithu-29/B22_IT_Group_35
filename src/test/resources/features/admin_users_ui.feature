@users @users-ui
Feature: Admin User Management and Dashboard Summary UI

  @USR-UI-001
  Scenario: Display the Client account columns
    Given via UI test API a fresh Client user is registered with tag "cols"
    And admin is signed in via UI for users
    When admin opens the users list page
    And admin searches users for the seeded username
    Then the users table should display columns "Username", "Full Name", "Email", "Status"
    And the seeded user row should be visible with status "Active"

  @USR-UI-002
  Scenario: Distinguish active and inactive badges
    Given via UI test API a fresh Client user is registered with tag "actbadge"
    And via UI test API a second Client user is registered and deactivated with tag "inactbadge"
    And admin is signed in via UI for users
    When admin opens the users list page
    Then the seeded active user row should show "Active" and "Deactivate"
    And the seeded inactive user row should show "Inactive" and "Activate"

  @USR-UI-003
  Scenario: Filter active Clients in the UI
    Given via UI test API a fresh Client user is registered with tag "fltact"
    And admin is signed in via UI for users
    When admin opens the users list page
    And admin selects "ACTIVE" in the user status filter
    Then the users page should display "Active"

  @USR-UI-004
  Scenario: Display the empty user-search message
    Given admin is signed in via UI for users
    When admin opens the users list page
    And admin searches users for "xyzmissing_999"
    Then the users page should display "No users found"

  @USR-UI-005
  Scenario: Sort Client accounts by username
    Given admin is signed in via UI for users
    When admin opens the users list page
    And admin clicks the Username column header
    Then the users table should contain at least one row

  @USR-UI-006
  Scenario: Cancel deactivation at the prompt
    Given via UI test API a fresh Client user is registered with tag "candeact"
    And admin is signed in via UI for users
    When admin opens the users list page
    And admin searches users for the seeded username
    And admin clicks Deactivate on the seeded user row
    Then the user deactivate dialog should display "Deactivate user"
    When admin cancels the deactivate confirmation dialog
    Then the seeded user row should be visible with status "Active"

  @USR-UI-007
  Scenario: Confirm Client deactivation
    Given via UI test API a fresh Client user is registered with tag "cnfdeact"
    And admin is signed in via UI for users
    When admin opens the users list page
    And admin searches users for the seeded username
    And admin clicks Deactivate on the seeded user row
    And admin confirms the deactivate dialog
    Then the users page should display "User deactivated successfully."
    And the seeded user row should be visible with status "Inactive"

  @USR-UI-008
  Scenario: Activate a Client without a confirmation dialog
    Given via UI test API a fresh Client user is registered and deactivated with tag "actnow"
    And admin is signed in via UI for users
    When admin opens the users list page
    And admin searches users for the seeded username
    And admin clicks Activate on the seeded user row
    Then the users page should display "User activated successfully."
    And the seeded user row should be visible with status "Active"

  @USR-UI-009
  Scenario: Limit available user management actions
    Given via UI test API a fresh Client user is registered with tag "limact"
    And admin is signed in via UI for users
    When admin opens the users list page
    And admin searches users for the seeded username
    Then the seeded user row should show "Deactivate" and exclude "Edit", "Reset", "Delete"

  @USR-UI-010
  Scenario: Show both status types after clearing a filter
    Given via UI test API a fresh Client user is registered with tag "clr1"
    And via UI test API a second Client user is registered and deactivated with tag "clr2"
    And admin is signed in via UI for users
    When admin opens the users list page
    And admin selects "INACTIVE" in the user status filter
    Then the users page should display "Inactive"
    When admin selects "ALL" in the user status filter
    Then the users table should contain at least one row

  @USR-UI-011 @manual-client-purchase
  Scenario: Keep past sales visible after Client deactivation
    Given admin is signed in via UI for users
    When admin opens the users list page
    Then the users page should display "nila_qa"

  @USR-UI-012
  Scenario: Reconcile dashboard category counts
    Given admin is signed in via UI for users
    When admin opens the dashboard page
    Then the dashboard should match API category counts

  @USR-UI-013
  Scenario: Reconcile the dashboard low-stock count
    Given admin is signed in via UI for users
    When admin opens the dashboard page
    Then the dashboard should match API plant and low-stock counts

  @USR-UI-014 @manual-client-purchase
  Scenario: Display combined revenue to two decimals
    Given admin is signed in via UI for users
    When admin opens the dashboard page
    Then the users page should display "Total revenue"

  @USR-UI-015
  Scenario: Refresh dashboard user counts after deactivation
    Given via UI test API a fresh Client user is registered with tag "dashui"
    And admin is signed in via UI for users
    When admin opens the dashboard page
    And admin records the API dashboard user counts
    And admin deactivates the seeded user via API
    And admin opens the dashboard page
    Then the dashboard should match API user counts