@client @client-ui
Feature: Client Catalog, Checkout, and Purchase History UI

  @CLI-UI-001
  Scenario: Open the catalog from the Client home URL
    When guest opens "/client"
    Then the client browser should navigate to "/client/plants"
    And the client page should display "Login"
    And the client page should display "Register"

  @CLI-UI-002
  Scenario: Show the signed-in customer navigation
    Given client is signed in via UI
    When client opens "/client/plants"
    Then the client page should display "My Purchases"
    And the client page should display "Logout"

  @CLI-UI-003
  Scenario: Show a red sold-out badge with Buy disabled
    Given via client UI test API a plant "AloeOut" exists with price 10.00 and quantity 0
    When guest opens "/client/plants"
    And guest searches catalog for seeded plant "AloeOut"
    Then the catalog card for "AloeOut" should display "Out of Stock" and have Buy disabled

  @CLI-UI-004
  Scenario: Show the upper low-stock warning in orange
    Given client is signed in via UI
    And via client UI test API a plant "MintLow" exists with price 10.00 and quantity 4
    When client opens "/client/plants"
    And guest searches catalog for seeded plant "MintLow"
    Then the catalog card for "MintLow" should display "Only 4 left" and have Buy enabled

  @CLI-UI-005
  Scenario: Show green in-stock status at five units
    Given via client UI test API a plant "BasilOk" exists with price 10.00 and quantity 5
    When guest opens "/client/plants"
    And guest searches catalog for seeded plant "BasilOk"
    Then the catalog card for "BasilOk" should display "In Stock" and have Buy enabled

  @CLI-UI-006
  Scenario: Show the no-match catalog message
    When guest opens "/client/plants"
    And guest searches catalog for "zzzmint_999"
    Then the client page should display "No plants found"

  @CLI-UI-007
  Scenario: Open details from the catalog and return
    Given via client UI test API a plant "DetailPlant" exists with price 12.50 and quantity 4
    When guest opens "/client/plants"
    And guest searches catalog for seeded plant "DetailPlant"
    And guest clicks the seeded plant "DetailPlant" name
    Then the client browser should navigate to "/client/plants/"
    And the client page should display "12.50"
    And the client page should display "Only 4 left"
    When guest clicks "Back to Catalog"
    Then the client browser should navigate to "/client/plants"

  @CLI-UI-008
  Scenario: Display a missing plant on the details page
    When guest opens "/client/plants/987654"
    Then the client page should display "Plant not found"
    And the client page should display "The plant may have been removed or the link is incorrect."

  @CLI-UI-009
  Scenario: Recalculate total when purchase quantity changes
    Given client is signed in via UI
    And via client UI test API a plant "CalcPlant" exists with price 12.50 and quantity 6
    When client opens the buy page for seeded plant "CalcPlant"
    Then the client page should display "12.50"
    When client enters purchase quantity "3"
    Then the client page should display "37.50"

  @CLI-UI-010
  Scenario: Disable purchase on direct access to a sold-out plant
    Given client is signed in via UI
    And via client UI test API a plant "SoldBuy" exists with price 12.50 and quantity 0
    When client opens the buy page for seeded plant "SoldBuy"
    Then the client page should display "This plant is out of stock"
    And the Confirm Purchase button should be disabled

  @CLI-UI-011
  Scenario: Cancel checkout and return to plant details
    Given client is signed in via UI
    And via client UI test API a plant "CancelBuy" exists with price 12.50 and quantity 5
    When client opens the buy page for seeded plant "CancelBuy"
    And client enters purchase quantity "1"
    And guest clicks "Cancel"
    Then the client browser should navigate to "/client/plants/"

  @CLI-UI-012
  Scenario: Complete checkout and display the new purchase
    Given client is signed in via UI
    And via client UI test API a plant "BuyDone" exists with price 8.00 and quantity 3
    When client opens the buy page for seeded plant "BuyDone"
    And client enters purchase quantity "2"
    And client clicks Confirm Purchase
    Then the client browser should navigate to "/client/purchases"
    And the client page should display "Purchase completed successfully."
    And the client page should display "16.00"

  @CLI-UI-013 @manual-new-client
  Scenario: Show empty purchase history for a new Client
    Given client is signed in via UI
    When client opens "/client/purchases"
    Then the client page should display "You have not made any purchases yet."

  @CLI-UI-014 @manual-db-dates
  Scenario: Keep completed purchases read-only
    Given client is signed in via UI
    When client opens "/client/purchases"
    Then the client page should display "21 Nov 2026, 00:30"

  @CLI-UI-015
  Scenario: Sort purchase history by total price
    Given client is signed in via UI
    And via client UI test API a plant "HighBuy" exists with price 12.00 and quantity 5
    And via client UI test API a plant "LowBuy" exists with price 7.50 and quantity 5
    And via client UI test API client completes a purchase for "HighBuy" with quantity 1
    And via client UI test API client completes a purchase for "LowBuy" with quantity 1
    When client opens "/client/purchases"
    And client clicks the Total Price column header
    Then the seeded purchase for "LowBuy" should appear before "HighBuy"