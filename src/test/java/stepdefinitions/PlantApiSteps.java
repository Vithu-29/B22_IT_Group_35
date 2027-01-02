package stepdefinitions;

import io.cucumber.java.After;
import io.cucumber.java.en.*;
import io.restassured.response.Response;
import utils.ApiAuthHelper;

import java.util.*;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;
import static org.junit.Assert.*;

public class PlantApiSteps {

    private static final String PLANTS_PATH = "/api/admin/plants";
    private static final String CATEGORIES_PATH = "/api/admin/categories";
    private static final String SALES_PATH = "/api/admin/sales";
    private final List<Integer> cleanupSaleIds = new ArrayList<>();

    private Response response;
    private final Map<String, Integer> categoryIds = new LinkedHashMap<>();
    private final Map<String, Integer> plantIds = new LinkedHashMap<>();
    private final List<Integer> cleanupPlantIds = new ArrayList<>();
    private final List<Integer> cleanupCategoryIds = new ArrayList<>();
    private Integer lastTrackedPlantId;

    @After("@plant-api")
    public void tearDown() {
        // 0. Delete seeded sales first so protected plants can be removed cleanly
        for (int i = cleanupSaleIds.size() - 1; i >= 0; i--) {
            given().spec(ApiAuthHelper.adminSpec())
                    .when().delete(SALES_PATH + "/" + cleanupSaleIds.get(i));
        }
        cleanupSaleIds.clear();

        // 1. Delete seeded plants first
        for (int i = cleanupPlantIds.size() - 1; i >= 0; i--) {
            given().spec(ApiAuthHelper.adminSpec())
                    .when().delete(PLANTS_PATH + "/" + cleanupPlantIds.get(i));
        }
        cleanupPlantIds.clear();

        // 2. Delete seeded categories (children before parents)
        for (int i = cleanupCategoryIds.size() - 1; i >= 0; i--) {
            given().spec(ApiAuthHelper.adminSpec())
                    .when().delete(CATEGORIES_PATH + "/" + cleanupCategoryIds.get(i));
        }
        cleanupCategoryIds.clear();
        categoryIds.clear();
        plantIds.clear();
        lastTrackedPlantId = null;
    }

    @Given("admin is authenticated for the Plant API")
    public void authenticate() {
        assertNotNull("Admin auth spec must be initialized", ApiAuthHelper.adminSpec());
    }

    @Given("a main category {string} with sub-category {string} exists for Plant API")
    public void ensureMainAndSubCategory(String mainName, String subName) {
        int mainId = ensureCategory(mainName, null);
        int subId = ensureCategory(subName, mainId);
        categoryIds.put(mainName, mainId);
        categoryIds.put(subName, subId);
    }

    @Given("a sub-category {string} exists under {string} for Plant API")
    public void ensureSubCategory(String subName, String mainName) {
        Integer mainId = categoryIds.get(mainName);
        assertNotNull("Main category not initialized: " + mainName, mainId);
        int subId = ensureCategory(subName, mainId);
        categoryIds.put(subName, subId);
    }

    @Given("no plant named {string} exists via Plant API")
    public void deletePlantByNameIfPresent(String name) {
        Response res = given().spec(ApiAuthHelper.adminSpec())
                .queryParam("page", 1).queryParam("size", 100)
                .when().get(PLANTS_PATH);
        List<Map<String, Object>> items = res.jsonPath().getList("data.content");
        if (items == null) return;
        for (Map<String, Object> item : items) {
            if (name.equalsIgnoreCase((String) item.get("name"))) {
                given().spec(ApiAuthHelper.adminSpec())
                        .when().delete(PLANTS_PATH + "/" + item.get("id"));
            }
        }
    }

    @Given("a plant {string} exists in sub-category {string} via Plant API")
    public void seedPlant(String plantName, String subName) {
        deletePlantByNameIfPresent(plantName);
        Integer catId = categoryIds.get(subName);
        assertNotNull("Sub-category ID not found: " + subName, catId);
        int id = createPlantViaApi(plantName, catId, 12.5, 10);
        plantIds.put(plantName, id);
    }

    @Given("a sale exists for plant {string} with quantity {int} via Plant API")
    public void seedSaleForPlant(String plantName, int quantity) {
        Integer plantId = plantIds.get(plantName);
        assertNotNull("Plant ID not found: " + plantName, plantId);

        Response res = given().spec(ApiAuthHelper.adminSpec())
                .body(Map.of("plantId", plantId, "quantity", quantity))
                .when().post(SALES_PATH);
        assertEquals("Failed to seed sale for plant " + plantName + ": " + res.asString(),
                201, res.statusCode());
        cleanupSaleIds.add(res.jsonPath().getInt("data.id"));
    }

    @Given("plants {string}, {string}, {string} exist in sub-category {string} in that order via Plant API")
    public void seedThreePlantsInOrder(String p1, String p2, String p3, String subName) {
        seedPlant(p1, subName);
        seedPlant(p2, subName);
        seedPlant(p3, subName);
    }

    @When("admin sends POST plant with name {string}, category {string}, price {double} and quantity {int}")
    public void postPlant(String name, String catName, double price, int quantity) {
        Integer catId = categoryIds.get(catName);
        assertNotNull("Category ID not found: " + catName, catId);
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("name", name);
        body.put("categoryId", catId);
        body.put("price", price);
        body.put("quantity", quantity);

        response = given().spec(ApiAuthHelper.adminSpec()).body(body).when().post(PLANTS_PATH);
        trackCreatedPlantIfSuccess();
    }

    @When("admin sends POST plant with raw price {string} and quantity {string} for name {string} in category {string}")
    public void postPlantRawPriceAndQty(String rawPrice, String rawQty, String name, String catName) {
        Integer catId = categoryIds.get(catName);
        assertNotNull("Category ID not found: " + catName, catId);
        String json = String.format(
                "{\"name\":\"%s\",\"categoryId\":%d,\"price\":%s,\"quantity\":%s}",
                name, catId, rawPrice, rawQty
        );
        response = given().spec(ApiAuthHelper.adminSpec()).body(json).when().post(PLANTS_PATH);
        trackCreatedPlantIfSuccess();
    }

    @When("admin sends POST plant with text price {string} and text quantity {string} for name {string} in category {string}")
    public void postPlantTextPriceAndQty(String priceText, String qtyText, String name, String catName) {
        Integer catId = categoryIds.get(catName);
        assertNotNull("Category ID not found: " + catName, catId);
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("name", name);
        body.put("categoryId", catId);
        body.put("price", priceText);
        body.put("quantity", qtyText);

        response = given().spec(ApiAuthHelper.adminSpec()).body(body).when().post(PLANTS_PATH);
        trackCreatedPlantIfSuccess();
    }

    @When("admin sends POST plant with name {string}, category {string}, price {double} and raw quantity {string}")
    public void postPlantRawQty(String name, String catName, double price, String rawQty) {
        Integer catId = categoryIds.get(catName);
        assertNotNull("Category ID not found: " + catName, catId);
        String json = String.format(
                "{\"name\":\"%s\",\"categoryId\":%d,\"price\":%s,\"quantity\":%s}",
                name, catId, price, rawQty
        );
        response = given().spec(ApiAuthHelper.adminSpec()).body(json).when().post(PLANTS_PATH);
        trackCreatedPlantIfSuccess();
    }

    @When("admin sends GET plants filtered by category {string}")
    public void getPlantsFiltered(String catName) {
        Integer catId = categoryIds.get(catName);
        assertNotNull("Category ID not found: " + catName, catId);
        response = given().spec(ApiAuthHelper.adminSpec())
                .queryParam("categoryId", catId)
                .when().get(PLANTS_PATH);
    }

    @When("admin sends GET plants with no query parameters")
    public void getPlantsDefault() {
        response = given().spec(ApiAuthHelper.adminSpec()).when().get(PLANTS_PATH);
    }

    @When("admin sends PUT to update plant {string} to name {string}, category {string}, price {double} and quantity {int}")
    public void putPlant(String existingName, String newName, String catName, double price, int qty) {
        Integer id = plantIds.get(existingName);
        Integer catId = categoryIds.get(catName);
        assertNotNull("Plant ID not found: " + existingName, id);
        assertNotNull("Category ID not found: " + catName, catId);
        lastTrackedPlantId = id;

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("name", newName);
        body.put("categoryId", catId);
        body.put("price", price);
        body.put("quantity", qty);

        response = given().spec(ApiAuthHelper.adminSpec()).body(body).when().put(PLANTS_PATH + "/" + id);
    }

    @When("admin sends DELETE for plant {string}")
    public void deletePlant(String name) {
        Integer id = plantIds.get(name);
        assertNotNull("Plant ID not found: " + name, id);
        lastTrackedPlantId = id;
        response = given().spec(ApiAuthHelper.adminSpec()).when().delete(PLANTS_PATH + "/" + id);
    }

    @When("admin sends DELETE for existing plant named {string}")
    public void deleteExistingNamedPlant(String name) {
        Response res = given().spec(ApiAuthHelper.adminSpec())
                .queryParam("page", 1).queryParam("size", 100)
                .when().get(PLANTS_PATH);
        List<Map<String, Object>> items = res.jsonPath().getList("data.content");
        Integer id = null;
        if (items != null) {
            for (Map<String, Object> item : items) {
                if (name.equalsIgnoreCase((String) item.get("name"))) {
                    id = (Integer) item.get("id");
                    break;
                }
            }
        }
        assertNotNull("Precondition plant not found in DB: " + name, id);
        response = given().spec(ApiAuthHelper.adminSpec()).when().delete(PLANTS_PATH + "/" + id);
    }

    @Then("plant API response status should be {int}")
    public void verifyStatus(int expectedStatus) {
        response.then().statusCode(expectedStatus);
    }

    @Then("plant API response success should be {word}")
    public void verifySuccess(String expected) {
        response.then().body("success", equalTo(Boolean.parseBoolean(expected)));
    }

    @Then("plant API response message should be {string}")
    public void verifyMessage(String expectedMsg) {
        response.then().body("message", equalTo(expectedMsg));
    }

    @Then("plant API response error for {string} should be {string}")
    public void verifyFieldError(String field, String expectedMsg) {
        response.then().body("errors." + field, equalTo(expectedMsg));
    }

    @Then("plant API response body should contain {string}")
    public void verifyBodyContains(String expectedText) {
        assertTrue("Expected response body to contain: " + expectedText + "\nActual: " + response.asString(),
                response.asString().contains(expectedText));
    }

    @Then("plant API response data.price should equal {double}")
    public void verifyDataPrice(double expectedPrice) {
        double actual = response.jsonPath().getDouble("data.price");
        assertEquals(expectedPrice, actual, 0.001);
    }

    @Then("plant API response data.quantity should equal {int}")
    public void verifyDataQuantity(int expectedQty) {
        int actual = response.jsonPath().getInt("data.quantity");
        assertEquals(expectedQty, actual);
    }

    @Then("plant API response data.name should be {string}")
    public void verifyDataName(String expectedName) {
        response.then().body("data.name", equalTo(expectedName));
    }

    @Then("plant API response data.lowStock should be {word}")
    public void verifyDataLowStock(String expected) {
        response.then().body("data.lowStock", equalTo(Boolean.parseBoolean(expected)));
    }

    @Then("plant API response data.id should match updated plant {string}")
    public void verifyDataIdMatches(String originalName) {
        assertEquals(lastTrackedPlantId.intValue(), response.jsonPath().getInt("data.id"));
    }

    @Then("plant API list should contain {string} and {string}")
    public void verifyListContainsTwo(String n1, String n2) {
        List<String> names = response.jsonPath().getList("data.content.name");
        assertNotNull("data.content.name should not be null", names);
        assertTrue("Expected " + n1 + " in " + names, names.contains(n1));
        assertTrue("Expected " + n2 + " in " + names, names.contains(n2));
    }

    @Then("plant API list should not contain {string}")
    public void verifyListExcludes(String name) {
        List<String> names = response.jsonPath().getList("data.content.name");
        assertNotNull("data.content.name should not be null", names);
        assertFalse("Did not expect " + name + " in " + names, names.contains(name));
    }

    @Then("plants should appear in order {string}, {string}, {string}")
    public void verifyOrder(String first, String second, String third) {
        List<String> names = response.jsonPath().getList("data.content.name");
        assertNotNull("data.content.name should not be null", names);
        int i1 = names.indexOf(first);
        int i2 = names.indexOf(second);
        int i3 = names.indexOf(third);
        assertTrue("Expected all three plants in " + names, i1 != -1 && i2 != -1 && i3 != -1);
        assertTrue("Expected order " + first + " < " + second + " < " + third + " in " + names,
                i1 < i2 && i2 < i3);
    }

    @Then("subsequent GET for deleted plant {string} should return {int}")
    public void verifyDeletedGetReturns404(String name, int expectedStatus) {
        Integer id = plantIds.get(name);
        assertNotNull(id);
        given().spec(ApiAuthHelper.adminSpec())
                .when().get(PLANTS_PATH + "/" + id)
                .then().statusCode(expectedStatus);
    }

    private int ensureCategory(String name, Integer parentId) {
        Response listRes = given().spec(ApiAuthHelper.adminSpec())
                .queryParam("page", 1).queryParam("size", 100)
                .when().get(CATEGORIES_PATH);
        List<Map<String, Object>> items = listRes.jsonPath().getList("data.content");
        if (items != null) {
            for (Map<String, Object> item : items) {
                boolean sameName = name.equalsIgnoreCase((String) item.get("name"));
                boolean sameParent = Objects.equals(parentId, item.get("parentId"));
                if (sameName && sameParent) {
                    return (Integer) item.get("id");
                }
            }
        }
        Map<String, Object> body = new HashMap<>();
        body.put("name", name);
        body.put("parentId", parentId);
        Response res = given().spec(ApiAuthHelper.adminSpec()).body(body).when().post(CATEGORIES_PATH);
        res.then().statusCode(201);
        int id = res.jsonPath().getInt("data.id");
        cleanupCategoryIds.add(id);
        return id;
    }

    private int createPlantViaApi(String name, int categoryId, double price, int quantity) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("name", name);
        body.put("categoryId", categoryId);
        body.put("price", price);
        body.put("quantity", quantity);
        Response res = given().spec(ApiAuthHelper.adminSpec()).body(body).when().post(PLANTS_PATH);
        res.then().statusCode(201);
        int id = res.jsonPath().getInt("data.id");
        cleanupPlantIds.add(id);
        return id;
    }

    private void trackCreatedPlantIfSuccess() {
        if (response.getStatusCode() == 201) {
            Integer id = response.jsonPath().get("data.id");
            if (id != null) {
                cleanupPlantIds.add(id);
            }
        }
    }
}