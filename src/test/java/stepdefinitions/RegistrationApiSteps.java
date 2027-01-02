package stepdefinitions;

import io.cucumber.java.en.*;
import io.restassured.http.ContentType;
import io.restassured.response.Response;
import utils.Config;
import utils.RegistrationData;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;
import static org.junit.Assert.assertEquals;

public class RegistrationApiSteps {

    private static final String REGISTER_PATH = "/api/client/public/auth/register";

    private Response response;
    private String seededEmail;
    private RegistrationData.Client inactiveClient;
    private String sentFullName;
    private String sentUsername;
    private String expectedTrimmedFullName;
    private String expectedTrimmedEmail;
    private String expectedTrimmedUsername;

    private String uniqueSuffix(int len) {
        return UUID.randomUUID().toString().replace("-", "").substring(0, len);
    }

    private Map<String, Object> buildPayload(String fullName, String email, String username,
                                             String password, String confirmPassword) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("fullName", fullName);
        body.put("email", email);
        body.put("username", username);
        body.put("password", password);
        body.put("confirmPassword", confirmPassword);
        return body;
    }

    private Response postRegister(Map<String, Object> body) {
        return given()
                .baseUri(Config.getBaseUrl())
                .contentType(ContentType.JSON)
                .body(body)
                .when()
                .post(REGISTER_PATH);
    }

    @Given("a client is already registered via API")
    public void seedExistingClient() {
        String s = uniqueSuffix(6);
        seededEmail = "anush_" + s + "@gmail.com";
        Response res = postRegister(buildPayload(
                "Anush Thambimuthu", seededEmail, "anush_" + s, "Anush1234", "Anush1234"
        ));
        res.then().statusCode(201);
    }

    @Given("an inactive client exists for the registration API")
    public void seedInactiveClient() {
        inactiveClient = RegistrationData.createInactiveClient();
    }

    @When("a guest registers using the inactive client's username in uppercase and a unique email")
    public void registerInactiveUsername() {
        String s = uniqueSuffix(6);
        response = postRegister(buildPayload(
                "Anush Thambimuthu", "anush_" + s + "@gmail.com", inactiveClient.username().toUpperCase(),
                "Anush1234", "Anush1234"
        ));
    }

    @When("a guest registers with unique fullName {string}, password {string} and confirmPassword {string}")
    public void registerValidUnique(String fullName, String password, String confirmPassword) {
        String s = uniqueSuffix(6);
        response = postRegister(buildPayload(
                fullName, "anush_" + s + "@gmail.com", "anush_" + s, password, confirmPassword
        ));
    }

    @When("a guest registers with padded unique identity fields and password {string}")
    public void registerWithPadding(String password) {
        String s = uniqueSuffix(6);
        expectedTrimmedFullName = "Anush Thambimuthu";
        expectedTrimmedEmail = "anush_" + s + "@gmail.com";
        expectedTrimmedUsername = "anush_" + s;

        response = postRegister(buildPayload(
                " " + expectedTrimmedFullName + " ",
                " " + expectedTrimmedEmail + " ",
                " " + expectedTrimmedUsername + " ",
                password,
                password
        ));
    }

    @When("a guest registers with fullName {string}, unique email, unique username, password {string}, confirmPassword {string}")
    public void registerCustomFullNameAndPasswords(String fullName, String password, String confirmPassword) {
        String s = uniqueSuffix(6);
        response = postRegister(buildPayload(
                fullName, "anush_" + s + "@gmail.com", "anush_" + s, password, confirmPassword
        ));
    }

    @When("a guest registers with fullName {string}, email {string}, unique username, password {string}, confirmPassword {string}")
    public void registerCustomEmail(String fullName, String email, String password, String confirmPassword) {
        String s = uniqueSuffix(6);
        response = postRegister(buildPayload(
                fullName, email, "anush_" + s, password, confirmPassword
        ));
    }

    @When("a guest registers with fullName {string}, unique email, username {string}, password {string}, confirmPassword {string}")
    public void registerCustomUsername(String fullName, String username, String password, String confirmPassword) {
        String s = uniqueSuffix(6);
        response = postRegister(buildPayload(
                fullName, "anush_" + s + "@gmail.com", username, password, confirmPassword
        ));
    }

    @When("a guest registers using the existing email in uppercase and a unique username")
    public void registerDuplicateEmailUppercase() {
        String s = uniqueSuffix(6);
        response = postRegister(buildPayload(
                "Anush Thambimuthu", seededEmail.toUpperCase(), "anush_" + s, "Anush1234", "Anush1234"
        ));
    }

    @When("a guest registers with a {int}-character fullName and unique email\\/username")
    public void registerWithExactLengthFullName(int length) {
        String s = uniqueSuffix(6);
        String prefix = "Anush ";
        String fullName = prefix + "T".repeat(length - prefix.length());
        sentFullName = fullName;
        response = postRegister(buildPayload(
                fullName, "anush_" + s + "@gmail.com", "anush_" + s, "Anush1234", "Anush1234"
        ));
    }

    @When("a guest registers with a unique {int}-character username")
    public void registerWithExactLengthUsername(int length) {
        String s = uniqueSuffix(6);
        String prefix = "anush_";
        String username = prefix + s + "0".repeat(length - prefix.length() - s.length());
        sentUsername = username;
        response = postRegister(buildPayload(
                "Anush Thambimuthu", "anush_" + s + "@gmail.com", username, "Anush1234", "Anush1234"
        ));
    }

    @Then("registration API response status should be {int}")
    public void verifyStatus(int expectedStatus) {
        response.then().statusCode(expectedStatus);
    }

    @Then("registration API response success should be {word}")
    public void verifySuccess(String expected) {
        response.then().body("success", equalTo(Boolean.parseBoolean(expected)));
    }

    @Then("registration API response message should be {string}")
    public void verifyMessage(String expectedMessage) {
        response.then().body("message", equalTo(expectedMessage));
    }

    @Then("registration API response error for {string} should be {string}")
    public void verifyFieldError(String field, String expectedMessage) {
        response.then().body("errors." + field, equalTo(expectedMessage));
    }

    @Then("registration API response data.role should be {string}")
    public void verifyRole(String expectedRole) {
        response.then().body("data.role", equalTo(expectedRole));
    }

    @Then("registration API response data.status should be {string}")
    public void verifyStatusField(String expectedStatus) {
        response.then().body("data.status", equalTo(expectedStatus));
    }

    @Then("registration API response identity fields should be trimmed")
    public void verifyTrimmedFields() {
        assertEquals(expectedTrimmedFullName, response.jsonPath().getString("data.fullName"));
        assertEquals(expectedTrimmedEmail, response.jsonPath().getString("data.email"));
        assertEquals(expectedTrimmedUsername, response.jsonPath().getString("data.username"));
    }

    @Then("registration API response data.fullName should have length {int}")
    public void verifyFullNameLength(int expectedLength) {
        String actual = response.jsonPath().getString("data.fullName");
        assertEquals(expectedLength, actual.length());
        assertEquals(sentFullName, actual);
    }

    @Then("registration API response data.username should have length {int}")
    public void verifyUsernameLength(int expectedLength) {
        String actual = response.jsonPath().getString("data.username");
        assertEquals(expectedLength, actual.length());
        assertEquals(sentUsername, actual);
    }
}