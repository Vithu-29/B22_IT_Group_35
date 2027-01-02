package stepdefinitions;

import io.cucumber.java.After;
import io.cucumber.java.en.*;
import org.openqa.selenium.WebDriver;
import pages.RegistrationPage;
import utils.Config;
import utils.DriverFactory;
import utils.RegistrationData;
import io.cucumber.java.Scenario;
import org.openqa.selenium.OutputType;
import org.openqa.selenium.TakesScreenshot;

import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

import static org.junit.Assert.*;

public class RegistrationUiSteps {

    private WebDriver driver;
    private RegistrationPage registrationPage;
    private RegistrationData.Client inactiveClient;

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

        // Register through the form: an account registered by a direct API call cannot log in
        // while the app's training bug B-01 is on.
        registrationPage.openRegisterPage();
        registrationPage.enterFullName("Anush Thambimuthu");
        registrationPage.enterEmail(email);
        registrationPage.enterUsername(username);
        registrationPage.enterPassword("Anush1234");
        registrationPage.enterConfirmPassword("Anush1234");
        registrationPage.clickSubmit();
        registrationPage.waitForUrl("/client/login");

        registrationPage.loginAsClient(username, "Anush1234");
    }

    @Given("an inactive client exists for the registration page")
    public void seedInactiveClient() {
        inactiveClient = RegistrationData.createInactiveClient();
    }

    @When("the guest fills registration with the inactive client's email")
    public void fillWithInactiveEmail() {
        String s = uniqueSuffix(6);
        registrationPage.enterFullName("Anush Thambimuthu");
        registrationPage.enterEmail(inactiveClient.email());
        registrationPage.enterUsername("anush_" + s);
        registrationPage.enterPassword("Anush1234");
        registrationPage.enterConfirmPassword("Anush1234");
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
        // three random letters/digits around an underscore, e.g. k7_q, so reruns rarely collide
        String random = Integer.toString(ThreadLocalRandom.current().nextInt(36 * 36, 36 * 36 * 36), 36);
        String username = random.substring(0, 2) + "_" + random.charAt(2);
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
        registrationPage.waitForUrl(expectedPath);
    }

    @Then("the registration browser should remain on {string}")
    public void verifyRemainsOn(String expectedPath) {
        assertEquals(Config.getBaseUrl() + expectedPath, registrationPage.getCurrentUrl());
    }

    @Then("registration field {string} should show the error {string}")
    public void verifyFieldError(String field, String expectedMessage) {
        assertEquals(expectedMessage, registrationPage.getFieldError(field));
        assertTrue("Error should be below the " + field + " field", registrationPage.isFieldErrorBelowInput(field));
        assertTrue("Error for " + field + " should be red", registrationPage.isFieldErrorRed(field));
    }

    @Then("the new client should not be signed in")
    public void verifyNoClientSession() {
        assertNull(registrationPage.getStoredClientSession());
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