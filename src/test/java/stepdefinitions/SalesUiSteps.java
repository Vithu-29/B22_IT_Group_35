package stepdefinitions;

import io.cucumber.java.After;
import io.cucumber.java.en.*;
import io.restassured.response.Response;
import org.openqa.selenium.WebDriver;
import pages.SalesPage;
import utils.ApiAuthHelper;
import utils.DriverFactory;
import io.cucumber.java.Scenario;
import org.openqa.selenium.OutputType;
import org.openqa.selenium.TakesScreenshot;

import java.util.*;

import static io.restassured.RestAssured.given;
import static org.junit.Assert.*;

public class SalesUiSteps {

    private static final String SALES_PATH = "/api/admin/sales";
    private static final String PLANTS_PATH = "/api/admin/plants";
    private static final String CATEGORIES_PATH = "/api/admin/categories";

    private WebDriver driver;
    private SalesPage salesPage;

    private Integer tempCategoryId;
    private Integer tempParentCategoryId;
    private final Map<String, Integer> plantIds = new LinkedHashMap<>();
    private final Map<String, String> plantNames = new LinkedHashMap<>();
    private final List<Integer> cleanupSaleIds = new ArrayList<>();
    private final List<Integer> cleanupPlantIds = new ArrayList<>();

    private void initPage() {
        if (driver == null) {
            driver = DriverFactory.getDriver();
            salesPage = new SalesPage(driver);
        }
    }

    @After("@sales-ui")
    public void tearDown(Scenario scenario) {
        if (scenario.isFailed() && driver instanceof TakesScreenshot) {
            byte[] screenshot = ((TakesScreenshot) driver).getScreenshotAs(OutputType.BYTES);
            scenario.attach(screenshot, "image/png", "Failure Screenshot");
        }
        DriverFactory.quitDriver();
        driver = null;
        salesPage = null;

        // Delete any sales created by the UI for our seeded plants
        if (!cleanupPlantIds.isEmpty()) {
            Response listRes = given().spec(ApiAuthHelper.adminSpec())
                    .queryParam("page", 1).queryParam("size", 100)
                    .when().get(SALES_PATH);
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
            given().spec(ApiAuthHelper.adminSpec()).when().delete(SALES_PATH + "/" + cleanupSaleIds.get(i));
        }
        cleanupSaleIds.clear();

        for (int i = cleanupPlantIds.size() - 1; i >= 0; i--) {
            given().spec(ApiAuthHelper.adminSpec()).when().delete(PLANTS_PATH + "/" + cleanupPlantIds.get(i));
        }
        cleanupPlantIds.clear();
        plantIds.clear();
        plantNames.clear();

        if (tempCategoryId != null) {
            given().spec(ApiAuthHelper.adminSpec()).when().delete(CATEGORIES_PATH + "/" + tempCategoryId);
            tempCategoryId = null;
        }
        if (tempParentCategoryId != null) {
            given().spec(ApiAuthHelper.adminSpec()).when().delete(CATEGORIES_PATH + "/" + tempParentCategoryId);
            tempParentCategoryId = null;
        }
    }

    private int ensureSubCategoryId() {
        if (tempCategoryId != null) return tempCategoryId;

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
                if (!categories.isEmpty()) {
                    int parentId = ((Number) categories.get(0).get("id")).intValue();
                    tempCategoryId = createSubCategory(parentId);
                    return tempCategoryId;
                }
            }
        }

        String letters = UUID.randomUUID().toString().replaceAll("[^a-z]", "");
        Response parentRes = given().spec(ApiAuthHelper.adminSpec())
                .body(Map.of("name", "Parent" + (letters + "abcdef").substring(0, 4)))
                .when().post(CATEGORIES_PATH);
        assertEquals(201, parentRes.statusCode());
        tempParentCategoryId = parentRes.jsonPath().getInt("data.id");
        tempCategoryId = createSubCategory(tempParentCategoryId);
        return tempCategoryId;
    }

    private int createSubCategory(int parentId) {
        String letters = UUID.randomUUID().toString().replaceAll("[^a-z]", "");
        Response subRes = given().spec(ApiAuthHelper.adminSpec())
                .body(Map.of("name", "Sub" + (letters + "abcdef").substring(0, 5), "parentId", parentId))
                .when().post(CATEGORIES_PATH);
        assertEquals(201, subRes.statusCode());
        return subRes.jsonPath().getInt("data.id");
    }

    @Given("via UI test API a plant {string} exists with price {double} and quantity {int}")
    public void seedPlant(String alias, double price, int quantity) {
        int catId = ensureSubCategoryId();
        String letters = UUID.randomUUID().toString().replaceAll("[^a-z]", "");
        String uniqueName = alias + (letters + "abcdef").substring(0, 4);

        Response res = given().spec(ApiAuthHelper.adminSpec())
                .body(Map.of("name", uniqueName, "categoryId", catId, "price", price, "quantity", quantity))
                .when().post(PLANTS_PATH);
        assertEquals("Failed to seed plant: " + res.asString(), 201, res.statusCode());
        int id = res.jsonPath().getInt("data.id");
        plantIds.put(alias, id);
        plantNames.put(alias, uniqueName);
        cleanupPlantIds.add(id);
    }

    @Given("via UI test API an Admin sale exists for plant {string} with quantity {int}")
    public void seedSale(String alias, int quantity) {
        Integer plantId = plantIds.get(alias);
        assertNotNull("Plant not seeded: " + alias, plantId);
        Response res = given().spec(ApiAuthHelper.adminSpec())
                .body(Map.of("plantId", plantId, "quantity", quantity))
                .when().post(SALES_PATH);
        assertEquals(201, res.statusCode());
        cleanupSaleIds.add(res.jsonPath().getInt("data.id"));
    }

    @Given("admin is signed in via UI for sales")
    public void loginAdmin() {
        initPage();
        salesPage.loginAsAdmin();
    }

    @When("admin opens the sales list page")
    public void openSalesList() {
        salesPage.openSalesList();
    }

    @When("admin opens the sell plant page")
    public void openSellPlant() {
        salesPage.openNewSalePage();
    }

    @When("admin clicks Sell Plant")
    public void clickSellPlant() {
        salesPage.clickSellPlant();
    }

    @When("admin selects seeded plant {string}, enters quantity {string}, and submits the sale")
    public void submitSale(String alias, String qty) {
        salesPage.selectPlantByValue(plantIds.get(alias));
        salesPage.enterQuantity(qty);
        salesPage.clickSubmit();
    }

    @When("admin selects seeded plant {string}, enters quantity {string}, and clicks Cancel")
    public void cancelSale(String alias, String qty) {
        salesPage.selectPlantByValue(plantIds.get(alias));
        salesPage.enterQuantity(qty);
        salesPage.clickCancel();
    }

    @When("admin selects {string} in the customer type filter")
    public void selectCustomerType(String type) {
        salesPage.selectCustomerType(type);
    }

    @When("admin searches sales for {string}")
    public void searchSales(String query) {
        salesPage.searchSales(query);
    }

    @When("admin sets soldFrom {string} and soldTo {string} and clicks Search")
    public void setDateRange(String from, String to) {
        salesPage.setDateRangeAndSearch(from, to);
    }

    @When("admin clicks the Total price column header")
    public void clickTotalPriceHeader() {
        salesPage.clickTotalPriceHeader();
    }

    @When("admin clicks Delete on the seeded sale row for {string}")
    public void clickDeleteRow(String alias) {
        salesPage.clickDeleteForPlantName(plantNames.get(alias));
    }

    @When("admin cancels the delete confirmation dialog")
    public void cancelDeleteDialog() {
        salesPage.cancelDeleteDialog();
    }

    @When("admin reloads the sales list page")
    public void reloadPage() {
        salesPage.reload();
    }

    @Then("the sales browser should navigate to {string}")
    public void verifyNavigatedTo(String path) {
        salesPage.waitForUrlContains(path);
        assertTrue(salesPage.getCurrentUrl().contains(path));
    }

    @Then("the sales browser should remain on {string}")
    public void verifyRemainsOn(String path) {
        assertTrue(salesPage.getCurrentUrl().contains(path));
    }

    @Then("the sales page should display {string}")
    public void verifyDisplays(String text) {
        salesPage.waitForText(text);
        assertTrue("Expected text: " + text, salesPage.getPageText().contains(text));
    }

    @Then("the delete confirmation dialog should mention {string}")
    public void verifyDialog(String text) {
        salesPage.waitForText(text);
        assertTrue(salesPage.getPageText().contains(text));
    }

    @Then("the plant dropdown should start with {string}")
    public void verifyDropdownStartsWith(String firstOption) {
        List<String> options = salesPage.getPlantDropdownOptions();
        assertFalse(options.isEmpty());
        assertEquals(firstOption, options.get(0));
    }

    @Then("the plant dropdown should contain seeded plant {string} with stock {int} and {string} with stock {int}")
    public void verifyDropdownContains(String p1, int s1, String p2, int s2) {
        List<String> options = salesPage.getPlantDropdownOptions();
        String expected1 = plantNames.get(p1) + " (Stock: " + s1 + ")";
        String expected2 = plantNames.get(p2) + " (Stock: " + s2 + ")";
        assertTrue("Missing option: " + expected1 + " in " + options, options.contains(expected1));
        assertTrue("Missing option: " + expected2 + " in " + options, options.contains(expected2));
    }

    @Then("the plant dropdown should exclude seeded plant {string}")
    public void verifyDropdownExcludes(String alias) {
        List<String> options = salesPage.getPlantDropdownOptions();
        String name = plantNames.get(alias);
        assertTrue("Out-of-stock plant should be excluded: " + name,
                options.stream().noneMatch(o -> o.contains(name)));
    }

    @Then("the sales table should display the seeded sale with customer {string}")
    public void verifySeededSaleRow(String customer) {
        salesPage.waitForText(customer);
        assertTrue(salesPage.getPageText().contains(customer));
    }

    @Then("the seeded sale for {string} should appear before the seeded sale for {string}")
    public void verifyOrder(String firstAlias, String secondAlias) {
        String text = salesPage.getPageText();
        int idx1 = text.indexOf(plantNames.get(firstAlias));
        int idx2 = text.indexOf(plantNames.get(secondAlias));
        assertTrue("Expected " + firstAlias + " before " + secondAlias, idx1 >= 0 && idx2 > idx1);
    }

    @Then("via UI test API plant {string} should have quantity {int}")
    public void verifyPlantStock(String alias, int expectedQty) {
        Response getRes = given().spec(ApiAuthHelper.adminSpec()).when().get(PLANTS_PATH + "/" + plantIds.get(alias));
        getRes.then().statusCode(200);
        assertEquals(expectedQty, getRes.jsonPath().getInt("data.quantity"));
    }
}