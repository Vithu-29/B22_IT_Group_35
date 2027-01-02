package stepdefinitions;

import io.cucumber.java.After;
import io.cucumber.java.en.*;
import io.restassured.response.Response;
import org.openqa.selenium.WebDriver;
import pages.UsersPage;
import utils.ApiAuthHelper;
import utils.DriverFactory;
import io.cucumber.java.Scenario;
import org.openqa.selenium.OutputType;
import org.openqa.selenium.TakesScreenshot;

import java.util.*;

import static io.restassured.RestAssured.given;
import static org.junit.Assert.*;

public class UsersUiSteps {

    private static final String USERS_PATH = "/api/admin/users";
    private static final String REGISTER_PATH = "/api/client/public/auth/register";
    private static final String DASHBOARD_PATH = "/api/admin/dashboard/summary";

    private WebDriver driver;
    private UsersPage usersPage;

    private Integer seededUserId;
    private String seededUsername;
    private Integer secondUserId;
    private String secondUsername;

    private void initPage() {
        if (driver == null) {
            driver = DriverFactory.getDriver();
            usersPage = new UsersPage(driver);
        }
    }

    @After("@users-ui")
    public void tearDown(Scenario scenario) {
        if (scenario.isFailed() && driver instanceof TakesScreenshot) {
            byte[] screenshot = ((TakesScreenshot) driver).getScreenshotAs(OutputType.BYTES);
            scenario.attach(screenshot, "image/png", "Failure Screenshot");
        }
        DriverFactory.quitDriver();
        driver = null;
        usersPage = null;

        if (seededUserId != null) {
            given().spec(ApiAuthHelper.adminSpec()).when().patch(USERS_PATH + "/" + seededUserId + "/activate");
            seededUserId = null;
            seededUsername = null;
        }
        if (secondUserId != null) {
            given().spec(ApiAuthHelper.adminSpec()).when().patch(USERS_PATH + "/" + secondUserId + "/activate");
            secondUserId = null;
            secondUsername = null;
        }
    }

    private Object[] registerClient(String tag, boolean deactivate) {
        String suffix = UUID.randomUUID().toString().replaceAll("[^a-z0-9]", "").substring(0, 6);
        String username = "u_" + tag + "_" + suffix;
        String email = tag + "_" + suffix + "@qa.test";

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("fullName", "QA User " + tag);
        body.put("email", email);
        body.put("username", username);
        body.put("password", "QaTest1234");
        body.put("confirmPassword", "QaTest1234");

        Response regRes = given().contentType("application/json").body(body).when().post(REGISTER_PATH);
        assertEquals("Failed to register client: " + regRes.asString(), 201, regRes.statusCode());

        Response findRes = given().spec(ApiAuthHelper.adminSpec()).queryParam("search", email).when().get(USERS_PATH);
        findRes.then().statusCode(200);
        List<Map<String, Object>> content =
                findRes.jsonPath().getList("data.content");
        assertNotNull(content);
        assertFalse(content.isEmpty());
        int id = ((Number) content.get(0).get("id")).intValue();

        if (deactivate) {
            given().spec(ApiAuthHelper.adminSpec()).when().patch(USERS_PATH + "/" + id + "/deactivate")
                    .then().statusCode(200);
        }
        return new Object[]{id, username};
    }

    @Given("via UI test API a fresh Client user is registered with tag {string}")
    public void seedActiveUser(String tag) {
        Object[] res = registerClient(tag, false);
        seededUserId = (Integer) res[0];
        seededUsername = (String) res[1];
    }

    @Given("via UI test API a fresh Client user is registered and deactivated with tag {string}")
    public void seedInactiveUser(String tag) {
        Object[] res = registerClient(tag, true);
        seededUserId = (Integer) res[0];
        seededUsername = (String) res[1];
    }

    @Given("via UI test API a second Client user is registered and deactivated with tag {string}")
    public void seedSecondInactiveUser(String tag) {
        Object[] res = registerClient(tag, true);
        secondUserId = (Integer) res[0];
        secondUsername = (String) res[1];
    }

    @Given("admin is signed in via UI for users")
    public void loginAdmin() {
        initPage();
        usersPage.loginAsAdmin();
    }

    @When("admin opens the users list page")
    public void openUsersList() {
        usersPage.openUsersList();
    }

    @When("admin opens the dashboard page")
    public void openDashboard() {
        usersPage.openDashboard();
    }

    @When("admin searches users for the seeded username")
    public void searchSeededUser() {
        usersPage.searchUsers(seededUsername);
    }

    @When("admin searches users for {string}")
    public void searchUsers(String query) {
        usersPage.searchUsers(query);
    }

    @When("admin selects {string} in the user status filter")
    public void selectStatusFilter(String status) {
        usersPage.selectStatusFilter(status);
    }

    @When("admin clicks the Username column header")
    public void clickUsernameHeader() {
        usersPage.clickUsernameHeader();
    }

    @When("admin clicks Deactivate on the seeded user row")
    public void clickDeactivateRow() {
        usersPage.clickActionOnRow(seededUsername, "Deactivate");
    }

    @When("admin clicks Activate on the seeded user row")
    public void clickActivateRow() {
        usersPage.clickActionOnRow(seededUsername, "Activate");
    }

    @When("admin cancels the deactivate confirmation dialog")
    public void cancelDeactivateDialog() {
        usersPage.cancelModal();
    }

    @When("admin confirms the deactivate dialog")
    public void confirmDeactivateDialog() {
        usersPage.confirmDeactivateModal();
    }

    @When("admin records the API dashboard user counts")
    public void recordDashboardUsers() {
        given().spec(ApiAuthHelper.adminSpec()).when().get(DASHBOARD_PATH).then().statusCode(200);
    }

    @When("admin deactivates the seeded user via API")
    public void deactivateViaApi() {
        given().spec(ApiAuthHelper.adminSpec()).when().patch(USERS_PATH + "/" + seededUserId + "/deactivate")
                .then().statusCode(200);
    }

    @Then("the users page should display {string}")
    public void verifyDisplays(String text) {
        usersPage.waitForText(text);
        assertTrue("Expected text: " + text, usersPage.getPageText().contains(text));
    }

    @Then("the user deactivate dialog should display {string}")
    public void verifyDialog(String text) {
        usersPage.waitForText(text);
        assertTrue(usersPage.getPageText().contains(text));
    }

    @Then("the users table should display columns {string}, {string}, {string}, {string}")
    public void verifyColumns(String c1, String c2, String c3, String c4) {
        String text = usersPage.getPageText();
        assertTrue(text.contains(c1) && text.contains(c2) && text.contains(c3) && text.contains(c4));
    }

    @Then("the seeded user row should be visible with status {string}")
    public void verifySeededRowStatus(String status) {
        usersPage.waitForText(seededUsername);
        String rowText = usersPage.getRowText(seededUsername);
        assertTrue("Expected status " + status + " in row: " + rowText, rowText.contains(status));
    }

    @Then("the seeded active user row should show {string} and {string}")
    public void verifyActiveRow(String badge, String action) {
        String rowText = usersPage.getRowText(seededUsername);
        assertTrue(rowText.contains(badge) && rowText.contains(action));
    }

    @Then("the seeded inactive user row should show {string} and {string}")
    public void verifyInactiveRow(String badge, String action) {
        String rowText = usersPage.getRowText(secondUsername);
        assertTrue(rowText.contains(badge) && rowText.contains(action));
    }

    @Then("the seeded user row should show {string} and exclude {string}, {string}, {string}")
    public void verifyLimitedActions(String allowed, String ex1, String ex2, String ex3) {
        String rowText = usersPage.getRowText(seededUsername);
        assertTrue(rowText.contains(allowed));
        assertFalse(rowText.contains(ex1));
        assertFalse(rowText.contains(ex2));
        assertFalse(rowText.contains(ex3));
    }

    @Then("the users table should contain at least one row")
    public void verifyHasRows() {
        assertTrue("Expected at least 1 row in users table", usersPage.getTableRowCount() > 0);
    }

    @Then("the dashboard should match API category counts")
    public void verifyDashboardCategories() {
        Response api = given().spec(ApiAuthHelper.adminSpec()).when().get(DASHBOARD_PATH);
        String main = String.valueOf(api.jsonPath().getInt("data.categories.mainCategories"));
        String sub = String.valueOf(api.jsonPath().getInt("data.categories.subCategories"));
        String text = usersPage.getPageText();
        assertTrue("Expected main categories count " + main, text.contains(main));
        assertTrue("Expected sub categories count " + sub, text.contains(sub));
    }

    @Then("the dashboard should match API plant and low-stock counts")
    public void verifyDashboardPlants() {
        Response api = given().spec(ApiAuthHelper.adminSpec()).when().get(DASHBOARD_PATH);
        String total = String.valueOf(api.jsonPath().getInt("data.plants.total"));
        String low = String.valueOf(api.jsonPath().getInt("data.plants.lowStock"));
        String text = usersPage.getPageText();
        assertTrue("Expected total plants count " + total, text.contains(total));
        assertTrue("Expected low stock count " + low, text.contains(low));
    }

    @Then("the dashboard should match API user counts")
    public void verifyDashboardUsers() {
        Response api = given().spec(ApiAuthHelper.adminSpec()).when().get(DASHBOARD_PATH);
        String total = String.valueOf(api.jsonPath().getInt("data.users.total"));
        String active = String.valueOf(api.jsonPath().getInt("data.users.active"));
        String inactive = String.valueOf(api.jsonPath().getInt("data.users.inactive"));
        String text = usersPage.getPageText();
        assertTrue("Expected total users " + total, text.contains(total));
        assertTrue("Expected active users " + active, text.contains(active));
        assertTrue("Expected inactive users " + inactive, text.contains(inactive));
    }
}