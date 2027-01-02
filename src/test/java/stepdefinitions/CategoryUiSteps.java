package stepdefinitions;

import io.cucumber.java.After;
import io.cucumber.java.en.*;
import io.restassured.response.Response;
import org.openqa.selenium.WebDriver;
import pages.AdminLoginPage;
import pages.CategoryPage;
import utils.ApiAuthHelper;
import utils.CategoryTestData;
import utils.DriverFactory;
import io.cucumber.java.Scenario;
import org.openqa.selenium.OutputType;
import org.openqa.selenium.TakesScreenshot;

import java.util.*;
import java.util.stream.Collectors;

import static io.restassured.RestAssured.given;
import static org.junit.Assert.*;

public class CategoryUiSteps {

    private static final String CATEGORIES_PATH = "/api/admin/categories";

    private WebDriver driver;
    private CategoryPage categoryPage;
    private final Map<String, Integer> seededIds = new LinkedHashMap<>();
    private final List<Integer> cleanupIds = new ArrayList<>();
    private static final String PLANTS_PATH = "/api/admin/plants";
    private final List<Integer> cleanupPlantIds = new ArrayList<>();
    private Set<Object> idsBeforeForm;

    @After("@category-ui")
    public void tearDown(Scenario scenario) {
        if (scenario.isFailed() && driver instanceof TakesScreenshot) {
            byte[] screenshot = ((TakesScreenshot) driver).getScreenshotAs(OutputType.BYTES);
            scenario.attach(screenshot, "image/png", "Failure Screenshot");
        }

        // 1. Delete seeded plants first so sub-categories can be removed cleanly
        for (int i = cleanupPlantIds.size() - 1; i >= 0; i--) {
            given().spec(ApiAuthHelper.adminSpec())
                    .when().delete(PLANTS_PATH + "/" + cleanupPlantIds.get(i));
        }
        cleanupPlantIds.clear();

        // Remove categories created through the Add form, before their seeded parents
        if (idsBeforeForm != null) {
            CategoryTestData.all().stream()
                    .map(c -> c.get("id"))
                    .filter(id -> !idsBeforeForm.contains(id))
                    .forEach(CategoryTestData::deleteById);
            idsBeforeForm = null;
        }

        // 2. Delete seeded categories (children before parents)
        for (int i = cleanupIds.size() - 1; i >= 0; i--) {
            given().spec(ApiAuthHelper.adminSpec())
                    .when().delete(CATEGORIES_PATH + "/" + cleanupIds.get(i));
        }
        cleanupIds.clear();
        seededIds.clear();
        DriverFactory.quitDriver();
    }

    @Given("admin is logged into the UI")
    public void loginAsAdmin() {
        driver = DriverFactory.getDriver();
        new AdminLoginPage(driver).loginAsAdmin();
        categoryPage = new CategoryPage(driver);
    }

    @Given("via API no main category named {string} exists")
    public void deleteMainCategoryIfPresent(String name) {
        CategoryTestData.deleteMain(name);
    }

    @Given("via API a main category {string} exists")
    public void seedMainCategory(String name) {
        CategoryTestData.deleteMain(name);
        seededIds.put(name, createViaApi(name, null));
    }

    @Given("via API a sub-category {string} exists under {string}")
    public void seedSubCategory(String childName, String parentName) {
        Integer parentId = seededIds.get(parentName);
        assertNotNull("Parent not seeded: " + parentName, parentId);
        seededIds.put(childName, createViaApi(childName, parentId));
    }

    @Given("via API a sub-category {string} under {string} has {int} plants")
    public void seedSubCategoryWithPlants(String subName, String parentName, int plantCount) {
        // Remove plants left behind by an interrupted run, then their categories
        for (int i = 1; i <= plantCount; i++) {
            deletePlantIfPresent("AutoPlant" + i);
        }
        CategoryTestData.deleteMain(parentName);
        int parentId = createViaApi(parentName, null);
        int subId = createViaApi(subName, parentId);
        seededIds.put(parentName, parentId);
        seededIds.put(subName, subId);

        for (int i = 1; i <= plantCount; i++) {
            Map<String, Object> plantBody = new LinkedHashMap<>();
            plantBody.put("name", "AutoPlant" + i);
            plantBody.put("categoryId", subId);
            plantBody.put("price", 10.0);
            plantBody.put("quantity", 5);

            Response res = given()
                    .spec(ApiAuthHelper.adminSpec())
                    .body(plantBody)
                    .when()
                    .post(PLANTS_PATH);
            res.then().statusCode(201);
            cleanupPlantIds.add(res.jsonPath().getInt("data.id"));
        }
    }

    @When("admin navigates to the categories page")
    public void openCategories() {
        categoryPage.openList();
    }

    @When("admin clicks Add Category")
    public void clickAddCategory() {
        categoryPage.clickAddCategory();
    }

    @When("admin opens the Add Category form")
    public void openAddForm() {
        idsBeforeForm = CategoryTestData.all().stream()
                .map(c -> c.get("id"))
                .collect(Collectors.toSet());
        categoryPage.openAddForm();
    }

    @When("admin opens the Edit form for category {string}")
    public void openEditForm(String name) {
        Integer id = seededIds.get(name);
        assertNotNull("Category ID not found for: " + name, id);
        categoryPage.openEditForm(id);
    }

    @When("admin enters category name {string} and leaves parent as none")
    public void enterNameWithoutParent(String name) {
        categoryPage.enterName(name);
    }

    @When("admin enters category name {string} and selects parent {string}")
    public void enterNameWithParent(String name, String parentName) {
        categoryPage.enterName(name);
        categoryPage.selectParent(parentName);
    }

    @When("admin leaves category name empty and clicks Save")
    public void submitEmptyForm() {
        categoryPage.enterName("");
        categoryPage.clickSave();
    }

    @When("admin clicks Save")
    public void clickSave() {
        categoryPage.clickSave();
    }

    @When("admin clicks Cancel")
    public void clickCancel() {
        categoryPage.clickCancel();
    }

    @When("admin filters by parent {string}")
    public void filterByParent(String parentName) {
        categoryPage.filterByParent(parentName);
    }

    @When("admin clicks the Parent column header")
    public void sortByParent() {
        categoryPage.clickParentColumnHeader();
    }

    @When("admin searches for {string}")
    public void searchCategory(String query) {
        categoryPage.search(query);
    }

    @When("admin clicks Delete on category {string}")
    public void clickDelete(String name) {
        categoryPage.clickDeleteOnRow(name);
    }

    @When("admin confirms Delete in the dialog")
    public void confirmDelete() {
        categoryPage.confirmDeleteInDialog();
    }

    @Then("the Add Category form should be displayed at {string}")
    public void verifyAddFormDisplayed(String expectedPath) {
        assertTrue(categoryPage.getCurrentUrl().contains(expectedPath));
        assertTrue(categoryPage.isAddFormDisplayed());
    }

    @Then("the browser should return to {string}")
    public void verifyUrlContains(String expectedPath) {
        categoryPage.waitForUrl(expectedPath);
    }

    @Then("the page should display {string}")
    public void verifyPageDisplays(String expectedText) {
        categoryPage.waitForText(expectedText);
        assertTrue("Expected page to display: " + expectedText,
                categoryPage.getPageText().contains(expectedText));
    }

    @Then("the category list should contain {string}")
    public void verifyListContains(String name) {
        boolean found = categoryPage.getVisibleRowTexts().stream().anyMatch(row -> row.contains(name));
        assertTrue("Expected category list to contain: " + name, found);
    }

    @Then("the category list should not contain {string}")
    public void verifyListDoesNotContain(String name) {
        boolean found = categoryPage.getVisibleRowTexts().stream().anyMatch(row -> row.contains(name));
        assertFalse("Expected category list NOT to contain: " + name, found);
    }

    @Then("{string} should appear before {string} in the category list")
    public void verifyRowOrder(String first, String second) {
        List<String> rows = categoryPage.getVisibleRowTexts();
        int idx1 = -1, idx2 = -1;
        for (int i = 0; i < rows.size(); i++) {
            if (idx1 == -1 && rows.get(i).contains(first)) idx1 = i;
            if (idx2 == -1 && rows.get(i).contains(second)) idx2 = i;
        }
        assertTrue("Both rows must be visible: " + first + ", " + second, idx1 != -1 && idx2 != -1);
        assertTrue("Expected " + first + " before " + second, idx1 < idx2);
    }

    @Then("the parent dropdown should contain {string} and {string}")
    public void verifyDropdownContains(String opt1, String opt2) {
        List<String> options = categoryPage.getParentDropdownOptions();
        assertTrue("Expected '" + opt1 + "' in " + options, options.contains(opt1));
        assertTrue("Expected '" + opt2 + "' in " + options, options.contains(opt2));
    }

    @Then("the parent dropdown should not contain {string} or {string}")
    public void verifyDropdownExcludes(String opt1, String opt2) {
        List<String> options = categoryPage.getParentDropdownOptions();
        assertFalse("Did not expect '" + opt1 + "' in " + options, options.contains(opt1));
        assertFalse("Did not expect '" + opt2 + "' in " + options, options.contains(opt2));
    }

    @Then("the confirmation dialog should ask {string}")
    public void verifyDialogText(String expectedText) {
        categoryPage.waitForText(expectedText);
        assertTrue("Expected dialog text: " + expectedText,
                categoryPage.getPageText().contains(expectedText));
    }

    @Then("the category {string} should be listed with parent {string}")
    public void verifyListedWithParent(String name, String parent) {
        categoryPage.search(name);
        List<String> parents = categoryPage.getRowCells().stream()
                .filter(cells -> cells.get(1).equals(name))
                .map(cells -> cells.get(2))
                .collect(Collectors.toList());
        assertEquals("Parent column for " + name, List.of(parent), parents);
    }

    @Then("every listed category should have parent {string}")
    public void verifyEveryRowParent(String parent) {
        List<List<String>> rows = categoryPage.getRowCells();
        assertFalse("No rows listed", rows.isEmpty());
        rows.forEach(cells -> assertEquals("Parent of " + cells.get(1), parent, cells.get(2)));
    }

    @Then("main categories should be listed before sub-categories")
    public void verifyMainCategoriesFirst() {
        boolean seenSubCategory = false;
        for (List<String> cells : categoryPage.getRowCells()) {
            if (cells.get(2).equals("\u2014")) {
                assertFalse("Main category listed after a sub-category: " + cells.get(1), seenSubCategory);
            } else {
                seenSubCategory = true;
            }
        }
    }

    @Then("the Parent header should show ascending order")
    public void verifyParentHeaderAscending() {
        assertEquals("ascending", categoryPage.getParentSortState());
    }

    @Then("the name field should show the error {string}")
    public void verifyNameError(String message) {
        assertEquals(message, categoryPage.getNameError());
        assertTrue("Error should be below the field", categoryPage.isNameErrorBelowField());
        assertTrue("Form should stay open",
                categoryPage.getCurrentUrl().endsWith("/admin/categories/add"));
    }

    @Then("no category should have been created")
    public void verifyNothingCreated() {
        assertEquals(idsBeforeForm.size(), CategoryTestData.all().size());
    }

    @Then("{string} should still have exactly one child named {string}")
    public void verifyOneChild(String parent, String child) {
        long count = CategoryTestData.all().stream()
                .filter(c -> seededIds.get(parent).equals(c.get("parentId")))
                .filter(c -> child.equalsIgnoreCase((String) c.get("name")))
                .count();
        assertEquals(1, count);
    }

    @Then("the parent dropdown should list only {string} and {string}")
    public void verifyDropdownExact(String first, String second) {
        assertEquals(List.of(first, second), categoryPage.getParentDropdownOptions());
    }

    private void deletePlantIfPresent(String name) {
        Response res = given().spec(ApiAuthHelper.adminSpec())
                .queryParam("page", 1).queryParam("size", 100)
                .when().get(PLANTS_PATH);
        List<Map<String, Object>> plants = res.jsonPath().getList("data.content");
        for (Map<String, Object> plant : plants) {
            if (name.equalsIgnoreCase((String) plant.get("name"))) {
                given().spec(ApiAuthHelper.adminSpec()).when().delete(PLANTS_PATH + "/" + plant.get("id"));
            }
        }
    }

    private Integer createViaApi(String name, Integer parentId) {
        Map<String, Object> body = new HashMap<>();
        body.put("name", name);
        body.put("parentId", parentId);
        Response res = given().spec(ApiAuthHelper.adminSpec()).body(body).when().post(CATEGORIES_PATH);
        res.then().statusCode(201);
        Integer id = res.jsonPath().getInt("data.id");
        cleanupIds.add(id);
        return id;
    }
}