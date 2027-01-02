package stepdefinitions;

import io.cucumber.java.After;
import io.cucumber.java.en.*;
import io.restassured.response.Response;
import io.restassured.specification.RequestSpecification;
import utils.ApiAuthHelper;
import utils.Config;

import java.util.*;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;
import static org.junit.Assert.*;

public class ClientApiSteps {

    private static final String PUBLIC_PLANTS = "/api/client/public/plants";
    private static final String PUBLIC_CATEGORIES = "/api/client/public/categories";
    private static final String BUY_INFO_PATH = "/api/client/plants/{id}/buy-info";
    private static final String PURCHASES_PATH = "/api/client/purchases";
    private static final String REGISTER_PATH = "/api/client/public/auth/register";
    private static final String LOGIN_PATH = "/api/client/public/auth/login";
    private static final String ADMIN_SALES = "/api/admin/sales";
    private static final String ADMIN_PLANTS = "/api/admin/plants";
    private static final String ADMIN_CATEGORIES = "/api/admin/categories";

    private Response response;
    private String clientToken;
    private String clientUsername;

    private Integer seededMainCategoryId;
    private String seededMainCategoryName;
    private Integer seededSubCategoryId;
    private String seededSubCategoryName;
    private final List<String> childPlantNames = new ArrayList<>();
    private String unrelatedPlantName;

    private final Map<String, Integer> plantIds = new LinkedHashMap<>();
    private final Map<String, String> plantNames = new LinkedHashMap<>();
    private final List<Integer> cleanupSaleIds = new ArrayList<>();
    private final List<Integer> cleanupPlantIds = new ArrayList<>();
    private final List<Integer> cleanupSubCategoryIds = new ArrayList<>();
    private final List<Integer> cleanupMainCategoryIds = new ArrayList<>();
    private Integer createdPurchaseId;

    private RequestSpecification clientSpec() {
        assertNotNull("Client token not initialized", clientToken);
        return given()
                .contentType("application/json")
                .header("Authorization", "Bearer " + clientToken);
    }

    @After("@client-api")
    public void tearDown() {
        // 1. Delete any sales/purchases created for our seeded plants
        if (!cleanupPlantIds.isEmpty()) {
            Response listRes = given().spec(ApiAuthHelper.adminSpec())
                    .queryParam("page", 1).queryParam("size", 100)
                    .when().get(ADMIN_SALES);
            if (listRes.statusCode() == 200) {
                List<Map<String, Object>> content =
                        listRes.jsonPath().getList("data.content");
                if (content != null) {
                    for (Map<String, Object> s : content) {
                        Object pId = s.get("plantId");
                        if (pId != null && cleanupPlantIds.contains(((Number) pId).intValue())) {
                            int sId = ((Number) s.get("id")).intValue();
                            if (!cleanupSaleIds.contains(sId)) cleanupSaleIds.add(sId);
                        }
                    }
                }
            }
        }
        for (int i = cleanupSaleIds.size() - 1; i >= 0; i--) {
            given().spec(ApiAuthHelper.adminSpec()).when().delete(ADMIN_SALES + "/" + cleanupSaleIds.get(i));
        }
        cleanupSaleIds.clear();

        // 2. Delete seeded plants
        for (int i = cleanupPlantIds.size() - 1; i >= 0; i--) {
            given().spec(ApiAuthHelper.adminSpec()).when().delete(ADMIN_PLANTS + "/" + cleanupPlantIds.get(i));
        }
        cleanupPlantIds.clear();

        // 3. Delete seeded sub-categories, then main categories
        for (int i = cleanupSubCategoryIds.size() - 1; i >= 0; i--) {
            given().spec(ApiAuthHelper.adminSpec()).when().delete(ADMIN_CATEGORIES + "/" + cleanupSubCategoryIds.get(i));
        }
        cleanupSubCategoryIds.clear();

        for (int i = cleanupMainCategoryIds.size() - 1; i >= 0; i--) {
            given().spec(ApiAuthHelper.adminSpec()).when().delete(ADMIN_CATEGORIES + "/" + cleanupMainCategoryIds.get(i));
        }
        cleanupMainCategoryIds.clear();

        plantIds.clear();
        plantNames.clear();
        childPlantNames.clear();
        unrelatedPlantName = null;
        seededMainCategoryId = null;
        seededMainCategoryName = null;
        seededSubCategoryId = null;
        seededSubCategoryName = null;
        createdPurchaseId = null;
        clientToken = null;
        clientUsername = null;
    }

    private int createCategory(Integer parentId, String prefix) {
        String letters = UUID.randomUUID().toString().replaceAll("[^a-z]", "");
        String name = prefix + (letters + "abcdef").substring(0, 4);
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("name", name);
        if (parentId != null) body.put("parentId", parentId);

        Response res = given().spec(ApiAuthHelper.adminSpec()).body(body).when().post(ADMIN_CATEGORIES);
        assertEquals("Failed to create category: " + res.asString(), 201, res.statusCode());
        int id = res.jsonPath().getInt("data.id");
        if (parentId == null) {
            cleanupMainCategoryIds.add(id);
            seededMainCategoryName = name;
        } else {
            cleanupSubCategoryIds.add(id);
            seededSubCategoryName = name;
        }
        return id;
    }

    private int ensureSubCategoryId() {
        Response listRes = given().spec(ApiAuthHelper.adminSpec()).when().get(ADMIN_CATEGORIES);
        if (listRes.statusCode() == 200) {
            List<Map<String, Object>> categories =
                    listRes.jsonPath().getList("data.content");
            if (categories == null) categories = listRes.jsonPath().getList("data");
            if (categories != null) {
                for (Map<String, Object> cat : categories) {
                    if (cat.get("parentId") != null) {
                        return ((Number) cat.get("id")).intValue();
                    }
                }
            }
        }
        int mainId = createCategory(null, "CliMain");
        return createCategory(mainId, "CliSub");
    }

    private int createPlant(String alias, int subCategoryId, double price, int quantity) {
        String letters = UUID.randomUUID().toString().replaceAll("[^a-z]", "");
        String uniqueName = alias + (letters + "abcdef").substring(0, 4);
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("name", uniqueName);
        body.put("categoryId", subCategoryId);
        body.put("price", price);
        body.put("quantity", quantity);

        Response res = given().spec(ApiAuthHelper.adminSpec()).body(body).when().post(ADMIN_PLANTS);
        assertEquals("Failed to create plant: " + res.asString(), 201, res.statusCode());
        int id = res.jsonPath().getInt("data.id");
        plantIds.put(alias, id);
        plantNames.put(alias, uniqueName);
        cleanupPlantIds.add(id);
        return id;
    }

    @Given("via client test API a fresh Client user is registered and logged in")
    public void registerAndLoginClient() {
        clientUsername = Config.getClientUsername();
        String password = Config.getClientPassword();

        Response loginRes = given().contentType("application/json")
                .body(Map.of("username", clientUsername, "password", password))
                .when().post(LOGIN_PATH);
        assertEquals("Failed to login client (" + clientUsername + "): " + loginRes.asString(),
                200, loginRes.statusCode());
        clientToken = loginRes.jsonPath().getString("data.token");
        assertNotNull("Client JWT token missing from login response", clientToken);
    }

    @Given("via client test API a main category exists with {int} sub-categories and {int} plant each")
    public void seedMainWithChildrenAndPlants(int subCount, int plantEach) {
        seededMainCategoryId = createCategory(null, "Main");
        for (int i = 0; i < subCount; i++) {
            int subId = createCategory(seededMainCategoryId, "Sub");
            for (int j = 0; j < plantEach; j++) {
                String alias = "Child" + i + "_" + j;
                createPlant(alias, subId, 10.0, 5);
                childPlantNames.add(plantNames.get(alias));
            }
        }
    }

    @Given("via client test API an unrelated plant exists in another category")
    public void seedUnrelatedPlant() {
        int otherMain = createCategory(null, "OthM");
        int otherSub = createCategory(otherMain, "OthS");
        createPlant("Unrelated", otherSub, 10.0, 5);
        unrelatedPlantName = plantNames.get("Unrelated");
    }

    @Given("via client test API a main category exists with {int} sub-category")
    public void seedMainWithOneSub(int subCount) {
        seededMainCategoryId = createCategory(null, "HierM");
        seededSubCategoryId = createCategory(seededMainCategoryId, "HierS");
    }

    @Given("via client test API a plant {string} exists with price {double} and quantity {int}")
    public void seedPlant(String alias, double price, int quantity) {
        int subId = ensureSubCategoryId();
        createPlant(alias, subId, price, quantity);
    }

    @Given("via Admin API a sale reduces {string} stock by {int}")
    public void adminSaleReducesStock(String alias, int qty) {
        Response res = given().spec(ApiAuthHelper.adminSpec())
                .body(Map.of("plantId", plantIds.get(alias), "quantity", qty))
                .when().post(ADMIN_SALES);
        assertEquals(201, res.statusCode());
        cleanupSaleIds.add(res.jsonPath().getInt("data.id"));
    }

    @Given("client completes a purchase for {string} with quantity {int}")
    public void clientCompletesPurchase(String alias, int qty) {
        Response res = clientSpec()
                .body(Map.of("plantId", plantIds.get(alias), "quantity", qty))
                .when().post(PURCHASES_PATH);
        assertEquals("Failed to complete purchase: " + res.asString(), 201, res.statusCode());
        createdPurchaseId = res.jsonPath().getInt("data.id");
    }

    @When("guest sends GET public plants")
    public void getPublicPlants() {
        response = given().when().get(PUBLIC_PLANTS);
    }

    @When("guest sends GET public plants filtered by the seeded main category")
    public void getPublicPlantsFilteredByMain() {
        response = given().queryParam("categoryId", seededMainCategoryId).when().get(PUBLIC_PLANTS);
    }

    @When("guest sends GET public categories")
    public void getPublicCategories() {
        response = given().when().get(PUBLIC_CATEGORIES);
    }

    @When("guest sends GET public plant details for {string}")
    public void getPublicPlantByAlias(String alias) {
        response = given().when().get(PUBLIC_PLANTS + "/" + plantIds.get(alias));
    }

    @When("guest sends GET public plant details for id {int}")
    public void getPublicPlantById(int id) {
        response = given().when().get(PUBLIC_PLANTS + "/" + id);
    }

    @When("client sends GET buy-info for {string}")
    public void getBuyInfo(String alias) {
        response = clientSpec().pathParam("id", plantIds.get(alias)).when().get(BUY_INFO_PATH);
    }

    @When("client sends POST purchase for {string} with quantity {int}")
    public void postPurchase(String alias, int qty) {
        response = clientSpec()
                .body(Map.of("plantId", plantIds.get(alias), "quantity", qty))
                .when().post(PURCHASES_PATH);
        if (response.statusCode() == 201) {
            createdPurchaseId = response.jsonPath().getInt("data.id");
        }
    }

    @When("client sends POST purchase for {string} with no quantity")
    public void postPurchaseNoQty(String alias) {
        response = clientSpec()
                .body(Map.of("plantId", plantIds.get(alias)))
                .when().post(PURCHASES_PATH);
    }

    @When("client sends GET purchases")
    public void getPurchases() {
        response = clientSpec().when().get(PURCHASES_PATH);
    }

    @Then("client API response status should be {int}")
    public void verifyStatus(int status) {
        response.then().statusCode(status);
    }

    @Then("client API response success should be {word}")
    public void verifySuccess(String expected) {
        response.then().body("success", equalTo(Boolean.parseBoolean(expected)));
    }

    @Then("client API response message should be {string}")
    public void verifyMessage(String msg) {
        response.then().body("message", equalTo(msg));
    }

    @Then("client API response error for {string} should be {string}")
    public void verifyFieldError(String field, String msg) {
        response.then().body("errors." + field, equalTo(msg));
    }

    @Then("client API catalog page size should be {int}")
    public void verifyPageSize(int size) {
        assertEquals(size, response.jsonPath().getInt("data.size"));
    }

    @Then("the catalog response should contain both child plants and exclude the unrelated plant")
    public void verifyMainCategoryChildren() {
        List<String> names = response.jsonPath().getList("data.content.name");
        assertNotNull(names);
        for (String childName : childPlantNames) {
            assertTrue("Missing child plant: " + childName + " in " + names, names.contains(childName));
        }
        assertFalse("Unrelated plant should be excluded: " + unrelatedPlantName, names.contains(unrelatedPlantName));
    }

    @Then("the public categories should list the seeded sub-category under its main category")
    public void verifyCategoryHierarchy() {
        List<Map<String, Object>> cats =
                response.jsonPath().getList("data");
        assertNotNull(cats);
        boolean found = false;
        for (Map<String, Object> c : cats) {
            if (seededMainCategoryId.equals(((Number) c.get("id")).intValue())) {
                List<Map<String, Object>> subs =
                        (List<Map<String, Object>>) c.get("subCategories");
                if (subs != null) {
                    found = subs.stream().anyMatch(s -> seededSubCategoryId.equals(((Number) s.get("id")).intValue()));
                }
            }
        }
        assertTrue("Expected sub-category " + seededSubCategoryName + " under " + seededMainCategoryName, found);
    }

    @Then("the public plant should have stockLabel {string}, null availableQuantity, and canBuy {word}")
    public void verifyPublicPlantHiddenStock(String label, String canBuy) {
        assertEquals(label, response.jsonPath().getString("data.stockLabel"));
        assertNull("availableQuantity should be null", response.jsonPath().get("data.availableQuantity"));
        assertEquals(Boolean.parseBoolean(canBuy), response.jsonPath().getBoolean("data.canBuy"));
    }

    @Then("the public plant should have stockLabel {string}, availableQuantity {int}, and canBuy {word}")
    public void verifyPublicPlantExposedStock(String label, int qty, String canBuy) {
        assertEquals(label, response.jsonPath().getString("data.stockLabel"));
        assertEquals(qty, response.jsonPath().getInt("data.availableQuantity"));
        assertEquals(Boolean.parseBoolean(canBuy), response.jsonPath().getBoolean("data.canBuy"));
    }

    @Then("buy-info should have unitPrice {double}, availableStock {int}, and outOfStock {word}")
    public void verifyBuyInfo(double price, int stock, String outOfStock) {
        assertEquals(price, response.jsonPath().getDouble("data.unitPrice"), 0.01);
        assertEquals(stock, response.jsonPath().getInt("data.availableStock"));
        assertEquals(Boolean.parseBoolean(outOfStock), response.jsonPath().getBoolean("data.outOfStock"));
    }

    @Then("the created purchase should have quantity {int} and totalPrice {double}")
    public void verifyCreatedPurchase(int qty, double total) {
        assertEquals(qty, response.jsonPath().getInt("data.quantity"));
        assertEquals(total, response.jsonPath().getDouble("data.totalPrice"), 0.01);
    }

    @Then("via client test API buy-info for {string} should have availableStock {int}")
    public void verifyBuyInfoStock(String alias, int expectedStock) {
        Response res = clientSpec().pathParam("id", plantIds.get(alias)).when().get(BUY_INFO_PATH);
        res.then().statusCode(200);
        assertEquals(expectedStock, res.jsonPath().getInt("data.availableStock"));
    }

    @Then("via Admin API sales should include the new purchase for the Client username")
    public void verifyAdminSalesIncludesPurchase() {
        Response res = given().spec(ApiAuthHelper.adminSpec())
                .queryParam("search", clientUsername)
                .when().get(ADMIN_SALES);
        res.then().statusCode(200);
        List<Map<String, Object>> content =
                res.jsonPath().getList("data.content");
        assertNotNull(content);
        assertFalse("Expected Admin sales to contain purchase for " + clientUsername, content.isEmpty());
    }

    @Then("purchase history should contain only the seeded purchase with all required fields")
    public void verifyHistorySingle() {
        List<Map<String, Object>> content =
                response.jsonPath().getList("data.content");
        assertNotNull(content);
        Map<String, Object> item = content.stream()
                .filter(p -> createdPurchaseId.equals(((Number) p.get("id")).intValue()))
                .findFirst()
                .orElse(null);
        assertNotNull("Expected purchase ID " + createdPurchaseId + " in history", item);
        assertNotNull(item.get("unitPrice"));
        assertNotNull(item.get("totalPrice"));
        assertNotNull(item.get("quantity"));
        assertNotNull(item.get("purchaseDate"));
    }

    @Then("purchase history should show {string} before {string} with UTC dates ending in {string}")
    public void verifyHistoryOrder(String firstAlias, String secondAlias, String suffix) {
        List<Map<String, Object>> content =
                response.jsonPath().getList("data.content");
        assertNotNull(content);
        String name1 = plantNames.get(firstAlias);
        String name2 = plantNames.get(secondAlias);
        int idx1 = -1, idx2 = -1;
        for (int i = 0; i < content.size(); i++) {
            String pName = (String) content.get(i).get("plantName");
            String date = (String) content.get(i).get("purchaseDate");
            assertTrue("Expected UTC timestamp ending in " + suffix + ": " + date, date.endsWith(suffix));
            if (name1.equals(pName)) idx1 = i;
            if (name2.equals(pName)) idx2 = i;
        }
        assertTrue("Expected " + name1 + " before " + name2, idx1 >= 0 && idx2 > idx1);
    }
}