package stepdefinitions;

import io.cucumber.java.After;
import io.cucumber.java.en.*;
import io.restassured.http.ContentType;
import io.restassured.response.Response;
import org.openqa.selenium.WebDriver;
import pages.RegistrationPage;
import utils.Config;
import utils.DriverFactory;
import io.cucumber.java.Scenario;
import org.openqa.selenium.OutputType;
import org.openqa.selenium.TakesScreenshot;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

import static io.restassured.RestAssured.given;
import static org.junit.Assert.*;

public class RegistrationUiSteps {

    private static final String REGISTER_API = "/api/client/public/auth/register";

    private WebDriver driver;
    private RegistrationPage registrationPage;

    private String uniqueSuffix(int len) {
        return UUID.randomUUID().toString().replace("-", "").substring(0, len);
    }

    private void initPage() {
        if (driver == null) {
            driver = DriverFactory.getDriver();
            registrationPage = new RegistrationPage(driver);
        }
    }

    @After("@registration-ui")
    public void tearDown(Scenario scenario) {
        if (scenario.isFailed() && driver instanceof TakesScreenshot) {
            byte[] screenshot = ((TakesScreenshot) driver).getScreenshotAs(OutputType.BYTES);
            scenario.attach(screenshot, "image/png", "Failure Screenshot");
        }
        DriverFactory.quitDriver();
        driver = null;
        registrationPage = null;
    }

    @Given("a fresh client account is registered and signed in via UI")
    public void registerAndLoginClient() {
        initPage();
        String s = uniqueSuffix(6);
        String username = "anush_" + s;
        String email = "anush_" + s + "@gmail.com";

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("fullName", "Anush Thambimuthu");
        body.put("email", email);
        body.put("username", username);
        body.put("password", "Anush1234");
        body.put("confirmPassword", "Anush1234");

        Response res = given()
                .baseUri(Config.getBaseUrl())
                .contentType(ContentType.JSON)
                .body(body)
                .when()
                .post(REGISTER_API);
        res.then().statusCode(201);

        String createdUsername = res.jsonPath().getString("data.username");

// Quick sanity check: can the API itself log in with this newly created user?
        Response loginCheck = given()
                .baseUri(Config.getBaseUrl())
                .contentType(ContentType.JSON)
                .body(Map.of("username", createdUsername, "password", "Anush1234"))
                .when()
                .post("/api/client/public/auth/login");
        System.out.println("API LOGIN CHECK (" + loginCheck.statusCode() + "): " + loginCheck.asString());

        registrationPage.loginAsClient(createdUsername, "Anush1234");
    }

    @When("a guest opens the client registration page")
    public void openRegistrationPage() {
        initPage();
        registrationPage.openRegisterPage();
    }

    @When("the signed-in client opens the registration page")
    public void openRegistrationPageSignedIn() {
        registrationPage.openRegisterPageExpectingRedirect();
    }

    @When("the guest submits valid unique registration details with fullName {string}, password {string}")
    public void submitValidUnique(String fullName, String password) {
        String s = uniqueSuffix(6);
        registrationPage.enterFullName(fullName);
        registrationPage.enterEmail("anush_" + s + "@gmail.com");
        registrationPage.enterUsername("anush_" + s);
        registrationPage.enterPassword(password);
        registrationPage.enterConfirmPassword(password);
        registrationPage.clickSubmit();
    }

    @When("the guest submits the empty registration form")
    public void submitEmptyForm() {
        registrationPage.enterFullName("");
        registrationPage.enterEmail("");
        registrationPage.enterUsername("");
        registrationPage.enterPassword("");
        registrationPage.enterConfirmPassword("");
        registrationPage.clickSubmit();
    }

    @When("the guest types {string} in both password fields")
    public void typeInBothPasswordFields(String password) {
        registrationPage.enterPassword(password);
        registrationPage.enterConfirmPassword(password);
    }

    @When("the guest fills registration with fullName {string}, unique email, username {string}, password {string}, confirmPassword {string}")
    public void fillWithCustomUsername(String fullName, String username, String password, String confirmPassword) {
        String s = uniqueSuffix(6);
        registrationPage.enterFullName(fullName);
        registrationPage.enterEmail("anush_" + s + "@gmail.com");
        registrationPage.enterUsername(username);
        registrationPage.enterPassword(password);
        registrationPage.enterConfirmPassword(confirmPassword);
    }

    @When("the guest fills registration with fullName {string}, unique email, unique username, password {string}, confirmPassword {string}")
    public void fillWithCustomPasswords(String fullName, String password, String confirmPassword) {
        String s = uniqueSuffix(6);
        registrationPage.enterFullName(fullName);
        registrationPage.enterEmail("anush_" + s + "@gmail.com");
        registrationPage.enterUsername("anush_" + s);
        registrationPage.enterPassword(password);
        registrationPage.enterConfirmPassword(confirmPassword);
    }

    @When("the guest fills registration with fullName {string}, email {string}, unique username, password {string}, confirmPassword {string}")
    public void fillWithCustomEmail(String fullName, String email, String password, String confirmPassword) {
        String s = uniqueSuffix(6);
        registrationPage.enterFullName(fullName);
        registrationPage.enterEmail(email);
        registrationPage.enterUsername("anush_" + s);
        registrationPage.enterPassword(password);
        registrationPage.enterConfirmPassword(confirmPassword);
    }

    @When("the guest fills registration with a {int}-character invalid email")
    public void fillWithLongInvalidEmail(int length) {
        String s = uniqueSuffix(6);
        registrationPage.enterFullName("Anush Thambimuthu");
        registrationPage.enterEmail("a".repeat(length));
        registrationPage.enterUsername("anush_" + s);
        registrationPage.enterPassword("Anush1234");
        registrationPage.enterConfirmPassword("Anush1234");
    }

    @When("the guest fills registration with a unique 4-character underscore username")
    public void fillWithFourCharUnderscoreUsername() {
        String s = uniqueSuffix(6);
        String twoChars = s.substring(0, 2);
        String username = twoChars + "_" + s.charAt(2); // e.g., a1_b (4 chars with underscore)
        registrationPage.enterFullName("Anush Thambimuthu");
        registrationPage.enterEmail("anush_" + s + "@gmail.com");
        registrationPage.enterUsername(username);
        registrationPage.enterPassword("Anush1234");
        registrationPage.enterConfirmPassword("Anush1234");
    }

    @When("the guest clicks Submit on the registration form")
    public void clickSubmit() {
        registrationPage.clickSubmit();
    }

    @Then("the registration browser should navigate to {string}")
    public void verifyNavigatedTo(String expectedPath) {
        registrationPage.waitForUrlContains(expectedPath);
        assertTrue("Expected URL to contain " + expectedPath + " but was " + registrationPage.getCurrentUrl(),
                registrationPage.getCurrentUrl().contains(expectedPath));
    }

    @Then("the registration browser should remain on {string}")
    public void verifyRemainsOn(String expectedPath) {
        assertTrue("Expected URL to remain on " + expectedPath + " but was " + registrationPage.getCurrentUrl(),
                registrationPage.getCurrentUrl().contains(expectedPath));
    }

    @Then("the registration page should display {string}")
    public void verifyPageDisplays(String expectedText) {
        registrationPage.waitForText(expectedText);
        assertTrue("Expected page to display: " + expectedText,
                registrationPage.getPageText().contains(expectedText));
    }

    @Then("both registration password fields should be masked")
    public void verifyPasswordsMasked() {
        assertEquals("password", registrationPage.getPasswordInputType());
        assertEquals("password", registrationPage.getConfirmPasswordInputType());
    }
}