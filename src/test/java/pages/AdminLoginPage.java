package pages;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;
import utils.Config;

import java.time.Duration;

public class AdminLoginPage {

    private final WebDriver driver;
    private final WebDriverWait wait;

    private final By usernameInput = By.cssSelector("input[name='username'], input#username, input[type='text']");
    private final By passwordInput = By.cssSelector("input[name='password'], input#password, input[type='password']");
    private final By loginButton = By.cssSelector("button[type='submit'], input[type='submit']");

    public AdminLoginPage(WebDriver driver) {
        this.driver = driver;
        this.wait = new WebDriverWait(driver, Duration.ofSeconds(Config.getTimeoutSeconds()));
    }

    public void open() {
        driver.get(Config.getBaseUrl() + "/admin/login");
        wait.until(ExpectedConditions.visibilityOfElementLocated(usernameInput));
    }

    public void loginAsAdmin() {
        open();
        driver.findElement(usernameInput).clear();
        driver.findElement(usernameInput).sendKeys(Config.getAdminUsername());
        driver.findElement(passwordInput).clear();
        driver.findElement(passwordInput).sendKeys(Config.getAdminPassword());
        driver.findElement(loginButton).click();
        wait.until(ExpectedConditions.not(ExpectedConditions.urlContains("/admin/login")));
    }
}