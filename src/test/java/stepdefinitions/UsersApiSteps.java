package stepdefinitions;

import io.cucumber.java.After;
import io.cucumber.java.en.*;
import io.restassured.response.Response;
import utils.ApiAuthHelper;

import java.time.Instant;
import java.util.*;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;
import static org.junit.Assert.*;

public class UsersApiSteps {

    private static final String USERS_PATH = "/api/admin/users";
    private static final String REGISTER_PATH = "/api/client/public/auth/register";
    private static final String DASHBOARD_PATH = "/api/admin/dashboard/summary";
    private static final String CATEGORIES_PATH = "/api/admin/categories";
    private static final String PLANTS_PATH = "/api/admin/plants";
    private static final String SALES_PATH = "/api/admin/sales";

    private Response response;
    private Integer seededUserId;
    private String seededUserEmail;

    private int baseMainCats, baseSubCats, basePlantsTotal, baseLowStock;
    private int baseSalesTotal, baseUsersTotal, baseUsersActive, baseUsersInactive;
    private double baseRevenue;

    private final List<Integer> cleanupSaleIds = new ArrayList<>();
    private final List<Integer> cleanupPlantIds = new ArrayList<>();
    private final List<Integer> cleanupSubCategoryIds = new ArrayList<>();
    private final List<Integer> cleanupMainCategoryIds = new ArrayList<>();

    @After("@users-api")
    public void tearDown() {
        // 1. Delete seeded sales -> plants -> sub-categories -> main categories
        for (int i = cleanupSaleIds.size() - 1; i >= 0; i--) {
            given().spec(ApiAuthHelper.adminSpec()).when().delete(SALES_PATH + "/" + cleanupSaleIds.get(i));
        }
        cleanupSaleIds.clear();

        for (int i = cleanupPlantIds.size() - 1; i >= 0; i--) {
            given().spec(ApiAuthHelper.adminSpec()).when().delete(PLANTS_PATH + "/" + cleanupPlantIds.get(i));
        }
        cleanupPlantIds.clear();

        for (int i = cleanupSubCategoryIds.size() - 1; i >= 0; i--) {
            given().spec(ApiAuthHelper.adminSpec()).when().delete(CATEGORIES_PATH + "/" + cleanupSubCategoryIds.get(i));
        }
        cleanupSubCategoryIds.clear();

        for (int i = cleanupMainCategoryIds.size() - 1; i >= 0; i--) {
            given().spec(ApiAuthHelper.adminSpec()).when().delete(CATEGORIES_PATH + "/" + cleanupMainCategoryIds.get(i));
        }
        cleanupMainCategoryIds.clear();

        // Keep seeded user active if it was deactivated during the test
        if (seededUserId != null) {
            given().spec(ApiAuthHelper.adminSpec()).when().patch(USERS_PATH + "/" + seededUserId + "/activate");
            seededUserId = null;
            seededUserEmail = null;
        }
    }

    private int ensureSubCategoryId() {
        Response listRes = given().spec(ApiAuthHelper.adminSpec()).when().get(CATEGORIES_PATH);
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
        int mainId = createCategory(null);
        return createCategory(mainId);
    }

    private int createCategory(Integer parentId) {
        String letters = UUID.randomUUID().toString().replaceAll("[^a-z]", "");
        String name = (parentId == null ? "Main" : "Sub") + (letters + "abcdef").substring(0, 5);
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("name", name);
        if (parentId != null) body.put("parentId", parentId);

        Response res = given().spec(ApiAuthHelper.adminSpec()).body(body).when().post(CATEGORIES_PATH);
        assertEquals("Failed to create category: " + res.asString(), 201, res.statusCode());
        int id = res.jsonPath().getInt("data.id");
        if (parentId == null) cleanupMainCategoryIds.add(id);
        else cleanupSubCategoryIds.add(id);
        return id;
    }

    private int createPlant(int subCategoryId, double price, int quantity) {
        String letters = UUID.randomUUID().toString().replaceAll("[^a-z]", "");
        String name = "UsrPlant" + (letters + "abcdef").substring(0, 5);
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("name", name);
        body.put("categoryId", subCategoryId);
        body.put("price", price);
        body.put("quantity", quantity);

        Response res = given().spec(ApiAuthHelper.adminSpec()).body(body).when().post(PLANTS_PATH);
        assertEquals("Failed to create plant: " + res.asString(), 201, res.statusCode());
        int id = res.jsonPath().getInt("data.id");
        cleanupPlantIds.add(id);
        return id;
    }

    @Given("via API a fresh Client user is registered with email tag {string}")
    public void registerFreshClient(String tag) {
        String suffix = UUID.randomUUID().toString().replaceAll("[^a-z0-9]", "").substring(0, 6);
        String username = "u_" + tag + "_" + suffix;
        seededUserEmail = tag + "_" + suffix + "@qa.test";

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("fullName", "QA User " + tag);
        body.put("email", seededUserEmail);
        body.put("username", username);
        body.put("password", "QaTest1234");
        body.put("confirmPassword", "QaTest1234");

        Response regRes = given()
                .contentType("application/json")
                .body(body)
                .when()
                .post(REGISTER_PATH);
        assertEquals("Failed to register client: " + regRes.asString(), 201, regRes.statusCode());

        Response findRes = given().spec(ApiAuthHelper.adminSpec())
                .queryParam("search", seededUserEmail)
                .when().get(USERS_PATH);
        findRes.then().statusCode(200);
        List<Map<String, Object>> content =
                findRes.jsonPath().getList("data.content");
        assertNotNull(content);
        assertFalse("Registered user not found via GET /api/admin/users", content.isEmpty());
        seededUserId = ((Number) content.get(0).get("id")).intValue();
    }

    @Given("admin deactivates the seeded Client user")
    public void deactivateSeededClient() {
        assertNotNull("No seeded user to deactivate", seededUserId);
        Response res = given().spec(ApiAuthHelper.adminSpec())
                .when().patch(USERS_PATH + "/" + seededUserId + "/deactivate");
        assertEquals("Failed to deactivate seeded user: " + res.asString(), 200, res.statusCode());
    }

    @Given("admin records the baseline dashboard summary")
    public void recordBaselineDashboard() {
        Response res = given().spec(ApiAuthHelper.adminSpec()).when().get(DASHBOARD_PATH);
        res.then().statusCode(200);
        baseMainCats = res.jsonPath().getInt("data.categories.mainCategories");
        baseSubCats = res.jsonPath().getInt("data.categories.subCategories");
        basePlantsTotal = res.jsonPath().getInt("data.plants.total");
        baseLowStock = res.jsonPath().getInt("data.plants.lowStock");
        baseSalesTotal = res.jsonPath().getInt("data.sales.total");
        baseRevenue = res.jsonPath().getDouble("data.sales.revenue");
        baseUsersTotal = res.jsonPath().getInt("data.users.total");
        baseUsersActive = res.jsonPath().getInt("data.users.active");
        baseUsersInactive = res.jsonPath().getInt("data.users.inactive");
    }

    @Given("via users API a main category with {int} sub-category is created")
    public void createMainAndSub(int subCount) {
        int mainId = createCategory(null);
        for (int i = 0; i < subCount; i++) {
            createCategory(mainId);
        }
    }

    @Given("via users API plants with quantities {int}, {int}, and {int} are created")
    public void createThreePlants(int q1, int q2, int q3) {
        int subId = ensureSubCategoryId();
        createPlant(subId, 10.0, q1);
        createPlant(subId, 10.0, q2);
        createPlant(subId, 10.0, q3);
    }

    @Given("via users API a plant with price {double} and quantity {int} is created and {int} unit is sold")
    public void createPlantAndSell(double price, int plantQty, int saleQty) {
        int subId = ensureSubCategoryId();
        int plantId = createPlant(subId, price, plantQty);
        Response saleRes = given().spec(ApiAuthHelper.adminSpec())
                .body(Map.of("plantId", plantId, "quantity", saleQty))
                .when().post(SALES_PATH);
        assertEquals("Failed to create sale: " + saleRes.asString(), 201, saleRes.statusCode());
        cleanupSaleIds.add(saleRes.jsonPath().getInt("data.id"));
    }

    @When("admin sends GET users")
    public void getUsers() {
        response = given().spec(ApiAuthHelper.adminSpec()).when().get(USERS_PATH);
    }

    @When("admin sends GET users with search {string}")
    public void getUsersSearch(String search) {
        response = given().spec(ApiAuthHelper.adminSpec())
                .queryParam("search", search)
                .when().get(USERS_PATH);
    }

    @When("admin sends GET users with status {string}")
    public void getUsersStatus(String status) {
        response = given().spec(ApiAuthHelper.adminSpec())
                .queryParam("status", status)
                .when().get(USERS_PATH);
    }

    @When("admin sends GET users with page {int} and size {int}")
    public void getUsersPaginated(int page, int size) {
        response = given().spec(ApiAuthHelper.adminSpec())
                .queryParam("page", page)
                .queryParam("size", size)
                .when().get(USERS_PATH);
    }

    @When("admin sends PATCH deactivate for the seeded Client user")
    public void patchDeactivateSeeded() {
        response = given().spec(ApiAuthHelper.adminSpec())
                .when().patch(USERS_PATH + "/" + seededUserId + "/deactivate");
    }

    @When("admin sends PATCH activate for the seeded Client user")
    public void patchActivateSeeded() {
        response = given().spec(ApiAuthHelper.adminSpec())
                .when().patch(USERS_PATH + "/" + seededUserId + "/activate");
    }

    @When("admin sends PATCH deactivate for user id {int}")
    public void patchDeactivateById(int id) {
        response = given().spec(ApiAuthHelper.adminSpec())
                .when().patch(USERS_PATH + "/" + id + "/deactivate");
    }

    @When("admin sends PATCH activate for user id {int}")
    public void patchActivateById(int id) {
        response = given().spec(ApiAuthHelper.adminSpec())
                .when().patch(USERS_PATH + "/" + id + "/activate");
    }

    @When("admin sends GET dashboard summary")
    public void getDashboardSummary() {
        response = given().spec(ApiAuthHelper.adminSpec()).when().get(DASHBOARD_PATH);
    }

    @Then("users API response status should be {int}")
    public void verifyStatus(int expectedStatus) {
        response.then().statusCode(expectedStatus);
    }

    @Then("users API response success should be {word}")
    public void verifySuccess(String expected) {
        response.then().body("success", equalTo(Boolean.parseBoolean(expected)));
    }

    @Then("users API response message should be {string}")
    public void verifyMessage(String expectedMessage) {
        response.then().body("message", equalTo(expectedMessage));
    }

    @Then("all returned users should have role {string}")
    public void verifyAllRoles(String expectedRole) {
        List<Map<String, Object>> content =
                response.jsonPath().getList("data.content");
        assertNotNull(content);
        for (Map<String, Object> u : content) {
            assertEquals(expectedRole, u.get("role"));
        }
    }

    @Then("all returned users should have status {string}")
    public void verifyAllStatuses(String expectedStatus) {
        List<Map<String, Object>> content =
                response.jsonPath().getList("data.content");
        assertNotNull(content);
        for (Map<String, Object> u : content) {
            assertEquals(expectedStatus, u.get("status"));
        }
    }

    @Then("the users list should contain the seeded Client user")
    public void verifySeededUserPresent() {
        List<Map<String, Object>> content =
                response.jsonPath().getList("data.content");
        assertNotNull(content);
        boolean found = content.stream().anyMatch(u -> seededUserId.equals(((Number) u.get("id")).intValue()));
        assertTrue("Expected seeded user ID " + seededUserId + " in response", found);
    }

    @Then("the users list should have size {int}")
    public void verifyListSize(int expectedSize) {
        List<Map<String, Object>> content =
                response.jsonPath().getList("data.content");
        assertNotNull(content);
        assertEquals(expectedSize, content.size());
    }

    @Then("page 1 user should be registered at or after page 2 user")
    public void verifyNewestFirst() {
        Response p1 = given().spec(ApiAuthHelper.adminSpec())
                .queryParam("page", 1).queryParam("size", 1)
                .when().get(USERS_PATH);
        p1.then().statusCode(200);
        Instant t1 = Instant.parse(p1.jsonPath().getString("data.content[0].registeredAt"));
        Instant t2 = Instant.parse(response.jsonPath().getString("data.content[0].registeredAt"));
        assertFalse("Expected newest registration first: " + t1 + " vs " + t2, t1.isBefore(t2));
    }

    @Then("the returned user should have status {string}")
    public void verifyReturnedStatus(String expectedStatus) {
        response.then().body("data.status", equalTo(expectedStatus));
    }

    @Then("dashboard category counts should increase by {int} main and {int} sub")
    public void verifyCategoryDelta(int dMain, int dSub) {
        assertEquals(baseMainCats + dMain, response.jsonPath().getInt("data.categories.mainCategories"));
        assertEquals(baseSubCats + dSub, response.jsonPath().getInt("data.categories.subCategories"));
    }

    @Then("dashboard plant counts should increase by {int} total and {int} lowStock")
    public void verifyPlantDelta(int dTotal, int dLow) {
        assertEquals(basePlantsTotal + dTotal, response.jsonPath().getInt("data.plants.total"));
        assertEquals(baseLowStock + dLow, response.jsonPath().getInt("data.plants.lowStock"));
    }

    @Then("dashboard sales should increase by {int} total and {double} revenue")
    public void verifySalesDelta(int dTotal, double dRev) {
        assertEquals(baseSalesTotal + dTotal, response.jsonPath().getInt("data.sales.total"));
        assertEquals(baseRevenue + dRev, response.jsonPath().getDouble("data.sales.revenue"), 0.01);
    }

    @Then("dashboard users should reflect {int} more total, {int} more active, and {int} more inactive")
    public void verifyUserDelta(int dTotal, int dActive, int dInactive) {
        assertEquals(baseUsersTotal + dTotal, response.jsonPath().getInt("data.users.total"));
        assertEquals(baseUsersActive + dActive, response.jsonPath().getInt("data.users.active"));
        assertEquals(baseUsersInactive + dInactive, response.jsonPath().getInt("data.users.inactive"));
    }

    @Then("dashboard total users should equal active plus inactive")
    public void verifyUserReconciliation() {
        int total = response.jsonPath().getInt("data.users.total");
        int active = response.jsonPath().getInt("data.users.active");
        int inactive = response.jsonPath().getInt("data.users.inactive");
        assertEquals(active + inactive, total);
    }

    @Then("dashboard sales should show {int} total and {double} revenue")
    public void verifyExactSales(int expectedTotal, double expectedRev) {
        assertEquals(expectedTotal, response.jsonPath().getInt("data.sales.total"));
        assertEquals(expectedRev, response.jsonPath().getDouble("data.sales.revenue"), 0.01);
    }
}