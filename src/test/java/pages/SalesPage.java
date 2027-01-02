package pages;

import org.openqa.selenium.*;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.Select;
import org.openqa.selenium.support.ui.WebDriverWait;
import utils.Config;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

public class SalesPage {

    private final WebDriver driver;
    private final WebDriverWait wait;

    private final By loginUsernameInput = By.cssSelector("input[name='username'], input#username");
    private final By loginPasswordInput = By.cssSelector("input[name='password'], input#password");
    private final By submitButton = By.cssSelector("button[type='submit']");

    private final By plantSelect = By.cssSelector("select#plantId, select[name='plantId'], select[data-testid*='plant']");
    private final By quantityInput = By.cssSelector("input#quantity, input[name='quantity']");
    private final By searchInput = By.cssSelector("input#search, input[name='search'], input[type='search']");
    private final By customerTypeSelect = By.cssSelector("select#customerType, select[name='customerType']");
    private final By soldFromInput = By.cssSelector("input#soldFrom, input[name='soldFrom']");
    private final By soldToInput = By.cssSelector("input#soldTo, input[name='soldTo']");
    private final By sellPlantButton = By.xpath("//a[contains(.,'Sell Plant')] | //button[contains(.,'Sell Plant')]");
    private final By cancelButton = By.xpath("//a[normalize-space()='Cancel'] | //button[normalize-space()='Cancel']");
    private final By searchButton = By.xpath("//button[normalize-space()='Search'] | //button[@type='submit' and contains(.,'Search')]");
    private final By totalPriceHeader = By.xpath("//th[contains(.,'Total price') or contains(.,'Total Price')]");
    private final By confirmCancelButton = By.xpath("//div[contains(@class,'modal') and contains(@class,'show')]//button[normalize-space()='Cancel']");

    public SalesPage(WebDriver driver) {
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

    public void openSalesList() {
        driver.get(Config.getBaseUrl() + "/admin/sales");
        wait.until(ExpectedConditions.urlContains("/admin/sales"));
    }

    public void openNewSalePage() {
        driver.get(Config.getBaseUrl() + "/admin/sales/new");
        wait.until(ExpectedConditions.urlContains("/admin/sales/new"));
    }

    public void clickSellPlant() {
        clickWithScroll(sellPlantButton);
    }

    public List<String> getPlantDropdownOptions() {
        WebElement selectEl = wait.until(ExpectedConditions.visibilityOfElementLocated(plantSelect));
        Select select = new Select(selectEl);
        List<String> texts = new ArrayList<>();
        for (WebElement opt : select.getOptions()) {
            texts.add(opt.getText().trim());
        }
        return texts;
    }

    public void selectPlantByValue(int plantId) {
        WebElement selectEl = wait.until(ExpectedConditions.visibilityOfElementLocated(plantSelect));
        new Select(selectEl).selectByValue(String.valueOf(plantId));
    }

    public void enterQuantity(String qty) {
        WebElement el = wait.until(ExpectedConditions.visibilityOfElementLocated(quantityInput));
        el.clear();
        if (qty != null && !qty.isEmpty()) {
            el.sendKeys(qty);
        }
    }

    public void clickSubmit() {
        clickWithScroll(submitButton);
    }

    public void clickCancel() {
        clickWithScroll(cancelButton);
    }

    public void selectCustomerType(String value) {
        WebElement el = wait.until(ExpectedConditions.visibilityOfElementLocated(customerTypeSelect));
        new Select(el).selectByValue(value);
    }

    public void searchSales(String query) {
        WebElement el = wait.until(ExpectedConditions.visibilityOfElementLocated(searchInput));
        el.clear();
        el.sendKeys(query);
        clickWithScroll(searchButton);
    }

    public void setDateRangeAndSearch(String soldFrom, String soldTo) {
        JavascriptExecutor js = (JavascriptExecutor) driver;
        WebElement fromEl = wait.until(ExpectedConditions.visibilityOfElementLocated(soldFromInput));
        WebElement toEl = wait.until(ExpectedConditions.visibilityOfElementLocated(soldToInput));
        js.executeScript("arguments[0].value = arguments[1]; arguments[0].dispatchEvent(new Event('change'));", fromEl, soldFrom);
        js.executeScript("arguments[0].value = arguments[1]; arguments[0].dispatchEvent(new Event('change'));", toEl, soldTo);
        clickWithScroll(searchButton);
    }

    public void clickTotalPriceHeader() {
        clickWithScroll(totalPriceHeader);
    }

    public void clickDeleteForPlantName(String plantName) {
        By deleteBtn = By.xpath("//tr[contains(.,'" + plantName + "')]//button[contains(.,'Delete')] | //tr[contains(.,'" + plantName + "')]//a[contains(.,'Delete')]");
        clickWithScroll(deleteBtn);
    }

    public void cancelDeleteDialog() {
        clickWithScroll(confirmCancelButton);
    }

    public void reload() {
        driver.navigate().refresh();
    }

    public void waitForUrlContains(String expectedPath) {
        wait.until(ExpectedConditions.urlContains(expectedPath));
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

    public String getCurrentUrl() {
        return driver.getCurrentUrl();
    }

    private void clickWithScroll(By locator) {
        WebElement el = wait.until(ExpectedConditions.presenceOfElementLocated(locator));
        JavascriptExecutor js = (JavascriptExecutor) driver;
        js.executeScript("arguments[0].scrollIntoView({block:'center'});", el);
        try {
            wait.until(ExpectedConditions.elementToBeClickable(el)).click();
        } catch (ElementClickInterceptedException e) {
            js.executeScript("arguments[0].click();", el);
        }
    }
}