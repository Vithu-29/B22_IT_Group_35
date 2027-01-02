package stepdefinitions;

import io.cucumber.java.After;
import io.cucumber.java.en.*;
import io.restassured.response.Response;
import org.openqa.selenium.WebDriver;
import pages.AdminLoginPage;
import pages.PlantPage;
import utils.ApiAuthHelper;
import utils.DriverFactory;
import io.cucumber.java.Scenario;
import org.openqa.selenium.OutputType;
import org.openqa.selenium.TakesScreenshot;

import java.util.*;

import static io.restassured.RestAssured.given;
import static org.junit.Assert.*;

public class PlantUiSteps {

    private static final String PLANTS_PATH = "/api/admin/plants";
    private static final String CATEGORIES_PATH = "/api/admin/categories";

    private WebDriver driver;
    private PlantPage plantPage;
    private final Map<String, Integer> categoryIds = new LinkedHashMap<>();
    private final Map<String, Integer> plantIds = new LinkedHashMap<>();
    private final List<Integer> cleanupPlantIds = new ArrayList<>();
    private final List<Integer> cleanupCategoryIds = new ArrayList<>();

    @After("@plant-ui")
    public void tearDown(Scenario scenario) {
        if (scenario.isFailed() && driver instanceof TakesScreenshot) {
            byte[] screenshot = ((TakesScreenshot) driver).getScreenshotAs(OutputType.BYTES);
            scenario.attach(screenshot, "image/png", "Failure Screenshot");
        }
        for (int i = cleanupPlantIds.size() - 1; i >= 0; i--) {
            given().spec(ApiAuthHelper.adminSpec())
                    .when().delete(PLANTS_PATH + "/" + cleanupPlantIds.get(i));
        }
        cleanupPlantIds.clear();

        for (int i = cleanupCategoryIds.size() - 1; i >= 0; i--) {
            given().spec(ApiAuthHelper.adminSpec())
                    .when().delete(CATEGORIES_PATH + "/" + cleanupCategoryIds.get(i));
        }
        cleanupCategoryIds.clear();
        categoryIds.clear();
        plantIds.clear();
        DriverFactory.quitDriver();
    }

    @Given("admin is logged into the Plant UI")
    public void loginAsAdmin() {
        driver = DriverFactory.getDriver();
        new AdminLoginPage(driver).loginAsAdmin();
        plantPage = new PlantPage(driver);
    }

    @Given("via API for Plant UI a main category {string} with sub-category {string} exists")
    public void ensureCategories(String mainName, String subName) {
        int mainId = ensureCategory(mainName, null);
        int subId = ensureCategory(subName, mainId);
        categoryIds.put(mainName, mainId);
        categoryIds.put(subName, subId);
    }

    @Given("via API for Plant UI no plant named {string} exists")
    public void deletePlantIfPresent(String name) {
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

    @Given("via API for Plant UI plant {string} exists in {string} with price {double} and quantity {int}")
    public void seedPlant(String plantName, String subName, double price, int quantity) {
        deletePlantIfPresent(plantName);
        Integer catId = categoryIds.get(subName);
        assertNotNull("Sub-category not initialized: " + subName, catId);

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("name", plantName);
        body.put("categoryId", catId);
        body.put("price", price);
        body.put("quantity", quantity);

        Response res = given().spec(ApiAuthHelper.adminSpec()).body(body).when().post(PLANTS_PATH);
        res.then().statusCode(201);
        int id = res.jsonPath().getInt("data.id");
        plantIds.put(plantName, id);
        cleanupPlantIds.add(id);
    }

    @When("admin navigates to the plants page")
    public void openPlants() {
        plantPage.openList();
    }

    @When("admin clicks Add Plant")
    public void clickAddPlant() {
        plantPage.clickAddPlant();
    }

    @When("admin opens the Add Plant form")
    public void openAddForm() {
        plantPage.openAddForm();
    }

    @When("admin opens the Edit form for plant {string}")
    public void openEditForm(String name) {
        Integer id = plantIds.get(name);
        assertNotNull("Plant ID not found: " + name, id);
        plantPage.openEditForm(id);
    }

    @When("admin opens the Edit form for missing plant ID {int}")
    public void openEditFormForMissingId(int id) {
        plantPage.openEditForm(id);
    }

    @When("admin submits the empty Add Plant form")
    public void submitEmptyForm() {
        plantPage.enterName("");
        plantPage.enterPrice("");
        plantPage.enterQuantity("");
        plantPage.clickSave();
    }

    @When("admin fills plant form with name {string}, category {string}, price {string}, quantity {string}")
    public void fillPlantForm(String name, String category, String price, String qty) {
        plantPage.enterName(name);
        plantPage.selectCategory(category);
        plantPage.enterPrice(price);
        plantPage.enterQuantity(qty);
    }

    @When("admin clicks Save on the plant form")
    public void clickSave() {
        plantPage.clickSave();
    }

    @When("admin updates plant quantity to {string} and clicks Save")
    public void updateQuantityAndSave(String qty) {
        plantPage.enterQuantity(qty);
        plantPage.clickSave();
    }

    @When("admin updates plant price to {string} and clicks Cancel")
    public void updatePriceAndCancel(String price) {
        plantPage.enterPrice(price);
        plantPage.clickCancel();
    }

    @When("admin searches plants for {string}")
    public void searchPlants(String query) {
        plantPage.search(query);
    }

    @When("admin clicks the Price column header")
    public void sortByPrice() {
        plantPage.clickPriceColumnHeader();
    }

    @When("admin clicks Delete on plant {string}")
    public void clickDelete(String name) {
        plantPage.clickDeleteOnRow(name);
    }

    @When("admin confirms Delete in the plant dialog")
    public void confirmDelete() {
        plantPage.confirmDeleteInDialog();
    }

    @Then("the Add Plant form should be displayed at {string}")
    public void verifyAddFormDisplayed(String expectedPath) {
        assertTrue(plantPage.getCurrentUrl().contains(expectedPath));
        assertTrue(plantPage.isAddFormDisplayed());
    }

    @Then("the plant browser should return to {string}")
    public void verifyUrlContains(String expectedPath) {
        assertTrue("Expected URL to contain " + expectedPath + " but was " + plantPage.getCurrentUrl(),
                plantPage.getCurrentUrl().contains(expectedPath));
    }

    @Then("the plant page should display {string}")
    public void verifyPageDisplays(String expectedText) {
        plantPage.waitForText(expectedText);
        assertTrue("Expected page to display: " + expectedText,
                plantPage.getPageText().contains(expectedText));
    }

    @Then("the category dropdown should start with {string}")
    public void verifyDropdownStartsWith(String expected) {
        List<String> options = plantPage.getSelectableCategoryOptions();
        assertFalse("Category dropdown should not be empty", options.isEmpty());
        assertEquals(expected, options.get(0));
    }

    @Then("the category dropdown should group {string} as a non-selectable heading")
    public void verifyDropdownOptgroup(String groupName) {
        List<String> groups = plantPage.getCategoryOptgroupLabels();
        assertTrue("Expected optgroup heading '" + groupName + "' in " + groups, groups.contains(groupName));
    }

    @Then("the category dropdown should offer {string} as selectable")
    public void verifyDropdownOffers(String subName) {
        List<String> options = plantPage.getSelectableCategoryOptions();
        assertTrue("Expected selectable option '" + subName + "' in " + options, options.contains(subName));
    }

    @Then("the plant list should contain {string}")
    public void verifyListContains(String name) {
        plantPage.waitForText(name);
        boolean found = plantPage.getVisibleRowTexts().stream().anyMatch(r -> r.contains(name));
        assertTrue("Expected plant list to contain: " + name, found);
    }

    @Then("the plant list should not contain {string}")
    public void verifyListDoesNotContain(String name) {
        boolean found = plantPage.getVisibleRowTexts().stream().anyMatch(r -> r.contains(name));
        assertFalse("Expected plant list NOT to contain: " + name, found);
    }

    @Then("the row for plant {string} should contain {string}")
    public void verifyRowContainsOne(String plantName, String expected) {
        plantPage.waitForText(plantName);
        String row = plantPage.getRowTextForPlant(plantName);
        assertNotNull("Row not found for plant: " + plantName, row);
        assertTrue("Expected '" + expected + "' in row: " + row, row.contains(expected));
    }

    @Then("the row for plant {string} should not contain {string}")
    public void verifyRowDoesNotContain(String plantName, String unexpected) {
        plantPage.waitForText(plantName);
        String row = plantPage.getRowTextForPlant(plantName);
        assertNotNull("Row not found for plant: " + plantName, row);
        assertFalse("Did not expect '" + unexpected + "' in row: " + row, row.contains(unexpected));
    }

    @Then("the row for plant {string} should contain {string} and {string}")
    public void verifyRowContainsTwo(String plantName, String t1, String t2) {
        plantPage.waitForText(plantName);
        String row = plantPage.getRowTextForPlant(plantName);
        assertNotNull("Row not found for plant: " + plantName, row);
        assertTrue("Expected '" + t1 + "' in row: " + row, row.contains(t1));
        assertTrue("Expected '" + t2 + "' in row: " + row, row.contains(t2));
    }

    @Then("the row for plant {string} should contain {string}, {string} and {string}")
    public void verifyRowContainsThree(String plantName, String t1, String t2, String t3) {
        plantPage.waitForText(plantName);
        String row = plantPage.getRowTextForPlant(plantName);
        assertNotNull("Row not found for plant: " + plantName, row);
        assertTrue("Expected '" + t1 + "' in row: " + row, row.contains(t1));
        assertTrue("Expected '" + t2 + "' in row: " + row, row.contains(t2));
        assertTrue("Expected '" + t3 + "' in row: " + row, row.contains(t3));
    }

    @Then("plant {string} should appear before {string} in the plant list")
    public void verifyPlantOrder(String first, String second) {
        plantPage.waitForText(first);
        List<String> rows = plantPage.getVisibleRowTexts();
        int idx1 = -1, idx2 = -1;
        for (int i = 0; i < rows.size(); i++) {
            if (idx1 == -1 && rows.get(i).contains(first)) idx1 = i;
            if (idx2 == -1 && rows.get(i).contains(second)) idx2 = i;
        }
        assertTrue("Both rows must be visible: " + first + ", " + second, idx1 != -1 && idx2 != -1);
        assertTrue("Expected " + first + " before " + second, idx1 < idx2);
    }

    @Then("the plant confirmation dialog should ask {string}")
    public void verifyDialogText(String expectedText) {
        plantPage.waitForText(expectedText);
        assertTrue("Expected dialog text: " + expectedText,
                plantPage.getPageText().contains(expectedText));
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
}