package stepdefinitions;

import io.cucumber.java.After;
import io.cucumber.java.en.*;
import io.restassured.response.Response;
import utils.ApiAuthHelper;

import java.util.*;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;
import static org.junit.Assert.*;

public class CategoryApiSteps {

    private static final String CATEGORIES_PATH = "/api/admin/categories";

    private Response response;
    private final Map<String, Integer> categoryIds = new LinkedHashMap<>();
    private final List<Integer> createdIdsForCleanup = new ArrayList<>();

    @After("@category-api")
    public void cleanupCreatedCategories() {
        // Delete in reverse order so children are removed before parents
        for (int i = createdIdsForCleanup.size() - 1; i >= 0; i--) {
            Integer id = createdIdsForCleanup.get(i);
            given()
                    .spec(ApiAuthHelper.adminSpec())
                    .when()
                    .delete(CATEGORIES_PATH + "/" + id);
        }
        createdIdsForCleanup.clear();
        categoryIds.clear();
    }

    @Given("a main category {string} exists")
    public void ensureMainCategoryExists(String name) {
        Integer id = createCategory(name, null);
        categoryIds.put(name, id);
    }

    @Given("no main category named {string} exists")
    public void ensureMainCategoryDoesNotExist(String name) {
        Response listRes = given()
                .spec(ApiAuthHelper.adminSpec())
                .queryParam("page", 1)
                .queryParam("size", 100)
                .when()
                .get(CATEGORIES_PATH);

        List<Map<String, Object>> items =
                listRes.jsonPath().getList("data.content");
        if (items == null) {
            return;
        }

        Integer targetParentId = null;
        for (Map<String, Object> item : items) {
            if (name.equalsIgnoreCase((String) item.get("name")) && item.get("parentId") == null) {
                targetParentId = (Integer) item.get("id");
                break;
            }
        }
        if (targetParentId == null) {
            return;
        }

        // Delete any child categories first
        for (Map<String, Object> item : items) {
            if (targetParentId.equals(item.get("parentId"))) {
                Integer childId = (Integer) item.get("id");
                given()
                        .spec(ApiAuthHelper.adminSpec())
                        .when()
                        .delete(CATEGORIES_PATH + "/" + childId);
            }
        }

        // Now delete the main category
        given()
                .spec(ApiAuthHelper.adminSpec())
                .when()
                .delete(CATEGORIES_PATH + "/" + targetParentId);
    }

    @Given("a sub-category {string} exists under {string}")
    public void ensureSubCategoryExists(String childName, String parentName) {
        Integer parentId = categoryIds.get(parentName);
        assertNotNull("Parent category ID not found for: " + parentName, parentId);
        Integer childId = createCategory(childName, parentId);
        categoryIds.put(childName, childId);
    }

    @When("admin sends POST to create a main category named {string}")
    public void createMainCategory(String name) {
        Map<String, Object> body = new HashMap<>();
        body.put("name", name);
        body.put("parentId", null);

        response = given()
                .spec(ApiAuthHelper.adminSpec())
                .body(body)
                .when()
                .post(CATEGORIES_PATH);

        trackIfCreated(response);
    }

    @When("admin sends POST to create a sub-category named {string} under {string}")
    public void createSubCategory(String name, String parentName) {
        Integer parentId = categoryIds.get(parentName);
        assertNotNull("Parent category ID not found for: " + parentName, parentId);

        Map<String, Object> body = new HashMap<>();
        body.put("name", name);
        body.put("parentId", parentId);

        response = given()
                .spec(ApiAuthHelper.adminSpec())
                .body(body)
                .when()
                .post(CATEGORIES_PATH);

        trackIfCreated(response);
    }

    @When("admin requests the category list filtered by parent {string} with page {int} and size {int}")
    public void getCategoriesFilteredByParent(String parentName, int page, int size) {
        Integer parentId = categoryIds.get(parentName);
        assertNotNull("Parent category ID not found for: " + parentName, parentId);

        response = given()
                .spec(ApiAuthHelper.adminSpec())
                .queryParam("parentId", parentId)
                .queryParam("page", page)
                .queryParam("size", size)
                .when()
                .get(CATEGORIES_PATH);
    }

    @When("admin requests main categories excluding {string}")
    public void getMainCategoriesExcluding(String excludeName) {
        Integer excludeId = categoryIds.get(excludeName);
        assertNotNull("Category ID not found for: " + excludeName, excludeId);

        response = given()
                .spec(ApiAuthHelper.adminSpec())
                .queryParam("excludeId", excludeId)
                .when()
                .get(CATEGORIES_PATH + "/main");
    }

    @When("admin updates sub-category {string} to name {string} keeping parent {string}")
    public void updateCategory(String currentName, String newName, String parentName) {
        Integer id = categoryIds.get(currentName);
        Integer parentId = categoryIds.get(parentName);
        assertNotNull("Category ID not found for: " + currentName, id);
        assertNotNull("Parent ID not found for: " + parentName, parentId);

        Map<String, Object> body = new HashMap<>();
        body.put("name", newName);
        body.put("parentId", parentId);

        response = given()
                .spec(ApiAuthHelper.adminSpec())
                .body(body)
                .when()
                .put(CATEGORIES_PATH + "/" + id);
    }

    @When("admin requests category by ID {int}")
    public void getCategoryById(int id) {
        response = given()
                .spec(ApiAuthHelper.adminSpec())
                .when()
                .get(CATEGORIES_PATH + "/" + id);
    }

    @When("admin deletes category {string}")
    public void deleteCategoryByName(String name) {
        Integer id = categoryIds.get(name);
        assertNotNull("Category ID not found for: " + name, id);

        response = given()
                .spec(ApiAuthHelper.adminSpec())
                .when()
                .delete(CATEGORIES_PATH + "/" + id);

        if (response.statusCode() == 200) {
            createdIdsForCleanup.remove(id);
        }
    }

    @When("a guest requests the category list without a token")
    public void getCategoriesAsGuest() {
        response = given()
                .spec(ApiAuthHelper.baseSpec())
                .when()
                .get(CATEGORIES_PATH);
    }

    @When("a client requests the category list with a client token")
    public void getCategoriesAsClient() {
        response = given()
                .spec(ApiAuthHelper.clientSpec())
                .when()
                .get(CATEGORIES_PATH);
    }

    @Then("the API response status should be {int}")
    public void verifyStatus(int expectedStatus) {
        response.then().log().ifValidationFails().statusCode(expectedStatus);
    }

    @Then("the response success should be true")
    public void verifySuccessTrue() {
        response.then().body("success", equalTo(true));
    }

    @Then("the response success should be false")
    public void verifySuccessFalse() {
        response.then().body("success", equalTo(false));
    }

    @Then("the response message should be {string}")
    public void verifyMessage(String expectedMessage) {
        response.then().body("message", equalTo(expectedMessage));
    }

    @Then("the response body should contain {string}")
    public void verifyBodyContains(String expectedText) {
        assertTrue("Expected response body to contain: " + expectedText + "\nActual: " + response.asString(),
                response.asString().contains(expectedText));
    }

    @Then("the response error for field {string} should be {string}")
    public void verifyFieldError(String field, String expectedError) {
        response.then().body("errors." + field, equalTo(expectedError));
    }

    @Then("the created category name should be {string} with no parent")
    public void verifyCreatedMainCategory(String expectedName) {
        response.then()
                .body("data.id", notNullValue())
                .body("data.name", equalTo(expectedName))
                .body("data.parentId", nullValue());
    }

    @Then("the created category name should be {string} with parent {string}")
    public void verifyCreatedSubCategory(String expectedName, String parentName) {
        Integer parentId = categoryIds.get(parentName);
        response.then()
                .body("data.id", notNullValue())
                .body("data.name", equalTo(expectedName))
                .body("data.parentId", equalTo(parentId));
    }

    @Then("the returned categories should contain only {string} and {string} under {string}")
    public void verifyFilteredCategories(String first, String second, String parentName) {
        Integer parentId = categoryIds.get(parentName);
        List<Map<String, Object>> items =
                response.jsonPath().getList("data.content");
        if (items == null) {
            items = response.jsonPath().getList("data");
        }
        assertNotNull("Category list was null in response: " + response.asString(), items);

        List<String> names = new ArrayList<>();
        for (Map<String, Object> item : items) {
            names.add((String) item.get("name"));
            assertEquals("Unexpected parentId for " + item.get("name"), parentId, item.get("parentId"));
        }
        assertTrue("Expected " + first + " in " + names, names.contains(first));
        assertTrue("Expected " + second + " in " + names, names.contains(second));
        assertEquals("Expected exactly 2 filtered categories, got " + names, 2, names.size());
    }

    @Then("the main categories response should include {string} and exclude {string} and {string}")
    public void verifyMainCategoriesExcluded(String included, String excluded1, String excluded2) {
        List<String> names = response.jsonPath().getList("data.name");
        assertNotNull("Main categories list was null: " + response.asString(), names);
        assertTrue("Expected " + included + " in " + names, names.contains(included));
        assertFalse("Expected " + excluded1 + " to be absent from " + names, names.contains(excluded1));
        assertFalse("Expected " + excluded2 + " to be absent from " + names, names.contains(excluded2));
    }

    @Then("the response data field should be omitted")
    public void verifyDataOmitted() {
        assertNull("Expected data field to be omitted or null", response.jsonPath().get("data"));
    }

    private Integer createCategory(String name, Integer parentId) {
        Map<String, Object> body = new HashMap<>();
        body.put("name", name);
        body.put("parentId", parentId);

        Response res = given()
                .spec(ApiAuthHelper.adminSpec())
                .body(body)
                .when()
                .post(CATEGORIES_PATH);

        res.then().log().ifValidationFails().statusCode(201);
        Integer id = res.jsonPath().getInt("data.id");
        createdIdsForCleanup.add(id);
        return id;
    }

    private void trackIfCreated(Response res) {
        if (res.statusCode() == 201) {
            Integer id = res.jsonPath().getInt("data.id");
            createdIdsForCleanup.add(id);
        }
    }
}