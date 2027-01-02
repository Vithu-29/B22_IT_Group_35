package stepdefinitions;

import io.cucumber.java.After;
import io.cucumber.java.en.Given;
import io.cucumber.java.en.Then;
import io.cucumber.java.en.When;
import org.openqa.selenium.WebDriver;
import pages.AdminLoginPage;
import pages.MySalesPage;
import utils.DriverFactory;
import utils.SalesTestData;
import utils.SalesTestData.ClientAccount;
import utils.SalesTestData.Plant;
import utils.SalesTestData.Sale;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeParseException;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

import static org.junit.Assert.*;

public class MySalesUiSteps {

    private static final ZoneId APP_ZONE = ZoneId.of("Asia/Colombo");

    private final SalesTestData testData = new SalesTestData();
    private final Map<String, Plant> plants = new HashMap<>();
    private final Map<String, Sale> sales = new HashMap<>();

    private ClientAccount temporaryClient;

    @After("@my-sales-ui")
    public void cleanUpScenario() {
        try {
            testData.cleanup();
        } finally {
            DriverFactory.quitDriver();
        }
    }

    @Given("Admin signs in for My Sales UI")
    public void signInAsAdmin() {
        new AdminLoginPage(driver()).loginAsAdmin();
    }

    @Given("a My Sales UI plant {string} exists with price {double} and stock {int}")
    public void createPlant(String alias, double price, int quantity) {
        plants.put(alias, testData.createPlant(BigDecimal.valueOf(price), quantity));
    }

    @Given("a temporary Client is created for My Sales UI")
    public void createTemporaryClient() {
        temporaryClient = testData.createClient();
    }

    @Given("an Admin sale of {int} unit(s) is prepared for plant {string}")
    public void prepareAdminSale(int quantity, String alias) {
        sales.put(alias, testData.sellAsAdmin(plant(alias), quantity));
    }

    @Given("the temporary Client buys {int} unit of plant {string}")
    public void prepareClientPurchase(int quantity, String alias) {
        assertNotNull("Create the temporary Client before creating its purchase.", temporaryClient);
        sales.put(alias, testData.purchaseAsClient(temporaryClient, plant(alias), quantity));
    }

    @Given("Admin and the temporary Client each buy {int} unit of plant {string}")
    public void prepareAdminAndClientSales(int quantity, String alias) {
        assertNotNull("Create the temporary Client before creating its purchase.", temporaryClient);
        sales.put(alias + "-admin", testData.sellAsAdmin(plant(alias), quantity));
        sales.put(alias + "-client", testData.purchaseAsClient(temporaryClient, plant(alias), quantity));
    }

    @When("Admin opens the My Sales list")
    public void openSalesList() {
        salesPage().openSalesList();
    }

    @When("Admin opens the My Sales sell form")
    public void openSellForm() {
        salesPage().openSellPlantForm();
    }

    @When("Admin sells {int} units of plant {string} through the UI")
    public void sellPlantThroughUi(int quantity, String alias) {
        Plant plant = plant(alias);
        MySalesPage page = salesPage();
        page.choosePlant(plant.id());
        page.setQuantity(String.valueOf(quantity));
        page.submitSale();
        page.waitForSaleSuccess();

        MySalesPage.SaleRow row = page.waitForSaleRow(plant.name(), "Admin");
        testData.trackUiCreatedSale(row.id());
    }

    @When("Admin attempts to sell {int} units of plant {string} through the UI")
    public void attemptOversellThroughUi(int quantity, String alias) {
        Plant plant = plant(alias);
        MySalesPage page = salesPage();
        page.choosePlant(plant.id());
        page.setQuantity(String.valueOf(quantity));
        page.submitSale();
        page.waitForQuantityError();
    }

    @When("Admin searches the My Sales list for the temporary Client username")
    public void searchByTemporaryClientUsername() {
        assertNotNull("Create a temporary Client before searching for its username.", temporaryClient);
        salesPage().searchFor(temporaryClient.username());
        Sale unrelatedSale = sale("search-other");
        salesPage().waitForSaleRowToDisappear(unrelatedSale.plantName(), "Admin");
    }

    @When("Admin filters the My Sales list by customer type {string}")
    public void filterByCustomerType(String customerType) {
        salesPage().filterByCustomerType(customerType);
    }

    @When("Admin filters the My Sales list to the prepared sale date")
    public void filterByPreparedSaleDate() {
        Sale sale = sale("date-sale");
        LocalDate saleDate = saleDateInAppZone(sale.soldDate());
        salesPage().filterByDates(saleDate.toString(), saleDate.toString());
    }

    @When("Admin opens the delete confirmation for the prepared sale {string}")
    public void openDeleteConfirmation(String alias) {
        Sale sale = sale(alias);
        salesPage().openDeleteConfirmation(sale.id());
    }

    @When("Admin cancels the My Sales delete confirmation")
    public void cancelDelete() {
        salesPage().cancelDeleteConfirmation();
    }

    @When("Admin confirms deletion of the prepared sale {string}")
    public void confirmDelete(String alias) {
        Sale sale = sale(alias);
        String message = salesPage().confirmDeleteAndWaitForSuccess();
        assertFalse("The app did not show a sale-deletion success message.", message.isBlank());
        testData.markUiDeletedSale(sale.id());
        salesPage().waitForSaleRowToDisappear(sale.plantName(), sale.customer());
    }

    @Then("the My Sales page heading is visible")
    public void salesHeadingIsVisible() {
        assertTrue("The browser is not displaying the Sales page heading.", salesPage().isSalesHeadingVisible());
    }

    @Then("the My Sales Sell Plant link is visible")
    public void sellPlantLinkIsVisible() {
        assertTrue("The Sell Plant link is not visible.", salesPage().isSellPlantLinkVisible());
    }

    @Then("the UI sale success message is shown")
    public void saleSuccessMessageIsShown() {
        String message = salesPage().getSaleSuccessMessage();
        assertTrue("Unexpected sale success message: " + message, message.contains("Sale completed successfully"));
    }

    @Then("the My Sales table shows plant {string}, quantity {int}, total {string}, and customer {string}")
    public void saleDetailsAreVisible(String alias, int quantity, String total, String customer) {
        Plant plant = plant(alias);
        MySalesPage.SaleRow row = salesPage().waitForSaleRow(plant.name(), customer);
        assertEquals(plant.name(), row.plantName());
        assertEquals(String.format(Locale.US, "%,d", quantity), row.quantity());
        assertEquals(total, row.totalPrice());
        assertFalse("The sale date should be rendered in the table.", row.soldDate().isBlank());
    }

    @Then("the My Sales table shows the temporary Client purchase")
    public void clientPurchaseIsVisible() {
        assertNotNull("Create a temporary Client before checking its purchase.", temporaryClient);
        Sale sale = sale("client-search");
        MySalesPage.SaleRow row = salesPage().waitForSaleRow(sale.plantName(), temporaryClient.username());
        assertEquals(temporaryClient.username(), row.customer());
        Sale unrelatedSale = sale("search-other");
        assertFalse(
                "The unrelated Admin sale should not appear in the username search.",
                salesPage().hasSaleRow(unrelatedSale.plantName(), "Admin")
        );
    }

    @Then("the My Sales table shows the prepared Admin sale and excludes the Client sale")
    public void adminSaleRemainsClientSaleIsFiltered() {
        Sale adminSale = sale("customer-filter-admin");
        Sale clientSale = sale("customer-filter-client");
        MySalesPage page = salesPage();
        page.waitForSaleRowToDisappear(clientSale.plantName(), temporaryClient.username());
        MySalesPage.SaleRow row = page.waitForSaleRow(adminSale.plantName(), "Admin");
        assertEquals("Admin", row.customer());
        assertFalse(
                "The Client sale should not be shown by the Admin customer-type filter.",
                page.hasSaleRow(clientSale.plantName(), temporaryClient.username())
        );
    }

    @Then("the inclusive date filter shows the prepared sale")
    public void inclusiveDateFilterShowsSale() {
        Sale sale = sale("date-sale");
        MySalesPage.SaleRow row = salesPage().waitForSaleRow(sale.plantName(), "Admin");
        assertTrue("The sale date is not shown in the inclusive date-filtered list.", row.soldDate().length() > 0);
    }

    @Then("the My Sales form remains open with quantity error {string}")
    public void oversellIsRejected(String expectedMessage) {
        assertTrue(
                "The form should remain open after rejecting an over-stock sale.",
                driver().getCurrentUrl().endsWith("/admin/sales/new")
        );
        assertEquals(expectedMessage, salesPage().getVisibleQuantityError());
    }

    @Then("plant {string} still has stock {int}")
    public void stockHasExpectedValue(String alias, int expectedStock) {
        assertEquals(expectedStock, testData.currentStock(plant(alias)));
    }

    @Then("the My Sales delete dialog mentions {string}")
    public void deleteDialogContains(String expectedText) {
        Sale sale = sale("cancel-delete");
        String message = salesPage().getDeleteConfirmationText();
        assertTrue("Unexpected custom delete dialog text: " + message, message.contains(expectedText));
        assertTrue("Delete dialog should identify the test plant.", message.contains(sale.plantName()));
    }

    @Then("the prepared sale remains in the My Sales table")
    public void preparedSaleRemains() {
        Sale sale = sale("cancel-delete");
        assertNotNull(salesPage().waitForSaleRow(sale.plantName(), sale.customer()));
    }

    @Then("the prepared sale is absent from the My Sales table")
    public void preparedSaleIsAbsent() {
        Sale sale = sale("delete-absent");
        assertFalse(
                "The deleted sale is still in the Sales table.",
                salesPage().hasSaleRow(sale.plantName(), sale.customer())
        );
    }

    private WebDriver driver() {
        return DriverFactory.getDriver();
    }

    private MySalesPage salesPage() {
        return new MySalesPage(driver());
    }

    private Plant plant(String alias) {
        Plant plant = plants.get(alias);
        if (plant == null) {
            throw new IllegalStateException("No My Sales UI test plant was registered with alias '" + alias + "'.");
        }
        return plant;
    }

    private Sale sale(String alias) {
        Sale sale = sales.get(alias);
        if (sale == null) {
            throw new IllegalStateException("No My Sales UI test sale was registered with alias '" + alias + "'.");
        }
        return sale;
    }

    private static LocalDate saleDateInAppZone(String soldDate) {
        try {
            return OffsetDateTime.parse(soldDate).atZoneSameInstant(APP_ZONE).toLocalDate();
        } catch (DateTimeParseException offsetParseFailure) {
            try {
                return LocalDateTime.parse(soldDate).atZone(APP_ZONE).toLocalDate();
            } catch (DateTimeParseException localDateTimeParseFailure) {
                try {
                    return LocalDate.parse(soldDate);
                } catch (DateTimeParseException dateParseFailure) {
                    throw new AssertionError("Could not parse API soldDate value: " + soldDate, dateParseFailure);
                }
            }
        }
    }
}
