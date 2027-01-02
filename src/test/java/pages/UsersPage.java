package pages;

import org.openqa.selenium.*;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.Select;
import org.openqa.selenium.support.ui.WebDriverWait;
import utils.Config;

import java.time.Duration;

public class UsersPage {

    private final WebDriver driver;
    private final WebDriverWait wait;

    private final By loginUsernameInput = By.cssSelector("input[name='username'], input#username");
    private final By loginPasswordInput = By.cssSelector("input[name='password'], input#password");
    private final By submitButton = By.cssSelector("button[type='submit']");

    private final By searchInput = By.cssSelector("input#search, input[name='search'], input[type='search']");
    private final By searchButton = By.xpath("//button[normalize-space()='Search'] | //button[@type='submit' and contains(.,'Search')]");
    private final By statusSelect = By.cssSelector("select#status, select[name='status']");
    private final By usernameHeader = By.xpath("//th[contains(.,'Username')]");
    private final By modalCancelButton = By.xpath("//div[contains(@class,'modal') and contains(@class,'show')]//button[normalize-space()='Cancel']");
    private final By modalDeactivateButton = By.xpath("//div[contains(@class,'modal') and contains(@class,'show')]//button[normalize-space()='Deactivate']");

    public UsersPage(WebDriver driver) {
        this.driver = driver;
        this.wait = new WebDriverWait(driver, Duration.ofSeconds(Config.getTimeoutSeconds()));
    }

    public void loginAsAdmin() {
        driver.get(Config.getBaseUrl() + "/admin/login");
        wait.until(ExpectedConditions.visibilityOfElementLocated(loginUsernameInput)).sendKeys(Config.getAdminUsername());
        driver.findElement(loginPasswordInput).sendKeys(Config.getAdminPassword());
        driver.findElement(submitButton).click();
        wait.until(ExpectedConditions.not(ExpectedConditions.urlContains("/admin/login")));
    }

    public void openUsersList() {
        driver.get(Config.getBaseUrl() + "/admin/users");
        wait.until(ExpectedConditions.urlContains("/admin/users"));
    }

    public void openDashboard() {
        driver.get(Config.getBaseUrl() + "/admin/dashboard");
        wait.until(ExpectedConditions.urlContains("/admin/dashboard"));
    }

    public void searchUsers(String query) {
        WebElement el = wait.until(ExpectedConditions.visibilityOfElementLocated(searchInput));
        el.clear();
        el.sendKeys(query);
        clickWithScroll(searchButton);
    }

    public void selectStatusFilter(String value) {
        WebElement el = wait.until(ExpectedConditions.visibilityOfElementLocated(statusSelect));
        Select select = new Select(el);
        try {
            select.selectByValue(value);
        } catch (NoSuchElementException e) {
            select.selectByVisibleText(value.equals("ALL") ? "All" :
                    value.charAt(0) + value.substring(1).toLowerCase());
        }
    }

    public void clickUsernameHeader() {
        clickWithScroll(usernameHeader);
    }

    public void clickActionOnRow(String username, String action) {
        By btn = By.xpath("//tr[contains(.,'" + username + "')]//button[contains(.,'" + action + "')]");
        clickWithScroll(btn);
    }

    public String getRowText(String username) {
        By row = By.xpath("//tr[contains(.,'" + username + "')]");
        return wait.until(ExpectedConditions.visibilityOfElementLocated(row)).getText();
    }

    public void cancelModal() {
        clickWithScroll(modalCancelButton);
    }

    public void confirmDeactivateModal() {
        clickWithScroll(modalDeactivateButton);
    }

    public int getTableRowCount() {
        return driver.findElements(By.cssSelector("table tbody tr")).size();
    }

    public void waitForText(String expectedText) {
        wait.until(d -> {
            try {
                return d.findElement(By.tagName("body")).getText().contains(expectedText);
            } catch (StaleElementReferenceException e) {
                return false;
            }
        });
    }

    public String getPageText() {
        for (int i = 0; i < 3; i++) {
            try {
                return driver.findElement(By.tagName("body")).getText();
            } catch (StaleElementReferenceException ignored) {
            }
        }
        return "";
    }

    private void clickWithScroll(By locator) {
        JavascriptExecutor js = (JavascriptExecutor) driver;
        for (int attempt = 0; attempt < 3; attempt++) {
            try {
                WebElement el = wait.until(ExpectedConditions.presenceOfElementLocated(locator));
                js.executeScript("arguments[0].scrollIntoView({block:'center'});", el);
                wait.until(ExpectedConditions.elementToBeClickable(el)).click();
                return;
            } catch (StaleElementReferenceException e) {
                // Table re-rendered after search/filter; retry with a fresh element
            } catch (ElementClickInterceptedException e) {
                WebElement el = driver.findElement(locator);
                js.executeScript("arguments[0].click();", el);
                return;
            }
        }
        throw new StaleElementReferenceException("Element kept going stale after 3 attempts: " + locator);
    }
}