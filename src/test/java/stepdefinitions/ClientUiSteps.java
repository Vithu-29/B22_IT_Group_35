package stepdefinitions;

import io.cucumber.java.After;
import io.cucumber.java.en.*;
import io.restassured.response.Response;
import org.openqa.selenium.WebDriver;
import pages.ClientPage;
import utils.ApiAuthHelper;
import utils.Config;
import utils.DriverFactory;
import io.cucumber.java.Scenario;
import org.openqa.selenium.OutputType;
import org.openqa.selenium.TakesScreenshot;

import java.util.*;

import static io.restassured.RestAssured.given;
import static org.junit.Assert.*;

public class ClientUiSteps {

    private static final String LOGIN_PATH = "/api/client/public/auth/login";
    private static final String PURCHASES_PATH = "/api/client/purchases";
    private static final String ADMIN_SALES = "/api/admin/sales";
    private static final String ADMIN_PLANTS = "/api/admin/plants";
    private static final String ADMIN_CATEGORIES = "/api/admin/categories";

    private WebDriver driver;
    private ClientPage clientPage;

    private final Map<String, Integer> plantIds = new LinkedHashMap<>();
    private final Map<String, String> plantNames = new LinkedHashMap<>();
    private final List<Integer> cleanupSaleIds = new ArrayList<>();
    private final List<Integer> cleanupPlantIds = new ArrayList<>();
    private Integer tempMainCategoryId;
    private Integer tempSubCategoryId;

    private void initPage() {
        if (driver == null) {
            driver = DriverFactory.getDriver();
            clientPage = new ClientPage(driver);
        }
    }

    @After("@client-ui")
    public void tearDown(Scenario scenario) {
        if (scenario.isFailed() && driver instanceof TakesScreenshot) {
            byte[] screenshot = ((TakesScreenshot) driver).getScreenshotAs(OutputType.BYTES);
            scenario.attach(screenshot, "image/png", "Failure Screenshot");
        }
        DriverFactory.quitDriver();
        driver = null;
        clientPage = null;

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

        // 3. Delete temp categories if created
        if (tempSubCategoryId != null) {
            given().spec(ApiAuthHelper.adminSpec()).when().delete(ADMIN_CATEGORIES + "/" + tempSubCategoryId);
            tempSubCategoryId = null;
        }
        if (tempMainCategoryId != null) {
            given().spec(ApiAuthHelper.adminSpec()).when().delete(ADMIN_CATEGORIES + "/" + tempMainCategoryId);
            tempMainCategoryId = null;
        }

        plantIds.clear();
        plantNames.clear();
    }

    private int ensureSubCategoryId() {
        if (tempSubCategoryId != null) return tempSubCategoryId;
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
        String letters = UUID.randomUUID().toString().replaceAll("[^a-z]", "");
        Response mainRes = given().spec(ApiAuthHelper.adminSpec())
                .body(Map.of("name", "UiM" + (letters + "abcd").substring(0, 4)))
                .when().post(ADMIN_CATEGORIES);
        assertEquals(201, mainRes.statusCode());
        tempMainCategoryId = mainRes.jsonPath().getInt("data.id");

        Response subRes = given().spec(ApiAuthHelper.adminSpec())
                .body(Map.of("name", "UiS" + (letters + "abcd").substring(0, 4), "parentId", tempMainCategoryId))
                .when().post(ADMIN_CATEGORIES);
        assertEquals(201, subRes.statusCode());
        tempSubCategoryId = subRes.jsonPath().getInt("data.id");
        return tempSubCategoryId;
    }

    @Given("client is signed in via UI")
    public void loginClient() {
        initPage();
        clientPage.loginAsClient();
    }

    @Given("via client UI test API a plant {string} exists with price {double} and quantity {int}")
    public void seedPlant(String alias, double price, int quantity) {
        int catId = ensureSubCategoryId();
        String letters = UUID.randomUUID().toString().replaceAll("[^a-z]", "");
        String uniqueName = alias + (letters + "abcd").substring(0, 4);

        Response res = given().spec(ApiAuthHelper.adminSpec())
                .body(Map.of("name", uniqueName, "categoryId", catId, "price", price, "quantity", quantity))
                .when().post(ADMIN_PLANTS);
        assertEquals("Failed to seed plant: " + res.asString(), 201, res.statusCode());
        int id = res.jsonPath().getInt("data.id");
        plantIds.put(alias, id);
        plantNames.put(alias, uniqueName);
        cleanupPlantIds.add(id);
    }

    @Given("via client UI test API client completes a purchase for {string} with quantity {int}")
    public void seedClientPurchase(String alias, int qty) {
        Response loginRes = given().contentType("application/json")
                .body(Map.of("username", Config.getClientUsername(), "password", Config.getClientPassword()))
                .when().post(LOGIN_PATH);
        assertEquals(200, loginRes.statusCode());
        String token = loginRes.jsonPath().getString("data.token");

        Response buyRes = given().contentType("application/json")
                .header("Authorization", "Bearer " + token)
                .body(Map.of("plantId", plantIds.get(alias), "quantity", qty))
                .when().post(PURCHASES_PATH);
        assertEquals(201, buyRes.statusCode());
    }

    @When("guest opens {string}")
    public void guestOpens(String path) {
        initPage();
        clientPage.open(path);
    }

    @When("client opens {string}")
    public void clientOpens(String path) {
        initPage();
        clientPage.open(path);
    }

    @When("client opens the buy page for seeded plant {string}")
    public void openBuyPage(String alias) {
        initPage();
        clientPage.open("/client/plants/" + plantIds.get(alias) + "/buy");
    }

    @When("guest searches catalog for seeded plant {string}")
    public void searchSeededPlant(String alias) {
        clientPage.searchCatalog(plantNames.get(alias));
    }

    @When("guest searches catalog for {string}")
    public void searchCatalog(String query) {
        clientPage.searchCatalog(query);
    }

    @When("guest clicks the seeded plant {string} name")
    public void clickSeededPlantName(String alias) {
        clientPage.clickPlantName(plantNames.get(alias));
    }

    @When("guest clicks {string}")
    public void guestClicks(String text) {
        clientPage.clickByText(text);
    }

    @When("client enters purchase quantity {string}")
    public void enterQuantity(String qty) {
        clientPage.enterQuantity(qty);
    }

    @When("client clicks Confirm Purchase")
    public void clickConfirmPurchase() {
        clientPage.clickConfirmPurchase();
    }

    @When("client clicks the Total Price column header")
    public void clickTotalPriceHeader() {
        clientPage.clickTotalPriceHeader();
    }

    @Then("the client browser should navigate to {string}")
    public void verifyUrl(String path) {
        clientPage.waitForUrlContains(path);
        assertTrue("Expected URL containing " + path + ", got " + clientPage.getCurrentUrl(),
                clientPage.getCurrentUrl().contains(path));
    }

    @Then("the client page should display {string}")
    public void verifyText(String expected) {
        clientPage.waitForText(expected);
        assertTrue("Expected text: " + expected, clientPage.getPageText().contains(expected));
    }

    @Then("the catalog card for {string} should display {string} and have Buy disabled")
    public void verifyCardDisabled(String alias, String badge) {
        String name = plantNames.get(alias);
        String cardText = clientPage.getCardTextForPlant(name);
        assertTrue("Expected badge " + badge + " in card: " + cardText, cardText.contains(badge));
        assertFalse("Expected Buy to be disabled for " + name, clientPage.isBuyEnabledForPlant(name));
    }

    @Then("the catalog card for {string} should display {string} and have Buy enabled")
    public void verifyCardEnabled(String alias, String badge) {
        String name = plantNames.get(alias);
        String cardText = clientPage.getCardTextForPlant(name);
        assertTrue("Expected badge " + badge + " in card: " + cardText, cardText.contains(badge));
        assertTrue("Expected Buy to be enabled for " + name, clientPage.isBuyEnabledForPlant(name));
    }

    @Then("the Confirm Purchase button should be disabled")
    public void verifyConfirmDisabled() {
        assertTrue("Expected Confirm Purchase button to be disabled", clientPage.isConfirmPurchaseDisabled());
    }

    @Then("the seeded purchase for {string} should appear before {string}")
    public void verifyOrder(String firstAlias, String secondAlias) {
        String text = clientPage.getPageText();
        int idx1 = text.indexOf(plantNames.get(firstAlias));
        int idx2 = text.indexOf(plantNames.get(secondAlias));
        assertTrue("Expected " + firstAlias + " before " + secondAlias, idx1 >= 0 && idx2 > idx1);
    }
}