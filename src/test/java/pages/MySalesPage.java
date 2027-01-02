package pages;

import org.openqa.selenium.By;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.StaleElementReferenceException;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.Select;
import org.openqa.selenium.support.ui.WebDriverWait;
import utils.Config;

import java.time.Duration;
import java.util.List;

public final class MySalesPage {

    private final WebDriver driver;
    private final WebDriverWait wait;

    private final By salesTable = By.cssSelector("[data-testid='sales-table']");
    private final By salesBody = By.id("sales-body");
    private final By saleRows = By.cssSelector("#sales-body tr[data-id]");
    private final By successAlert = By.cssSelector("[data-testid='page-alert'] .alert-success");
    private final By sellPlantLink = By.cssSelector("[data-testid='sell-plant']");
    private final By plantSelect = By.cssSelector("[data-testid='sell-plant-select']");
    private final By quantityInput = By.cssSelector("[data-testid='sell-quantity']");
    private final By quantityError = By.cssSelector("[data-testid='sell-quantity-error']");
    private final By sellButton = By.cssSelector("[data-testid='sell-submit']");
    private final By searchInput = By.cssSelector("[data-testid='sale-search']");
    private final By searchButton = By.cssSelector("[data-testid='sale-search-button']");
    private final By customerTypeSelect = By.cssSelector("[data-testid='sale-customer-type']");
    private final By soldFromInput = By.cssSelector("[data-testid='sale-sold-from']");
    private final By soldToInput = By.cssSelector("[data-testid='sale-sold-to']");
    private final By confirmDialog = By.cssSelector("[data-testid='confirm-dialog']");
    private final By confirmMessage = By.cssSelector("[data-testid='confirm-message']");
    private final By confirmButton = By.cssSelector("[data-testid='confirm-ok']");
    private final By cancelConfirmButton = By.cssSelector("[data-testid='confirm-cancel']");

    public MySalesPage(WebDriver driver) {
        this.driver = driver;
        this.wait = new WebDriverWait(driver, Duration.ofSeconds(Config.getTimeoutSeconds()));
        this.wait.ignoring(StaleElementReferenceException.class);
    }

    public void openSalesList() {
        driver.get(Config.getBaseUrl() + "/admin/sales");
        wait.until(ExpectedConditions.visibilityOfElementLocated(salesTable));
        waitForListLoad();
    }

    public void openSellPlantForm() {
        openSalesList();
        wait.until(ExpectedConditions.elementToBeClickable(sellPlantLink)).click();
        wait.until(ExpectedConditions.urlToBe(Config.getBaseUrl() + "/admin/sales/new"));
        wait.until(ExpectedConditions.visibilityOfElementLocated(plantSelect));
    }

    public boolean isSalesHeadingVisible() {
        return wait.until(ExpectedConditions.visibilityOfElementLocated(
                By.cssSelector("[data-testid='page-title']"))).getText().trim().equals("Sales");
    }

    public boolean isSellPlantLinkVisible() {
        return wait.until(ExpectedConditions.visibilityOfElementLocated(sellPlantLink)).isDisplayed();
    }

    public void choosePlant(long plantId) {
        WebElement select = wait.until(ExpectedConditions.visibilityOfElementLocated(plantSelect));
        new Select(select).selectByValue(String.valueOf(plantId));
    }

    public void setQuantity(String quantity) {
        WebElement input = wait.until(ExpectedConditions.visibilityOfElementLocated(quantityInput));
        input.clear();
        input.sendKeys(quantity);
    }

    public void submitSale() {
        wait.until(ExpectedConditions.elementToBeClickable(sellButton)).click();
    }

    public String waitForQuantityError() {
        return wait.until(ExpectedConditions.visibilityOfElementLocated(quantityError)).getText().trim();
    }

    public String waitForSaleSuccess() {
        wait.until(ExpectedConditions.urlToBe(Config.getBaseUrl() + "/admin/sales"));
        String message = getSaleSuccessMessage();
        waitForListLoad();
        return message;
    }

    public String getSaleSuccessMessage() {
        return wait.until(ExpectedConditions.visibilityOfElementLocated(successAlert)).getText().trim();
    }

    public SaleRow waitForSaleRow(String plantName, String customer) {
        return wait.until(ignored -> findSaleRow(plantName, customer));
    }

    public boolean hasSaleRow(String plantName, String customer) {
        return findSaleRow(plantName, customer) != null;
    }

    public void waitForSaleRowToDisappear(String plantName, String customer) {
        wait.until(ignored -> !hasSaleRow(plantName, customer));
    }

    public void searchFor(String searchText) {
        WebElement input = wait.until(ExpectedConditions.visibilityOfElementLocated(searchInput));
        input.clear();
        input.sendKeys(searchText);
        wait.until(ExpectedConditions.elementToBeClickable(searchButton)).click();
    }

    public void filterByCustomerType(String customerType) {
        WebElement select = wait.until(ExpectedConditions.visibilityOfElementLocated(customerTypeSelect));
        new Select(select).selectByValue(customerType);
    }

    public void filterByDates(String fromDate, String toDate) {
        setDateValue(soldFromInput, fromDate);
        setDateValue(soldToInput, toDate);
        wait.until(ExpectedConditions.elementToBeClickable(searchButton)).click();
    }

    public void openDeleteConfirmation(long saleId) {
        By deleteButton = By.cssSelector(
                "#sales-body tr[data-id='" + saleId + "'] button.btn-delete"
        );
        wait.until(ExpectedConditions.elementToBeClickable(deleteButton)).click();
        wait.until(ExpectedConditions.visibilityOfElementLocated(confirmDialog));
    }

    public String getDeleteConfirmationText() {
        return wait.until(ExpectedConditions.visibilityOfElementLocated(confirmMessage))
                .getText().trim();
    }

    public void cancelDeleteConfirmation() {
        wait.until(ExpectedConditions.elementToBeClickable(cancelConfirmButton)).click();
        wait.until(ExpectedConditions.invisibilityOfElementLocated(confirmDialog));
    }

    public String confirmDeleteAndWaitForSuccess() {
        wait.until(ExpectedConditions.elementToBeClickable(confirmButton)).click();
        wait.until(ExpectedConditions.invisibilityOfElementLocated(confirmDialog));
        return wait.until(ExpectedConditions.visibilityOfElementLocated(successAlert))
                .getText().trim();
    }

    public String getVisibleQuantityError() {
        return wait.until(ExpectedConditions.visibilityOfElementLocated(quantityError)).getText().trim();
    }

    private SaleRow findSaleRow(String plantName, String customer) {
        List<WebElement> rows = driver.findElements(saleRows);
        for (WebElement row : rows) {
            String rowPlant = row.findElement(By.cssSelector(".sale-plant")).getText().trim();
            String rowCustomer = row.findElement(By.cssSelector(".sale-customer")).getText().trim();
            if (plantName.equals(rowPlant) && customer.equals(rowCustomer)) {
                return new SaleRow(
                        Long.parseLong(row.getAttribute("data-id")),
                        rowPlant,
                        row.findElement(By.cssSelector(".sale-quantity")).getText().trim(),
                        row.findElement(By.cssSelector(".sale-total")).getText().trim(),
                        row.findElement(By.cssSelector(".sale-date")).getText().trim(),
                        row.findElement(By.cssSelector(".sale-customer")).getText().trim()
                );
            }
        }
        return null;
    }

    private void waitForListLoad() {
        wait.until(ignored -> !driver.findElement(salesBody).getText().contains("Loading…"));
    }

    private void setDateValue(By locator, String date) {
        WebElement input = wait.until(ExpectedConditions.visibilityOfElementLocated(locator));
        ((JavascriptExecutor) driver).executeScript(
                "arguments[0].value = arguments[1];"
                        + "arguments[0].dispatchEvent(new Event('input', { bubbles: true }));"
                        + "arguments[0].dispatchEvent(new Event('change', { bubbles: true }));",
                input,
                date
        );
    }

    public record SaleRow(
            long id,
            String plantName,
            String quantity,
            String totalPrice,
            String soldDate,
            String customer
    ) {
    }
}
