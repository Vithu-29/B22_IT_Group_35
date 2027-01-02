package pages;

import org.openqa.selenium.*;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;
import utils.Config;

import java.time.Duration;

public class ClientPage {

    private final WebDriver driver;
    private final WebDriverWait wait;

    private final By loginUsernameInput = By.cssSelector("input[name='username'], input#username");
    private final By loginPasswordInput = By.cssSelector("input[name='password'], input#password");
    private final By submitButton = By.cssSelector("button[type='submit']");

    private final By searchInput = By.cssSelector("input[placeholder*='Search'], input[name='search'], input#search");
    private final By searchButton = By.xpath("//button[normalize-space()='Search'] | //button[@type='submit' and contains(.,'Search')]");
    private final By quantityInput = By.cssSelector("input#quantity, input[name='quantity']");
    private final By confirmPurchaseButton = By.xpath("//button[contains(.,'Confirm Purchase')]");
    private final By totalPriceHeader = By.xpath("//th[contains(.,'Total Price') or contains(.,'Total price')]");

    public ClientPage(WebDriver driver) {
        this.driver = driver;
        this.wait = new WebDriverWait(driver, Duration.ofSeconds(Config.getTimeoutSeconds()));
    }

    public void open(String path) {
        driver.get(Config.getBaseUrl() + path);
    }

    public void loginAsClient() {
        driver.get(Config.getBaseUrl() + "/client/login");
        wait.until(ExpectedConditions.visibilityOfElementLocated(loginUsernameInput)).sendKeys(Config.getClientUsername());
        driver.findElement(loginPasswordInput).sendKeys(Config.getClientPassword());
        driver.findElement(submitButton).click();
        wait.until(ExpectedConditions.not(ExpectedConditions.urlContains("/client/login")));
    }

    public void searchCatalog(String query) {
        WebElement el = wait.until(ExpectedConditions.visibilityOfElementLocated(searchInput));
        el.clear();
        el.sendKeys(query);
        clickWithScroll(searchButton);
    }

    public void clickPlantName(String plantName) {
        By link = By.xpath("//a[normalize-space()='" + plantName + "'] | //div[contains(@class,'card') and .//*[normalize-space()='" + plantName + "']]//a[not(contains(.,'Buy'))]");
        clickWithScroll(link);
    }

    public void clickByText(String text) {
        By el = By.xpath("//a[contains(.,'" + text + "')] | //button[contains(.,'" + text + "')]");
        clickWithScroll(el);
    }

    public void enterQuantity(String qty) {
        WebElement el = wait.until(ExpectedConditions.visibilityOfElementLocated(quantityInput));
        el.clear();
        el.sendKeys(qty);
    }

    public void clickConfirmPurchase() {
        clickWithScroll(confirmPurchaseButton);
    }

    public boolean isConfirmPurchaseDisabled() {
        WebElement el = wait.until(ExpectedConditions.presenceOfElementLocated(confirmPurchaseButton));
        return !el.isEnabled() || el.getAttribute("disabled") != null;
    }

    public void clickTotalPriceHeader() {
        clickWithScroll(totalPriceHeader);
    }

    public String getCardTextForPlant(String plantName) {
        By card = By.xpath("(//div[contains(@class,'card') and .//*[normalize-space()='" + plantName + "'] and .//*[self::button or self::a][contains(.,'Buy')]])[last()]");
        return wait.until(ExpectedConditions.visibilityOfElementLocated(card)).getText();
    }

    public boolean isBuyEnabledForPlant(String plantName) {
        By buy = By.xpath("(//div[contains(@class,'card') and .//*[normalize-space()='" + plantName + "'] and .//*[self::button or self::a][contains(.,'Buy')]])[last()]//*[self::button or self::a][contains(.,'Buy')]");
        WebElement el = wait.until(ExpectedConditions.presenceOfElementLocated(buy));
        String cls = el.getAttribute("class") == null ? "" : el.getAttribute("class");
        return el.isEnabled() && el.getAttribute("disabled") == null && !cls.contains("disabled");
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
        JavascriptExecutor js = (JavascriptExecutor) driver;
        for (int attempt = 0; attempt < 3; attempt++) {
            try {
                WebElement el = wait.until(ExpectedConditions.presenceOfElementLocated(locator));
                js.executeScript("arguments[0].scrollIntoView({block:'center'});", el);
                wait.until(ExpectedConditions.elementToBeClickable(el)).click();
                return;
            } catch (StaleElementReferenceException e) {
                // Retry on re-render
            } catch (ElementClickInterceptedException e) {
                WebElement el = driver.findElement(locator);
                js.executeScript("arguments[0].click();", el);
                return;
            }
        }
        throw new StaleElementReferenceException("Element kept going stale: " + locator);
    }
}