package stepdefinitions;

import io.cucumber.java.After;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import io.restassured.response.Response;
import utils.SalesTestData;
import utils.SalesTestData.ClientAccount;
import utils.SalesTestData.Plant;
import utils.SalesTestData.Sale;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeParseException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static io.restassured.RestAssured.given;
import static org.junit.Assert.*;

public class MySalesApiSteps {

    private static final String SALES_PATH = "/api/admin/sales";
    private static final String PLANTS_PATH = "/api/admin/plants";
    private static final ZoneId SRI_LANKA_ZONE = ZoneId.of("Asia/Colombo");

    private final SalesTestData testData = new SalesTestData();
    private final Map<String, Plant> plants = new LinkedHashMap<>();

    private Response response;
    private Sale createdSale;
    private ClientAccount temporaryClient;
    private int lastResultPage;

    @After("@my-sales-api")
    public void cleanUpScenarioData() {
        testData.cleanup();
    }

    @Given("a fresh test plant {string} with unit price {double} and stock {int}")
    public void createTestPlant(String alias, double price, int quantity) {
        Plant plant = testData.createPlant(BigDecimal.valueOf(price), quantity);
        plants.put(alias, plant);
    }

    @Given("Admin has sold {int} unit of test plant {string}")
    public void seedAdminSale(int quantity, String alias) {
        createdSale = testData.sellAsAdmin(plant(alias), quantity);
    }

    @Given("Admin has sold {int} units of test plant {string}")
    public void seedAdminSalePlural(int quantity, String alias) {
        createdSale = testData.sellAsAdmin(plant(alias), quantity);
    }

    @When("Admin sells {int} unit of test plant {string}")
    public void sellOneUnit(int quantity, String alias) {
        postSale(quantity, alias);
    }

    @When("Admin sells {int} units of test plant {string}")
    public void sellMultipleUnits(int quantity, String alias) {
        postSale(quantity, alias);
    }

    private void postSale(int quantity, String alias) {
        response = given()
                .spec(testData.adminRequest())
                .body(saleRequest(plant(alias), quantity))
                .when()
                .post(SALES_PATH);
        if (response.statusCode() == 201) {
            createdSale = testData.trackAdminSaleResponse(response);
        }
    }

    @When("Admin attempts to sell {int} unit of test plant {string}")
    public void attemptOneUnitSale(int quantity, String alias) {
        attemptSale(quantity, alias);
    }

    @When("Admin attempts to sell {int} units of test plant {string}")
    public void attemptSale(int quantity, String alias) {
        response = given()
                .spec(testData.adminRequest())
                .body(saleRequest(plant(alias), quantity))
                .when()
                .post(SALES_PATH);
        if (response.statusCode() == 201) {
            createdSale = testData.trackAdminSaleResponse(response);
        }
    }

    @When("Admin submits a sale for test plant {string} without its plant ID")
    public void submitSaleWithoutPlantId(String alias) {
        Plant plant = plant(alias);
        int stockBefore = testData.currentStock(plant);
        response = given()
                .spec(testData.adminRequest())
                .body(Map.of("quantity", 1))
                .when()
                .post(SALES_PATH);
        assertEquals("The missing-plantId request changed the seeded plant stock.", stockBefore,
                testData.currentStock(plant));
    }

    @When("Admin filters sales from and through the created sale's Sri Lanka date")
    public void filterSalesByCreatedSaleDate() {
        requireCreatedSale();
        LocalDate saleDate = saleDateInSriLanka(createdSale.soldDate());
        response = salesQuery(Map.of(
                "search", createdSale.plantName(),
                "soldFrom", saleDate.toString(),
                "soldTo", saleDate.toString(),
                "page", 1,
                "size", 100
        ));
    }

    @When("Admin filters sales with a reversed range based on the created sale date")
    public void filterSalesWithReversedDates() {
        requireCreatedSale();
        LocalDate saleDate = saleDateInSriLanka(createdSale.soldDate());
        response = salesQuery(Map.of(
                "search", createdSale.plantName(),
                "soldFrom", saleDate.plusDays(1).toString(),
                "soldTo", saleDate.toString(),
                "page", 1,
                "size", 100
        ));
    }

    @Given("a unique temporary Client account is registered")
    public void createTemporaryClient() {
        temporaryClient = testData.createClient();
    }

    @Given("that temporary Client buys {int} unit of test plant {string}")
    public void createClientPurchase(int quantity, String alias) {
        assertNotNull("Create the temporary Client before making a purchase.", temporaryClient);
        createdSale = testData.purchaseAsClient(temporaryClient, plant(alias), quantity);
    }

    @When("Admin filters sales by Client type and the temporary Client username")
    public void filterByClientTypeAndUsername() {
        requireCreatedSale();
        response = salesQuery(Map.of(
                "customerType", "CLIENT",
                "search", temporaryClient.username(),
                "page", 1,
                "size", 100
        ));
    }

    @When("Admin searches sales for the temporary Client username")
    public void searchForTemporaryClient() {
        requireCreatedSale();
        response = salesQuery(Map.of(
                "search", temporaryClient.username(),
                "page", 1,
                "size", 100
        ));
    }

    @When("Admin reprices test plant {string} to {double}")
    public void repriceTestPlant(String alias, double newPrice) {
        testData.reprice(plant(alias), BigDecimal.valueOf(newPrice));
    }

    @When("Admin searches sales for test plant {string}")
    public void searchForTestPlant(String alias) {
        response = salesQuery(Map.of(
                "search", plant(alias).name(),
                "page", 1,
                "size", 100
        ));
    }

    @When("Admin requests plants available for sale")
    public void getInStockPlants() {
        response = given()
                .spec(testData.adminRequest())
                .when()
                .get(PLANTS_PATH + "/in-stock");
    }

    @When("Admin deletes the created sale")
    public void deleteCreatedSale() {
        requireCreatedSale();
        response = testData.deleteSale(createdSale.id());
    }

    @When("Admin deletes that same sale again")
    public void deleteCreatedSaleAgain() {
        requireCreatedSale();
        response = given()
                .spec(testData.adminRequest())
                .when()
                .delete(SALES_PATH + "/" + createdSale.id());
    }

    @When("Admin requests the first page of sales for test plant {string}")
    public void requestFirstSalesPage(String alias) {
        response = salesQuery(Map.of(
                "search", plant(alias).name(),
                "page", 1,
                "size", 1
        ));
        assertStatus(response, 200);
        assertSuccess(response, true);
        lastResultPage = response.jsonPath().getInt("data.totalPages");
    }

    @When("Admin requests the page after the last page for test plant {string}")
    public void requestPagePastEnd(String alias) {
        assertTrue("Read the matching first page before requesting the next page.", lastResultPage > 0);
        response = salesQuery(Map.of(
                "search", plant(alias).name(),
                "page", lastResultPage + 1,
                "size", 1
        ));
    }

    @Then("My Sales API response status should be {int}")
    public void verifyStatus(int expectedStatus) {
        assertStatus(response, expectedStatus);
    }

    @Then("My Sales API response success should be {word}")
    public void verifySuccess(String expected) {
        assertSuccess(response, Boolean.parseBoolean(expected));
    }

    @Then("My Sales API response message should be {string}")
    public void verifyMessage(String expected) {
        assertEquals("Unexpected API response message: " + response.asString(),
                expected, response.jsonPath().getString("message"));
    }

    @Then("My Sales API quantity error should be {string}")
    public void verifyQuantityError(String expected) {
        assertEquals("Unexpected quantity validation response: " + response.asString(),
                expected, response.jsonPath().getString("errors.quantity"));
    }

    @Then("My Sales API plant ID error should be {string}")
    public void verifyPlantIdError(String expected) {
        assertEquals("Unexpected plantId validation response: " + response.asString(),
                expected, response.jsonPath().getString("errors.plantId"));
    }

    @Then("My Sales API response body should contain {string}")
    public void verifyBodyContains(String expectedText) {
        assertTrue("Expected response body to contain [" + expectedText + "] but was: " + response.asString(),
                response.asString().contains(expectedText));
    }

    @Then("the created sale should show quantity {int}, unit price {double}, total price {double}, and customer {string}")
    public void verifyCreatedSaleDetails(
            int quantity,
            double unitPrice,
            double totalPrice,
            String customer
    ) {
        assertNotNull("The sale response did not create a sale.", createdSale);
        assertEquals(quantity, response.jsonPath().getInt("data.quantity"));
        assertEquals(unitPrice, response.jsonPath().getDouble("data.unitPrice"), 0.001);
        assertEquals(totalPrice, response.jsonPath().getDouble("data.totalPrice"), 0.001);
        assertEquals(customer, response.jsonPath().getString("data.customer"));
        assertEquals("ADMIN", response.jsonPath().getString("data.customerType"));
    }

    @Then("the created sale should show total price {double}")
    public void verifyCreatedSaleTotal(double expectedTotal) {
        assertNotNull("The sale response did not create a sale.", createdSale);
        assertEquals(expectedTotal, response.jsonPath().getDouble("data.totalPrice"), 0.001);
    }

    @Then("test plant {string} should have stock {int}")
    public void verifyPlantStock(String alias, int expectedStock) {
        assertEquals("Unexpected stock for test plant " + alias,
                expectedStock, testData.currentStock(plant(alias)));
    }

    @Then("the date-filtered sales should contain the created sale")
    public void verifyDateFilterContainsSale() {
        assertContainsSale(response, createdSale);
    }

    @Then("the Client-filtered sales should contain only the created Client sale")
    public void verifyClientTypeFilter() {
        List<Map<String, Object>> sales = salesContent(response);
        assertNotNull("Expected a sales page in the API response.", sales);
        assertEquals("Unique Client search should return only the created purchase.", 1, sales.size());
        Map<String, Object> found = sales.get(0);
        assertEquals(createdSale.id(), numberValue(found.get("id")));
        assertEquals("CLIENT", found.get("customerType"));
        assertEquals(temporaryClient.username(), found.get("customer"));
    }

    @Then("the customer search results should contain the created Client sale")
    public void verifyCustomerSearch() {
        assertContainsSale(response, createdSale);
        assertEquals(temporaryClient.username(), matchingSale(response, createdSale).get("customer"));
    }

    @Then("the created sale should retain unit price {double} and total price {double}")
    public void verifyHistoricalPrices(double expectedUnitPrice, double expectedTotalPrice) {
        Map<String, Object> sale = matchingSale(response, createdSale);
        assertEquals(expectedUnitPrice, ((Number) sale.get("unitPrice")).doubleValue(), 0.001);
        assertEquals(expectedTotalPrice, ((Number) sale.get("totalPrice")).doubleValue(), 0.001);
    }

    @Then("the in-stock plants should include {string} and exclude {string}")
    public void verifyInStockPlants(String includedAlias, String excludedAlias) {
        List<Map<String, Object>> plantsInStock = response.jsonPath().getList("data");
        assertNotNull("Expected an in-stock plant list.", plantsInStock);
        long includedId = plant(includedAlias).id();
        long excludedId = plant(excludedAlias).id();

        assertTrue("In-stock plants did not contain our stocked plant: " + response.asString(),
                plantsInStock.stream().anyMatch(p -> numberValue(p.get("id")) == includedId));
        assertFalse("In-stock plants included our zero-stock plant: " + response.asString(),
                plantsInStock.stream().anyMatch(p -> numberValue(p.get("id")) == excludedId));
    }

    @Then("the deleted sale should not appear in the sales list")
    public void verifyDeletedSaleAbsent() {
        Response listResponse = salesQuery(Map.of(
                "search", createdSale.plantName(),
                "page", 1,
                "size", 100
        ));
        assertStatus(listResponse, 200);
        assertSuccess(listResponse, true);
        List<Map<String, Object>> sales = salesContent(listResponse);
        assertTrue("Deleted sale still appears in the filtered list: " + listResponse.asString(),
                sales == null || sales.stream().noneMatch(s -> numberValue(s.get("id")) == createdSale.id()));
    }

    @Then("the first page should contain the created sale")
    public void verifyFirstPageContainsCreatedSale() {
        assertTrue("The scenario sale should be the only sale matching its unique plant name.",
                lastResultPage == 1);
        assertContainsSale(response, createdSale);
    }

    @Then("the sales page content should be empty")
    public void verifyPageEmpty() {
        List<Map<String, Object>> sales = salesContent(response);
        assertTrue("Expected no records beyond the final page but got: " + sales,
                sales == null || sales.isEmpty());
    }

    private Map<String, Object> saleRequest(Plant plant, int quantity) {
        return Map.of("plantId", plant.id(), "quantity", quantity);
    }

    private Response salesQuery(Map<String, ?> parameters) {
        var request = given().spec(testData.adminRequest());
        parameters.forEach(request::queryParam);
        return request.when().get(SALES_PATH);
    }

    private Plant plant(String alias) {
        Plant plant = plants.get(alias);
        if (plant == null) {
            throw new AssertionError("No test plant was created with alias: " + alias);
        }
        return plant;
    }

    private void requireCreatedSale() {
        if (createdSale == null) {
            throw new AssertionError("This scenario has not created a sale.");
        }
    }

    private static void assertStatus(Response actual, int expected) {
        assertNotNull("No API response has been captured.", actual);
        assertEquals("Unexpected API response body: " + actual.asString(), expected, actual.statusCode());
    }

    private static void assertSuccess(Response actual, boolean expected) {
        assertNotNull("No API response has been captured.", actual);
        assertEquals("Unexpected API success flag: " + actual.asString(),
                expected, actual.jsonPath().getBoolean("success"));
    }

    private static void assertContainsSale(Response actual, Sale sale) {
        assertNotNull("Expected a sales page in the API response.", salesContent(actual));
        assertTrue("Expected sale ID " + sale.id() + " in response: " + actual.asString(),
                matchingSale(actual, sale) != null);
    }

    private static Map<String, Object> matchingSale(Response actual, Sale sale) {
        List<Map<String, Object>> content = salesContent(actual);
        if (content == null) {
            return null;
        }
        return content.stream()
                .filter(row -> numberValue(row.get("id")) == sale.id())
                .findFirst()
                .orElse(null);
    }

    private static List<Map<String, Object>> salesContent(Response actual) {
        return actual.jsonPath().getList("data.content");
    }

    private static long numberValue(Object value) {
        if (value instanceof Number number) {
            return number.longValue();
        }
        throw new AssertionError("Expected numeric ID in sales response but found: " + value);
    }

    private static LocalDate saleDateInSriLanka(String soldDate) {
        try {
            return OffsetDateTime.parse(soldDate).atZoneSameInstant(SRI_LANKA_ZONE).toLocalDate();
        } catch (DateTimeParseException offsetParseFailure) {
            try {
                return LocalDateTime.parse(soldDate).atZone(SRI_LANKA_ZONE).toLocalDate();
            } catch (DateTimeParseException localDateTimeParseFailure) {
                try {
                    return LocalDate.parse(soldDate);
                } catch (DateTimeParseException dateParseFailure) {
                    throw new AssertionError("Could not parse API soldDate value: " + soldDate, dateParseFailure);
                }
            }
        }
    }
}
