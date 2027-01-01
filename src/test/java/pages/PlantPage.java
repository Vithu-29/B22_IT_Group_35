package pages;

import org.openqa.selenium.By;
import org.openqa.selenium.StaleElementReferenceException;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.Select;
import org.openqa.selenium.support.ui.WebDriverWait;
import utils.Config;
import java.util.Objects;

import java.time.Duration;
import java.util.List;
import java.util.stream.Collectors;

public class PlantPage {

    private final WebDriver driver;
    private final WebDriverWait wait;

    // List page
    private final By addPlantButton = By.xpath("//a[contains(.,'Add Plant')] | //button[contains(.,'Add Plant')]");
    private final By searchInput = By.cssSelector("input[type='search'], input[name='search'], input[placeholder*='Search' i]");
    private final By searchButton = By.xpath("//button[contains(.,'Search')]");
    private final By priceColumnHeader = By.cssSelector("th[data-sort='price'] button.sort-link");
    private final By tableRows = By.cssSelector("table tbody tr");

    // Add / Edit form
    private final By nameInput = By.cssSelector("input[name='name'], input#name");
    private final By categorySelect = By.cssSelector("select[name='categoryId'], select#categoryId");
    private final By priceInput = By.cssSelector("input[name='price'], input#price");
    private final By quantityInput = By.cssSelector("input[name='quantity'], input#quantity");
    private final By saveButton = By.cssSelector("button[type='submit']");
    private final By cancelButton = By.xpath("//a[contains(.,'Cancel')] | //button[contains(.,'Cancel')]");

    // Delete modal / dialog
    private final By confirmDeleteButton = By.xpath("//div[contains(@class,'modal') or @role='dialog']//button[contains(.,'Delete')]");

    public PlantPage(WebDriver driver) {
        this.driver = driver;
        this.wait = new WebDriverWait(driver, Duration.ofSeconds(Config.getTimeoutSeconds()));
    }

    public void openList() {
        driver.get(Config.getBaseUrl() + "/admin/plants");
        wait.until(ExpectedConditions.urlContains("/admin/plants"));
    }

    public void openAddForm() {
        driver.get(Config.getBaseUrl() + "/admin/plants/add");
        wait.until(ExpectedConditions.visibilityOfElementLocated(nameInput));
    }

    public void openEditForm(int id) {
        driver.get(Config.getBaseUrl() + "/admin/plants/edit/" + id);
        wait.until(ExpectedConditions.urlContains("/admin/plants/edit/" + id));
    }

    public void clickAddPlant() {
        wait.until(ExpectedConditions.elementToBeClickable(addPlantButton)).click();
        wait.until(ExpectedConditions.urlContains("/admin/plants/add"));
    }

    public boolean isAddFormDisplayed() {
        return wait.until(ExpectedConditions.visibilityOfElementLocated(nameInput)).isDisplayed()
                && driver.findElement(categorySelect).isDisplayed()
                && driver.findElement(priceInput).isDisplayed()
                && driver.findElement(quantityInput).isDisplayed();
    }

    public void enterName(String name) {
        WebElement input = wait.until(ExpectedConditions.visibilityOfElementLocated(nameInput));
        input.clear();
        if (name != null && !name.isEmpty()) {
            input.sendKeys(name);
        }
    }

    public void selectCategory(String categoryLabel) {
        Select select = new Select(wait.until(ExpectedConditions.visibilityOfElementLocated(categorySelect)));
        select.selectByVisibleText(categoryLabel);
    }

    public void enterPrice(String price) {
        WebElement input = wait.until(ExpectedConditions.visibilityOfElementLocated(priceInput));
        input.clear();
        if (price != null && !price.isEmpty()) {
            input.sendKeys(price);
        }
    }

    public void enterQuantity(String quantity) {
        WebElement input = wait.until(ExpectedConditions.visibilityOfElementLocated(quantityInput));
        input.clear();
        if (quantity != null && !quantity.isEmpty()) {
            input.sendKeys(quantity);
        }
    }

    public void clickSave() {
        wait.until(ExpectedConditions.elementToBeClickable(saveButton)).click();
    }

    public void clickCancel() {
        wait.until(ExpectedConditions.elementToBeClickable(cancelButton)).click();
        wait.until(ExpectedConditions.urlContains("/admin/plants"));
    }

    public void search(String query) {
        WebElement input = wait.until(ExpectedConditions.visibilityOfElementLocated(searchInput));
        input.clear();
        input.sendKeys(query);
        driver.findElement(searchButton).click();
    }

    public void clickPriceColumnHeader() {
        WebElement headerTh = wait.until(ExpectedConditions.presenceOfElementLocated(
                By.cssSelector("th[data-sort='price']")));
        String beforeSort = headerTh.getAttribute("aria-sort");

        WebElement button = wait.until(ExpectedConditions.elementToBeClickable(priceColumnHeader));
        button.click();

        // Wait until aria-sort changes (e.g., none -> ascending or ascending -> descending)
        wait.until(d -> {
            String afterSort = d.findElement(By.cssSelector("th[data-sort='price']"))
                    .getAttribute("aria-sort");
            return !Objects.equals(beforeSort, afterSort);
        });
    }

    public void clickDeleteOnRow(String plantName) {
        By deleteBtn = By.xpath("//tr[td[normalize-space()='" + plantName + "']]//button[contains(.,'Delete')] | "
                + "//tr[td[normalize-space()='" + plantName + "']]//a[contains(.,'Delete')]");
        wait.until(ExpectedConditions.elementToBeClickable(deleteBtn)).click();
    }

    public void confirmDeleteInDialog() {
        wait.until(ExpectedConditions.elementToBeClickable(confirmDeleteButton)).click();
    }

    public List<String> getSelectableCategoryOptions() {
        Select select = new Select(wait.until(ExpectedConditions.visibilityOfElementLocated(categorySelect)));
        return select.getOptions().stream()
                .map(el -> el.getText().trim())
                .collect(Collectors.toList());
    }

    public List<String> getCategoryOptgroupLabels() {
        return driver.findElements(By.cssSelector("select[name='categoryId'] optgroup, select#categoryId optgroup")).stream()
                .map(el -> el.getAttribute("label").trim())
                .collect(Collectors.toList());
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

    public List<String> getVisibleRowTexts() {
        for (int attempt = 0; attempt < 3; attempt++) {
            try {
                return driver.findElements(tableRows).stream()
                        .map(el -> el.getText().trim())
                        .filter(t -> !t.isEmpty())
                        .collect(Collectors.toList());
            } catch (StaleElementReferenceException e) {
                // Table is still re-rendering; retry
            }
        }
        return List.of();
    }

    public String getRowTextForPlant(String plantName) {
        for (String row : getVisibleRowTexts()) {
            if (row.contains(plantName)) {
                return row;
            }
        }
        return null;
    }

    public String getPageText() {
        for (int attempt = 0; attempt < 3; attempt++) {
            try {
                return driver.findElement(By.tagName("body")).getText();
            } catch (StaleElementReferenceException e) {
                // Page is still redirecting/re-rendering; retry
            }
        }
        return "";
    }

    public String getCurrentUrl() {
        return driver.getCurrentUrl();
    }
}