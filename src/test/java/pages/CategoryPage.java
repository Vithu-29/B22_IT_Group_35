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
    private final By parentFilterSelect = By.cssSelector("#filter-form select#parentId");
    private final By parentColumnHeader = By.cssSelector("th[data-sort='parent']");
    private final By parentSortButton = By.cssSelector("th[data-sort='parent'] button");
    private final By tableRows = By.cssSelector("table tbody tr");
    private final By nameError = By.id("name-error");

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
        waitForTable();
    }

    public void openAddForm() {
        driver.get(Config.getBaseUrl() + "/admin/categories/add");
        wait.until(ExpectedConditions.visibilityOfElementLocated(nameInput));
    }

    public void openEditForm(int id) {
        driver.get(Config.getBaseUrl() + "/admin/categories/edit/" + id);
        wait.until(ExpectedConditions.visibilityOfElementLocated(nameInput));
        // The saved name is filled in after the page loads; wait before typing over it.
        wait.until(d -> !d.findElement(nameInput).getAttribute("value").isEmpty());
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
    }

    public void filterByParent(String parentName) {
        reloadTable(() -> new Select(driver.findElement(parentFilterSelect)).selectByVisibleText(parentName));
    }

    public void clickParentColumnHeader() {
        reloadTable(() -> wait.until(ExpectedConditions.elementToBeClickable(parentSortButton)).click());
    }

    public void search(String query) {
        reloadTable(() -> {
            WebElement input = wait.until(ExpectedConditions.visibilityOfElementLocated(searchInput));
            input.clear();
            input.sendKeys(query);
            driver.findElement(searchButton).click();
        });
    }

    /** Waits until the list has finished its first load. */
    private void waitForTable() {
        wait.until(ExpectedConditions.visibilityOfElementLocated(tableRows));
        wait.until(d -> !d.findElement(By.cssSelector("table tbody")).getText().contains("Loading"));
    }

    /** Runs an action that redraws the table and waits for the new rows. */
    private void reloadTable(Runnable action) {
        waitForTable();
        WebElement oldRow = driver.findElement(tableRows);
        action.run();
        wait.until(ExpectedConditions.stalenessOf(oldRow));
        waitForTable();
    }

    public void waitForUrl(String path) {
        wait.until(ExpectedConditions.urlToBe(Config.getBaseUrl() + path));
    }

    /** Cells (ID, Name, Parent, Actions) of every data row. */
    public List<List<String>> getRowCells() {
        waitForTable();
        return driver.findElements(tableRows).stream()
                .map(row -> row.findElements(By.tagName("td")).stream()
                        .map(cell -> cell.getText().trim())
                        .collect(Collectors.toList()))
                .filter(cells -> cells.size() > 1)
                .collect(Collectors.toList());
    }

    public String getParentSortState() {
        return driver.findElement(parentColumnHeader).getAttribute("aria-sort");
    }

    public String getNameError() {
        return wait.until(ExpectedConditions.visibilityOfElementLocated(nameError)).getText().trim();
    }

    public boolean isNameErrorBelowField() {
        return driver.findElement(nameError).getLocation().getY()
                > driver.findElement(nameInput).getLocation().getY();
    }

    public void clickDeleteOnRow(String categoryName) {
        waitForTable();
        // The list shows 10 rows per page, so search if the row is on a later page.
        if (getRowCells().stream().noneMatch(cells -> cells.get(1).equals(categoryName))) {
            search(categoryName);
        }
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
        waitForTable();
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