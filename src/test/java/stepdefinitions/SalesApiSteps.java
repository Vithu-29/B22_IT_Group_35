package stepdefinitions;

import io.cucumber.java.After;
import io.cucumber.java.en.*;
import io.restassured.response.Response;
import utils.ApiAuthHelper;

import java.util.*;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;
import static org.junit.Assert.*;

public class SalesApiSteps {

    private static final String SALES_PATH = "/api/admin/sales";
    private static final String PLANTS_PATH = "/api/admin/plants";
    private static final String CATEGORIES_PATH = "/api/admin/categories";

    private Response response;
    private Integer tempCategoryId;
    private Integer tempParentCategoryId;
    private Integer seededSaleId;
    private final Map<String, Integer> plantIds = new LinkedHashMap<>();
    private final List<Integer> cleanupSaleIds = new ArrayList<>();
    private final List<Integer> cleanupPlantIds = new ArrayList<>();

    @After("@sales-api")
    public void tearDown() {
        // 1. Delete seeded sales first so plants can be removed cleanly
        for (int i = cleanupSaleIds.size() - 1; i >= 0; i--) {
            given().spec(ApiAuthHelper.adminSpec())
                    .when().delete(SALES_PATH + "/" + cleanupSaleIds.get(i));
        }
        cleanupSaleIds.clear();

        // 2. Delete seeded plants
        for (int i = cleanupPlantIds.size() - 1; i >= 0; i--) {
            given().spec(ApiAuthHelper.adminSpec())
                    .when().delete(PLANTS_PATH + "/" + cleanupPlantIds.get(i));
        }
        cleanupPlantIds.clear();
        plantIds.clear();

        // 3. Delete temp sub-category first, then temp parent category if created
        if (tempCategoryId != null) {
            given().spec(ApiAuthHelper.adminSpec())
                    .when().delete(CATEGORIES_PATH + "/" + tempCategoryId);
            tempCategoryId = null;
        }
        if (tempParentCategoryId != null) {
            given().spec(ApiAuthHelper.adminSpec())
                    .when().delete(CATEGORIES_PATH + "/" + tempParentCategoryId);
            tempParentCategoryId = null;
        }
        seededSaleId = null;
    }

    private int ensureCategoryId() {
        if (tempCategoryId != null) return tempCategoryId;

        // 1. Try reusing an existing sub-category (one with parentId != null)
        Response listRes = given().spec(ApiAuthHelper.adminSpec()).when().get(CATEGORIES_PATH);
        if (listRes.statusCode() == 200) {
            List<Map<String, Object>> categories =
                    listRes.jsonPath().getList("data.content");
            if (categories == null) {
                categories = listRes.jsonPath().getList("data");
            }
            if (categories != null) {
                for (Map<String, Object> cat : categories) {
                    if (cat.get("parentId") != null) {
                        return ((Number) cat.get("id")).intValue();
                    }
                }
                // No sub-category found, reuse first existing category as parent if available
                if (!categories.isEmpty()) {
                    int parentId = ((Number) categories.get(0).get("id")).intValue();
                    tempCategoryId = createSubCategory(parentId);
                    return tempCategoryId;
                }
            }
        }

        // 2. Otherwise create a temp parent category, then a temp sub-category
        String letters = UUID.randomUUID().toString().replaceAll("[^a-z]", "");
        String parentName = "Parent" + (letters + "abcdef").substring(0, 4);
        Response parentRes = given()
                .spec(ApiAuthHelper.adminSpec())
                .body(Map.of("name", parentName))
                .when()
                .post(CATEGORIES_PATH);
        assertEquals("Failed to create temp parent category: " + parentRes.asString(),
                201, parentRes.statusCode());
        tempParentCategoryId = parentRes.jsonPath().getInt("data.id");

        tempCategoryId = createSubCategory(tempParentCategoryId);
        return tempCategoryId;
    }

    private int createSubCategory(int parentId) {
        String letters = UUID.randomUUID().toString().replaceAll("[^a-z]", "");
        String subName = "Sub" + (letters + "abcdef").substring(0, 5);
        Response subRes = given()
                .spec(ApiAuthHelper.adminSpec())
                .body(Map.of("name", subName, "parentId", parentId))
                .when()
                .post(CATEGORIES_PATH);
        assertEquals("Failed to create temp sub-category: " + subRes.asString(),
                201, subRes.statusCode());
        return subRes.jsonPath().getInt("data.id");
    }

    @Given("via API a plant {string} exists with price {double} and quantity {int}")
    public void seedPlant(String name, double price, int quantity) {
        int catId = ensureCategoryId();
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("name", name + "_" + UUID.randomUUID().toString().substring(0, 4));
        body.put("categoryId", catId);
        body.put("price", price);
        body.put("quantity", quantity);

        Response res = given()
                .spec(ApiAuthHelper.adminSpec())
                .body(body)
                .when()
                .post(PLANTS_PATH);
        assertEquals("Failed to seed plant [" + body + "]: " + res.asString(),
                201, res.statusCode());
        int id = res.jsonPath().getInt("data.id");
        plantIds.put(name, id);
        cleanupPlantIds.add(id);
    }

    @Given("via API an Admin sale exists for plant {string} with quantity {int}")
    public void seedSale(String plantName, int quantity) {
        Integer plantId = plantIds.get(plantName);
        assertNotNull("Plant not seeded: " + plantName, plantId);

        Response res = given()
                .spec(ApiAuthHelper.adminSpec())
                .body(Map.of("plantId", plantId, "quantity", quantity))
                .when()
                .post(SALES_PATH);
        res.then().statusCode(201);
        seededSaleId = res.jsonPath().getInt("data.id");
        cleanupSaleIds.add(seededSaleId);
    }

    @Given("via API plant {string} is repriced to {double}")
    public void repricePlant(String plantName, double newPrice) {
        Integer plantId = plantIds.get(plantName);
        assertNotNull("Plant not seeded: " + plantName, plantId);

        Response getRes = given().spec(ApiAuthHelper.adminSpec()).when().get(PLANTS_PATH + "/" + plantId);
        getRes.then().statusCode(200);
        Map<String, Object> updateBody = new LinkedHashMap<>();
        updateBody.put("name", getRes.jsonPath().getString("data.name"));
        updateBody.put("categoryId", getRes.jsonPath().getInt("data.categoryId"));
        updateBody.put("price", newPrice);
        updateBody.put("quantity", getRes.jsonPath().getInt("data.quantity"));

        Response putRes = given()
                .spec(ApiAuthHelper.adminSpec())
                .body(updateBody)
                .when()
                .put(PLANTS_PATH + "/" + plantId);
        putRes.then().statusCode(200);
    }

    @When("admin sends POST sale for plant {string} with quantity {int}")
    public void postSale(String plantName, int quantity) {
        Integer plantId = plantIds.get(plantName);
        assertNotNull("Plant not seeded: " + plantName, plantId);

        response = given()
                .spec(ApiAuthHelper.adminSpec())
                .body(Map.of("plantId", plantId, "quantity", quantity))
                .when()
                .post(SALES_PATH);

        if (response.statusCode() == 201) {
            seededSaleId = response.jsonPath().getInt("data.id");
            cleanupSaleIds.add(seededSaleId);
        }
    }

    @When("admin sends POST sale without plantId and quantity {int}")
    public void postSaleWithoutPlant(int quantity) {
        response = given()
                .spec(ApiAuthHelper.adminSpec())
                .body(Map.of("quantity", quantity))
                .when()
                .post(SALES_PATH);
    }

    @When("admin sends GET sales with soldFrom {string} and soldTo {string}")
    public void getSalesByDateRange(String soldFrom, String soldTo) {
        response = given()
                .spec(ApiAuthHelper.adminSpec())
                .queryParam("soldFrom", soldFrom)
                .queryParam("soldTo", soldTo)
                .when()
                .get(SALES_PATH);
    }

    @When("admin sends GET sales with customerType {string}")
    public void getSalesByCustomerType(String customerType) {
        response = given()
                .spec(ApiAuthHelper.adminSpec())
                .queryParam("customerType", customerType)
                .when()
                .get(SALES_PATH);
    }

    @When("admin sends GET sales with search {string}")
    public void getSalesBySearch(String search) {
        response = given()
                .spec(ApiAuthHelper.adminSpec())
                .queryParam("search", search)
                .when()
                .get(SALES_PATH);
    }

    @When("admin sends GET sales with page {int} and size {int}")
    public void getSalesPaginated(int page, int size) {
        response = given()
                .spec(ApiAuthHelper.adminSpec())
                .queryParam("page", page)
                .queryParam("size", size)
                .when()
                .get(SALES_PATH);
    }

    @When("admin sends GET in-stock plants")
    public void getInStockPlants() {
        response = given()
                .spec(ApiAuthHelper.adminSpec())
                .when()
                .get(PLANTS_PATH + "/in-stock");
    }

    @When("admin sends DELETE for the seeded sale")
    public void deleteSeededSale() {
        assertNotNull("No seeded sale ID to delete", seededSaleId);
        response = given()
                .spec(ApiAuthHelper.adminSpec())
                .when()
                .delete(SALES_PATH + "/" + seededSaleId);
        if (response.statusCode() == 200) {
            cleanupSaleIds.remove(seededSaleId);
        }
    }

    @When("admin sends DELETE sale with id {int}")
    public void deleteSaleById(int id) {
        response = given()
                .spec(ApiAuthHelper.adminSpec())
                .when()
                .delete(SALES_PATH + "/" + id);
    }

    @Then("sales API response status should be {int}")
    public void verifyStatus(int expectedStatus) {
        response.then().statusCode(expectedStatus);
    }

    @Then("sales API response success should be {word}")
    public void verifySuccess(String expected) {
        response.then().body("success", equalTo(Boolean.parseBoolean(expected)));
    }

    @Then("sales API response message should be {string}")
    public void verifyMessage(String expectedMessage) {
        response.then().body("message", equalTo(expectedMessage));
    }

    @Then("sales API response error for {string} should be {string}")
    public void verifyFieldError(String field, String expectedMessage) {
        response.then().body("errors." + field, equalTo(expectedMessage));
    }

    @Then("sales API response should contain text {string}")
    public void verifyResponseContains(String expectedText) {
        assertTrue("Expected response body to contain: " + expectedText + "\nActual: " + response.asString(),
                response.asString().contains(expectedText));
    }

    @Then("the created sale should have quantity {int}, unitPrice {double}, totalPrice {double}, and customer {string}")
    public void verifyCreatedSaleDetails(int qty, double unitPrice, double totalPrice, String customer) {
        assertEquals(qty, response.jsonPath().getInt("data.quantity"));
        assertEquals(unitPrice, response.jsonPath().getDouble("data.unitPrice"), 0.001);
        assertEquals(totalPrice, response.jsonPath().getDouble("data.totalPrice"), 0.001);
        assertEquals(customer, response.jsonPath().getString("data.customer"));
    }

    @Then("the created sale should have totalPrice {double}")
    public void verifyCreatedSaleTotal(double expectedTotal) {
        assertEquals(expectedTotal, response.jsonPath().getDouble("data.totalPrice"), 0.001);
    }

    @Then("via API plant {string} should have quantity {int}")
    public void verifyPlantQuantity(String plantName, int expectedQty) {
        Integer plantId = plantIds.get(plantName);
        assertNotNull("Plant not seeded: " + plantName, plantId);
        Response getRes = given().spec(ApiAuthHelper.adminSpec()).when().get(PLANTS_PATH + "/" + plantId);
        getRes.then().statusCode(200);
        assertEquals(expectedQty, getRes.jsonPath().getInt("data.quantity"));
    }

    @Then("all returned sales should have customerType {string}")
    public void verifyAllCustomerTypes(String expectedType) {
        List<Map<String, Object>> content = response.jsonPath().getList("data.content");
        assertNotNull(content);
        for (Map<String, Object> sale : content) {
            assertEquals(expectedType, sale.get("customerType"));
        }
    }

    @Then("the sales list should include the seeded sale with customer {string}")
    public void verifySeededSaleInList(String expectedCustomer) {
        List<Map<String, Object>> content = response.jsonPath().getList("data.content");
        assertNotNull(content);
        boolean found = content.stream().anyMatch(s ->
                seededSaleId.equals(s.get("id")) && expectedCustomer.equals(s.get("customer"))
        );
        assertTrue("Expected seeded sale ID " + seededSaleId + " with customer " + expectedCustomer, found);
    }

    @Then("the seeded sale should still have unitPrice {double} and totalPrice {double}")
    public void verifyPreservedPrice(double expectedUnitPrice, double expectedTotalPrice) {
        List<Map<String, Object>> content = response.jsonPath().getList("data.content");
        assertNotNull(content);
        Map<String, Object> target = content.stream()
                .filter(s -> seededSaleId.equals(s.get("id")))
                .findFirst()
                .orElseThrow(() -> new AssertionError("Seeded sale not found: " + seededSaleId));

        double actualUnit = ((Number) target.get("unitPrice")).doubleValue();
        double actualTotal = ((Number) target.get("totalPrice")).doubleValue();
        assertEquals(expectedUnitPrice, actualUnit, 0.001);
        assertEquals(expectedTotalPrice, actualTotal, 0.001);
    }

    @Then("the in-stock plants response should contain {string} and {string} and exclude {string}")
    public void verifyInStockPlants(String included1, String included2, String excluded) {
        List<Map<String, Object>> data = response.jsonPath().getList("data");
        assertNotNull(data);
        List<Integer> ids = new ArrayList<>();
        for (Map<String, Object> p : data) {
            ids.add((Integer) p.get("id"));
        }
        assertTrue("Expected in-stock list to contain " + included1, ids.contains(plantIds.get(included1)));
        assertTrue("Expected in-stock list to contain " + included2, ids.contains(plantIds.get(included2)));
        assertFalse("Expected in-stock list to exclude " + excluded, ids.contains(plantIds.get(excluded)));
    }

    @Then("the deleted sale should no longer appear in GET sales")
    public void verifySaleDeleted() {
        Response getRes = given()
                .spec(ApiAuthHelper.adminSpec())
                .queryParam("page", 1).queryParam("size", 100)
                .when()
                .get(SALES_PATH);
        getRes.then().statusCode(200);
        List<Map<String, Object>> content = getRes.jsonPath().getList("data.content");
        if (content == null) return;
        boolean exists = content.stream().anyMatch(s -> seededSaleId.equals(s.get("id")));
        assertFalse("Deleted sale should not appear in GET sales: " + seededSaleId, exists);
    }

    @Then("the sales list content should be empty")
    public void verifySalesContentEmpty() {
        List<Map<String, Object>> content = response.jsonPath().getList("data.content");
        assertTrue("Expected empty sales list, but got: " + content, content == null || content.isEmpty());
    }
}