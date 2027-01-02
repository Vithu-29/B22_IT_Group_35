@users @users-api
Feature: Admin User Management and Dashboard Summary API

  @USR-API-001
  Scenario: List Client accounts without the Admin
    When admin sends GET users
    Then users API response status should be 200
    And users API response success should be true
    And users API response message should be "Users retrieved successfully"
    And all returned users should have role "CLIENT"

  @USR-API-002
  Scenario: Search by a partial email address
    Given via API a fresh Client user is registered with email tag "flora"
    When admin sends GET users with search "FLORA"
    Then users API response status should be 200
    And users API response success should be true
    And the users list should contain the seeded Client user

  @USR-API-003
  Scenario: Return only inactive users
    Given via API a fresh Client user is registered with email tag "inact"
    And admin deactivates the seeded Client user
    When admin sends GET users with status "INACTIVE"
    Then users API response status should be 200
    And users API response success should be true
    And all returned users should have status "INACTIVE"
    And the users list should contain the seeded Client user

  @USR-API-004
  Scenario: Page through users in registration order
    When admin sends GET users with page 2 and size 1
    Then users API response status should be 200
    And users API response success should be true
    And the users list should have size 1
    And page 1 user should be registered at or after page 2 user

  @USR-API-005
  Scenario: Deactivate an active Client
    Given via API a fresh Client user is registered with email tag "deact"
    When admin sends PATCH deactivate for the seeded Client user
    Then users API response status should be 200
    And users API response success should be true
    And users API response message should be "User deactivated successfully."
    And the returned user should have status "INACTIVE"

  @USR-API-006
  Scenario: Reject repeat deactivation
    Given via API a fresh Client user is registered with email tag "repde"
    And admin deactivates the seeded Client user
    When admin sends PATCH deactivate for the seeded Client user
    Then users API response status should be 409
    And users API response success should be false
    And users API response message should be "User is already inactive"

  @USR-API-007
  Scenario: Reactivate an inactive Client
    Given via API a fresh Client user is registered with email tag "react"
    And admin deactivates the seeded Client user
    When admin sends PATCH activate for the seeded Client user
    Then users API response status should be 200
    And users API response success should be true
    And users API response message should be "User activated successfully."
    And the returned user should have status "ACTIVE"

  @USR-API-008
  Scenario: Reject repeat activation
    Given via API a fresh Client user is registered with email tag "repac"
    When admin sends PATCH activate for the seeded Client user
    Then users API response status should be 409
    And users API response success should be false
    And users API response message should be "User is already active"

  @USR-API-009
  Scenario: Report a missing user on activation
    When admin sends PATCH activate for user id 987654
    Then users API response status should be 404
    And users API response success should be false
    And users API response message should be "User not found"

  @USR-API-010
  Scenario: Exclude Admin accounts from user status actions
    When admin sends PATCH deactivate for user id 1
    Then users API response status should be 404
    And users API response success should be false
    And users API response message should be "User not found"

  @USR-API-011
  Scenario: Count main categories separately from children
    Given admin records the baseline dashboard summary
    And via users API a main category with 1 sub-category is created
    When admin sends GET dashboard summary
    Then users API response status should be 200
    And users API response success should be true
    And dashboard category counts should increase by 1 main and 1 sub

  @USR-API-012
  Scenario: Count stock below five including zero
    Given admin records the baseline dashboard summary
    And via users API plants with quantities 0, 4, and 5 are created
    When admin sends GET dashboard summary
    Then users API response status should be 200
    And users API response success should be true
    And dashboard plant counts should increase by 3 total and 2 lowStock

  @USR-API-013
  Scenario: Sum Admin and Client revenue
    Given admin records the baseline dashboard summary
    And via users API a plant with price 12.50 and quantity 5 is created and 1 unit is sold
    When admin sends GET dashboard summary
    Then users API response status should be 200
    And users API response success should be true
    And dashboard sales should increase by 1 total and 12.50 revenue

  @USR-API-014
  Scenario: Reconcile active and inactive Client totals
    Given admin records the baseline dashboard summary
    And via API a fresh Client user is registered with email tag "dash"
    And admin deactivates the seeded Client user
    When admin sends GET dashboard summary
    Then users API response status should be 200
    And users API response success should be true
    And dashboard users should reflect 1 more total, 0 more active, and 1 more inactive
    And dashboard total users should equal active plus inactive

  @USR-API-015 @manual-empty-sales
  Scenario: Show zero revenue before the first sale
    When admin sends GET dashboard summary
    Then users API response status should be 200
    And users API response success should be true
    And dashboard sales should show 0 total and 0.00 revenue