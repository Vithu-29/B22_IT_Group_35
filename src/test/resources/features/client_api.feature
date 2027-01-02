@client @client-api
Feature: Client Catalog, Checkout, and Purchase History API

  @CLI-API-001
  Scenario: Use twelve catalog items per page by default
    When guest sends GET public plants
    Then client API response status should be 200
    And client API response success should be true
    And client API catalog page size should be 12

  @CLI-API-002
  Scenario: Include all children of a main category
    Given via client test API a main category exists with 2 sub-categories and 1 plant each
    And via client test API an unrelated plant exists in another category
    When guest sends GET public plants filtered by the seeded main category
    Then client API response status should be 200
    And client API response success should be true
    And the catalog response should contain both child plants and exclude the unrelated plant

  @CLI-API-003
  Scenario: Expose the category hierarchy for the catalog filter
    Given via client test API a main category exists with 1 sub-category
    When guest sends GET public categories
    Then client API response status should be 200
    And client API response success should be true
    And the public categories should list the seeded sub-category under its main category

  @CLI-API-004
  Scenario: Describe a sold-out plant
    Given via client test API a plant "SoldOut" exists with price 12.50 and quantity 0
    When guest sends GET public plant details for "SoldOut"
    Then client API response status should be 200
    And client API response success should be true
    And the public plant should have stockLabel "Out of Stock", null availableQuantity, and canBuy false

  @CLI-API-005
  Scenario: Expose the last remaining unit
    Given via client test API a plant "LastOne" exists with price 12.50 and quantity 1
    When guest sends GET public plant details for "LastOne"
    Then client API response status should be 200
    And client API response success should be true
    And the public plant should have stockLabel "Only 1 left", availableQuantity 1, and canBuy true

  @CLI-API-006
  Scenario: Expose stock at the upper low-stock boundary
    Given via client test API a plant "FourLeft" exists with price 12.50 and quantity 4
    When guest sends GET public plant details for "FourLeft"
    Then client API response status should be 200
    And client API response success should be true
    And the public plant should have stockLabel "Only 4 left", availableQuantity 4, and canBuy true

  @CLI-API-007
  Scenario: Hide exact public stock at five units
    Given via client test API a plant "FiveInStock" exists with price 12.50 and quantity 5
    When guest sends GET public plant details for "FiveInStock"
    Then client API response status should be 200
    And client API response success should be true
    And the public plant should have stockLabel "In Stock", null availableQuantity, and canBuy true

  @CLI-API-008
  Scenario: Report a missing catalog plant
    When guest sends GET public plant details for id 987654
    Then client API response status should be 404
    And client API response success should be false
    And client API response message should be "Plant not found"

  @CLI-API-009
  Scenario: Return exact stock to the Buy Plant page
    Given via client test API a fresh Client user is registered and logged in
    And via client test API a plant "BuyInfo" exists with price 12.50 and quantity 9
    When client sends GET buy-info for "BuyInfo"
    Then client API response status should be 200
    And client API response success should be true
    And buy-info should have unitPrice 12.50, availableStock 9, and outOfStock false

  @CLI-API-010
  Scenario: Create a Client purchase and reflect it in Admin sales
    Given via client test API a fresh Client user is registered and logged in
    And via client test API a plant "PurchaseOk" exists with price 12.50 and quantity 5
    When client sends POST purchase for "PurchaseOk" with quantity 2
    Then client API response status should be 201
    And client API response success should be true
    And client API response message should be "Purchase completed successfully."
    And the created purchase should have quantity 2 and totalPrice 25.00
    And via client test API buy-info for "PurchaseOk" should have availableStock 3
    And via Admin API sales should include the new purchase for the Client username

  @CLI-API-011
  Scenario: Reject a purchase after stock falls
    Given via client test API a fresh Client user is registered and logged in
    And via client test API a plant "StockFell" exists with price 12.50 and quantity 4
    And via Admin API a sale reduces "StockFell" stock by 3
    When client sends POST purchase for "StockFell" with quantity 2
    Then client API response status should be 400
    And client API response success should be false
    And client API response error for "quantity" should be "Only 1 items available in stock"
    And via client test API buy-info for "StockFell" should have availableStock 1

  @CLI-API-012
  Scenario: Reject a purchase of zero-stock inventory
    Given via client test API a fresh Client user is registered and logged in
    And via client test API a plant "ZeroStock" exists with price 12.50 and quantity 0
    When client sends POST purchase for "ZeroStock" with quantity 1
    Then client API response status should be 409
    And client API response success should be false
    And client API response message should be "This plant is out of stock"

  @CLI-API-013
  Scenario: Reject a missing purchase quantity
    Given via client test API a fresh Client user is registered and logged in
    And via client test API a plant "MissingQty" exists with price 12.50 and quantity 5
    When client sends POST purchase for "MissingQty" with no quantity
    Then client API response status should be 400
    And client API response success should be false
    And client API response error for "quantity" should be "Quantity is required"

  @CLI-API-014
  Scenario: Show the signed-in Client's purchase history
    Given via client test API a fresh Client user is registered and logged in
    And via client test API a plant "OwnPlant" exists with price 10.00 and quantity 5
    And client completes a purchase for "OwnPlant" with quantity 1
    When client sends GET purchases
    Then client API response status should be 200
    And client API response success should be true
    And purchase history should contain only the seeded purchase with all required fields

  @CLI-API-015
  Scenario: Order purchase history newest first
    Given via client test API a fresh Client user is registered and logged in
    And via client test API a plant "FirstBought" exists with price 5.00 and quantity 5
    And via client test API a plant "SecondBought" exists with price 7.00 and quantity 5
    And client completes a purchase for "FirstBought" with quantity 1
    And client completes a purchase for "SecondBought" with quantity 1
    When client sends GET purchases
    Then client API response status should be 200
    And client API response success should be true
    And purchase history should show "SecondBought" before "FirstBought" with UTC dates ending in "Z"