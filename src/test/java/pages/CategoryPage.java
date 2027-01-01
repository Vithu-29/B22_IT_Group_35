package pages;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.Select;
import org.openqa.selenium.support.ui.WebDriverWait;
import utils.Config;

import java.time.Duration;
import java.util.List;
import java.util.stream.Collectors;

public class CategoryPage {

    private final WebDriver driver;
    private final WebDriverWait wait;

    // List page
    private final By addCategoryButton = By.xpath("//a[contains(.,'Add Category')] | //button[contains(.,'Add Category')]");
    private final By searchInput = By.cssSelector("input[type='search'], input[name='search'], input[placeholder*='Search' i]");
    private final By searchButton = By.xpath("//button[contains(.,'Search')]");
    private final By parentFilterSelect = By.cssSelector("select[name='parentId'], select#parentFilter, select");
    private final By parentColumnHeader = By.xpath("//th[contains(.,'Parent')]");
    private final By tableRows = By.cssSelector("table tbody tr");

    // Add / Edit form
    private final By nameInput = By.cssSelector("input[name='name'], input#name");
    private final By parentSelect = By.cssSelector("select[name='parentId'], select#parentId");
    private final By saveButton = By.cssSelector("button[type='submit']");
    private final By cancelButton = By.xpath("//a[contains(.,'Cancel')] | //button[contains(.,'Cancel')]");

    // Delete modal / dialog
    private final By confirmDeleteButton = By.xpath("//div[contains(@class,'modal') or @role='dialog']//button[contains(.,'Delete')]");

    public CategoryPage(WebDriver driver) {
        this.driver = driver;
        this.wait = new WebDriverWait(driver, Duration.ofSeconds(Config.getTimeoutSeconds()));
    }

    public void openList() {
        driver.get(Config.getBaseUrl() + "/admin/categories");
        wait.until(ExpectedConditions.urlContains("/admin/categories"));
    }

    public void openAddForm() {
        driver.get(Config.getBaseUrl() + "/admin/categories/add");
        wait.until(ExpectedConditions.visibilityOfElementLocated(nameInput));
    }

    public void openEditForm(int id) {
        driver.get(Config.getBaseUrl() + "/admin/categories/edit/" + id);
        wait.until(ExpectedConditions.visibilityOfElementLocated(nameInput));
    }

    public void clickAddCategory() {
        wait.until(ExpectedConditions.elementToBeClickable(addCategoryButton)).click();
        wait.until(ExpectedConditions.urlContains("/admin/categories/add"));
    }

    public boolean isAddFormDisplayed() {
        return wait.until(ExpectedConditions.visibilityOfElementLocated(nameInput)).isDisplayed()
                && driver.findElement(parentSelect).isDisplayed();
    }

    public void enterName(String name) {
        WebElement input = wait.until(ExpectedConditions.visibilityOfElementLocated(nameInput));
        input.clear();
        if (name != null && !name.isEmpty()) {
            input.sendKeys(name);
        }
    }

    public void selectParent(String parentLabel) {
        Select select = new Select(wait.until(ExpectedConditions.visibilityOfElementLocated(parentSelect)));
        select.selectByVisibleText(parentLabel);
    }

    public List<String> getParentDropdownOptions() {
        Select select = new Select(wait.until(ExpectedConditions.visibilityOfElementLocated(parentSelect)));
        return select.getOptions().stream()
                .map(el -> el.getText().trim())
                .collect(Collectors.toList());
    }

    public void clickSave() {
        wait.until(ExpectedConditions.elementToBeClickable(saveButton)).click();
    }

    public void clickCancel() {
        wait.until(ExpectedConditions.elementToBeClickable(cancelButton)).click();
        wait.until(ExpectedConditions.urlContains("/admin/categories"));
    }

    public void filterByParent(String parentName) {
        Select select = new Select(wait.until(ExpectedConditions.visibilityOfElementLocated(parentFilterSelect)));
        select.selectByVisibleText(parentName);
    }

    public void clickParentColumnHeader() {
        wait.until(ExpectedConditions.elementToBeClickable(parentColumnHeader)).click();
    }

    public void search(String query) {
        WebElement input = wait.until(ExpectedConditions.visibilityOfElementLocated(searchInput));
        input.clear();
        input.sendKeys(query);
        driver.findElement(searchButton).click();
    }

    public void clickDeleteOnRow(String categoryName) {
        By deleteBtn = By.xpath("//tr[td[normalize-space()='" + categoryName + "']]//button[contains(.,'Delete')] | "
                + "//tr[td[normalize-space()='" + categoryName + "']]//a[contains(.,'Delete')]");
        wait.until(ExpectedConditions.elementToBeClickable(deleteBtn)).click();
    }

    public void confirmDeleteInDialog() {
        wait.until(ExpectedConditions.elementToBeClickable(confirmDeleteButton)).click();
    }

    public void waitForText(String expectedText) {
        wait.until(d -> {
            try {
                return d.findElement(By.tagName("body")).getText().contains(expectedText);
            } catch (org.openqa.selenium.StaleElementReferenceException e) {
                return false;
            }
        });
    }

    public List<String> getVisibleRowTexts() {
        for (int attempt = 0; attempt < 3; attempt++) {
            try {
                return driver.findElements(tableRows).stream()
                        .map(el -> el.getText().trim())
                        .filter(t -> !t.isEmpty())
                        .collect(Collectors.toList());
            } catch (org.openqa.selenium.StaleElementReferenceException e) {
                // Table is still re-rendering after search/filter/sort; retry
            }
        }
        return List.of();
    }

    public String getPageText() {
        for (int attempt = 0; attempt < 3; attempt++) {
            try {
                return driver.findElement(By.tagName("body")).getText();
            } catch (org.openqa.selenium.StaleElementReferenceException e) {
                // Page is still redirecting/re-rendering; retry
            }
        }
        return "";
    }

    public String getCurrentUrl() {
        return driver.getCurrentUrl();
    }
}