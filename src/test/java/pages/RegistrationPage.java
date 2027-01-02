package pages;

import org.openqa.selenium.By;
import org.openqa.selenium.StaleElementReferenceException;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;
import utils.Config;
import org.openqa.selenium.JavascriptExecutor;

import java.time.Duration;

public class RegistrationPage {

    private final WebDriver driver;
    private final WebDriverWait wait;

    private final By fullNameInput = By.cssSelector("input[name='fullName'], input#fullName");
    private final By emailInput = By.cssSelector("input[name='email'], input#email");
    private final By usernameInput = By.cssSelector("input[name='username'], input#username");
    private final By passwordInput = By.cssSelector("input[name='password'], input#password");
    private final By confirmPasswordInput = By.cssSelector("input[name='confirmPassword'], input#confirmPassword");
    private final By submitButton = By.cssSelector("button[type='submit']");

    // Client login inputs (used in ACC-UI-008)
    private final By loginUsernameInput = By.cssSelector("input[name='username'], input#username");
    private final By loginPasswordInput = By.cssSelector("input[name='password'], input#password");

    public RegistrationPage(WebDriver driver) {
        this.driver = driver;
        this.wait = new WebDriverWait(driver, Duration.ofSeconds(Config.getTimeoutSeconds()));
    }

    public void openRegisterPage() {
        driver.get(Config.getBaseUrl() + "/client/register");
        wait.until(ExpectedConditions.urlContains("/client/register"));
    }

    public void openRegisterPageExpectingRedirect() {
        driver.get(Config.getBaseUrl() + "/client/register");
    }

    public void loginAsClient(String username, String password) {
        driver.get(Config.getBaseUrl() + "/client/login");

        // Wait for page scripts to finish initializing
        wait.until(d -> "complete".equals(((JavascriptExecutor) d).executeScript("return document.readyState")));

        By userLocator = By.cssSelector("[data-testid='login-username']");
        By passLocator = By.cssSelector("[data-testid='login-password']");
        By submitLocator = By.cssSelector("[data-testid='login-submit']");

        WebElement userEl = wait.until(ExpectedConditions.elementToBeClickable(userLocator));
        userEl.click();
        userEl.clear();
        userEl.sendKeys(username);

        WebElement passEl = wait.until(ExpectedConditions.elementToBeClickable(passLocator));
        passEl.click();
        passEl.clear();
        passEl.sendKeys(password);

        // Confirm the exact username is in the input before submitting
        wait.until(ExpectedConditions.attributeToBe(userLocator, "value", username));

        WebElement btn = wait.until(ExpectedConditions.elementToBeClickable(submitLocator));
        ((JavascriptExecutor) driver).executeScript("arguments[0].scrollIntoView({block: 'center'});", btn);
        btn.click();

        try {
            wait.until(ExpectedConditions.urlContains("/client/plants"));
        } catch (org.openqa.selenium.TimeoutException e) {
            throw new AssertionError(
                    "Client login did not redirect to /client/plants.\nTried username: [" + username + "]"
                            + "\nCurrent URL: " + driver.getCurrentUrl()
                            + "\nPage text:\n" + getPageText(), e
            );
        }
    }

    public void enterFullName(String value) {
        WebElement el = wait.until(ExpectedConditions.visibilityOfElementLocated(fullNameInput));
        el.clear();
        if (value != null && !value.isEmpty()) el.sendKeys(value);
    }

    public void enterEmail(String value) {
        WebElement el = wait.until(ExpectedConditions.visibilityOfElementLocated(emailInput));
        el.clear();
        if (value != null && !value.isEmpty()) el.sendKeys(value);
    }

    public void enterUsername(String value) {
        WebElement el = wait.until(ExpectedConditions.visibilityOfElementLocated(usernameInput));
        el.clear();
        if (value != null && !value.isEmpty()) el.sendKeys(value);
    }

    public void enterPassword(String value) {
        WebElement el = wait.until(ExpectedConditions.visibilityOfElementLocated(passwordInput));
        el.clear();
        if (value != null && !value.isEmpty()) el.sendKeys(value);
    }

    public void enterConfirmPassword(String value) {
        WebElement el = wait.until(ExpectedConditions.visibilityOfElementLocated(confirmPasswordInput));
        el.clear();
        if (value != null && !value.isEmpty()) el.sendKeys(value);
    }

    public void clickSubmit() {
        WebElement button = wait.until(ExpectedConditions.presenceOfElementLocated(submitButton));
        JavascriptExecutor js = (JavascriptExecutor) driver;
        js.executeScript("arguments[0].scrollIntoView({block: 'center'});", button);
        try {
            wait.until(ExpectedConditions.elementToBeClickable(button)).click();
        } catch (org.openqa.selenium.ElementClickInterceptedException e) {
            js.executeScript("arguments[0].click();", button);
        }
    }

    public String getPasswordInputType() {
        return wait.until(ExpectedConditions.visibilityOfElementLocated(passwordInput)).getAttribute("type");
    }

    public String getConfirmPasswordInputType() {
        return wait.until(ExpectedConditions.visibilityOfElementLocated(confirmPasswordInput)).getAttribute("type");
    }

    public void waitForUrl(String path) {
        wait.until(ExpectedConditions.urlToBe(Config.getBaseUrl() + path));
    }

    private WebElement fieldError(String field) {
        return wait.until(ExpectedConditions.visibilityOfElementLocated(By.id(field + "-error")));
    }

    public String getFieldError(String field) {
        return fieldError(field).getText().trim();
    }

    public boolean isFieldErrorBelowInput(String field) {
        return fieldError(field).getLocation().getY() > driver.findElement(By.id(field)).getLocation().getY();
    }

    public boolean isFieldErrorRed(String field) {
        // Chrome reports the colour as rgba(r, g, b, a)
        String[] rgb = fieldError(field).getCssValue("color").replaceAll("[^0-9,.]", "").split(",");
        return Integer.parseInt(rgb[0]) > 150 && Integer.parseInt(rgb[1]) < 100;
    }

    public Object getStoredClientSession() {
        return ((JavascriptExecutor) driver).executeScript("return window.localStorage.getItem('qa.client.session');");
    }

    public void waitForText(String expectedText) {
        try {
            wait.until(d -> {
                try {
                    return d.findElement(By.tagName("body")).getText().contains(expectedText);
                } catch (StaleElementReferenceException e) {
                    return false;
                }
            });
        } catch (org.openqa.selenium.TimeoutException e) {
            throw new AssertionError(
                    "Timed out waiting for text: \"" + expectedText + "\"\nActual page text:\n" + getPageText(), e
            );
        }
    }

    public String getPageText() {
        for (int attempt = 0; attempt < 3; attempt++) {
            try {
                return driver.findElement(By.tagName("body")).getText();
            } catch (StaleElementReferenceException e) {
                // Re-rendering
            }
        }
        return "";
    }

    public String getCurrentUrl() {
        return driver.getCurrentUrl();
    }
}