package utils;

import io.restassured.response.Response;
import io.restassured.specification.RequestSpecification;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.LongFunction;

import static io.restassured.RestAssured.given;

/**
 * Creates and tracks data owned by one My Sales Cucumber scenario.
 */
public final class SalesTestData {

    private static final String CATEGORIES_PATH = "/api/admin/categories";
    private static final String PLANTS_PATH = "/api/admin/plants";
    private static final String SALES_PATH = "/api/admin/sales";
    private static final String REGISTER_PATH = "/api/client/public/auth/register";
    private static final String CLIENT_PURCHASES_PATH = "/api/client/purchases";
    private static final String ADMIN_USERS_PATH = "/api/admin/users";

    private final List<Long> saleIds = new ArrayList<>();
    private final List<Long> plantIds = new ArrayList<>();
    private final List<Long> subCategoryIds = new ArrayList<>();
    private final List<Long> mainCategoryIds = new ArrayList<>();
    private final List<ClientAccount> clientAccounts = new ArrayList<>();

    private Long mainCategoryId;
    private Long subCategoryId;

    public Plant createPlant(BigDecimal price, int quantity) {
        ensureOwnedCategoryTree();

        String plantName = "MySales" + randomHex(18);
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("name", plantName);
        body.put("categoryId", subCategoryId);
        body.put("price", price);
        body.put("quantity", quantity);

        Response response = given()
                .spec(ApiAuthHelper.adminSpec())
                .body(body)
                .when()
                .post(PLANTS_PATH);

        requireStatus(response, 201, "Create test plant");
        requireSuccess(response, "Create test plant");
        long id = requiredId(response, "data.id", "Create test plant");
        plantIds.add(id);
        return new Plant(id, plantName, subCategoryId, price, quantity);
    }

    public Sale sellAsAdmin(Plant plant, int quantity) {
        Response response = given()
                .spec(ApiAuthHelper.adminSpec())
                .body(Map.of("plantId", plant.id(), "quantity", quantity))
                .when()
                .post(SALES_PATH);

        return trackAdminSaleResponse(response);
    }

    public Sale trackAdminSaleResponse(Response response) {
        requireStatus(response, 201, "Create test Admin sale");
        requireSuccess(response, "Create test Admin sale");
        return rememberSale(response, "Create test Admin sale", "soldDate", null, null);
    }

    public void trackUiCreatedSale(long saleId) {
        if (saleId <= 0) {
            throw new IllegalArgumentException("A positive sale ID is required for test cleanup.");
        }
        if (!saleIds.contains(saleId)) {
            saleIds.add(saleId);
        }
    }

    public void markUiDeletedSale(long saleId) {
        if (!saleIds.remove(saleId)) {
            throw new IllegalStateException("Sale " + saleId + " is not tracked by this test fixture.");
        }
    }

    public Sale purchaseAsClient(ClientAccount client, Plant plant, int quantity) {
        Response response = given()
                .spec(client.requestSpecification())
                .body(Map.of("plantId", plant.id(), "quantity", quantity))
                .when()
                .post(CLIENT_PURCHASES_PATH);

        requireStatus(response, 201, "Create test Client purchase");
        requireSuccess(response, "Create test Client purchase");
        return rememberSale(
                response,
                "Create test Client purchase",
                "purchaseDate",
                client.username(),
                "CLIENT"
        );
    }

    public ClientAccount createClient() {
        String suffix = randomHex(16);
        String username = "ms_" + suffix;
        String password = "QaSales123";
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("fullName", "My Sales Test");
        body.put("email", "mysales" + suffix + "@example.com");
        body.put("username", username);
        body.put("password", password);
        body.put("confirmPassword", password);

        Response response = given()
                .spec(ApiAuthHelper.baseSpec())
                .header("X-Requested-With", "XMLHttpRequest")
                .body(body)
                .when()
                .post(REGISTER_PATH);

        String registeredUsername = response.jsonPath().getString("data.username");
        System.out.printf(
                "My Sales temporary Client registration: status=%d, response=%s, "
                        + "returnedUsername=%s, matchesSubmittedUsername=%s%n",
                response.statusCode(),
                ApiAuthHelper.responseShape(response),
                registeredUsername,
                username.equals(registeredUsername)
        );

        requireStatus(response, 201, "Register temporary test Client");
        long id = requiredId(response, "data.id", "Register temporary test Client");
        ClientAccount account = new ClientAccount(id, username, password);
        clientAccounts.add(account);

        requireSuccess(response, "Register temporary test Client");
        if (registeredUsername == null || registeredUsername.isBlank()) {
            throw new AssertionError(
                    "Register temporary test Client did not return data.username. Response structure: "
                            + ApiAuthHelper.responseShape(response)
            );
        }
        if (!"CLIENT".equals(response.jsonPath().getString("data.role"))) {
            throw new AssertionError(
                    "Registered test account did not have the CLIENT role. Response structure: "
                            + ApiAuthHelper.responseShape(response)
            );
        }
        if (!"ACTIVE".equals(response.jsonPath().getString("data.status"))) {
            throw new AssertionError(
                    "Registered test Client was not ACTIVE. Response structure: "
                            + ApiAuthHelper.responseShape(response)
            );
        }

        account.setUsername(registeredUsername);
        account.setRequestSpecification(ApiAuthHelper.clientSpec(registeredUsername, password));
        return account;
    }

    public int currentStock(Plant plant) {
        Response response = given()
                .spec(ApiAuthHelper.adminSpec())
                .when()
                .get(PLANTS_PATH + "/" + plant.id());

        requireStatus(response, 200, "Read stock for test plant " + plant.name());
        requireSuccess(response, "Read stock for test plant " + plant.name());
        return response.jsonPath().getInt("data.quantity");
    }

    public void reprice(Plant plant, BigDecimal newPrice) {
        int quantity = currentStock(plant);
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("name", plant.name());
        body.put("categoryId", plant.categoryId());
        body.put("price", newPrice);
        body.put("quantity", quantity);

        Response response = given()
                .spec(ApiAuthHelper.adminSpec())
                .body(body)
                .when()
                .put(PLANTS_PATH + "/" + plant.id());

        requireStatus(response, 200, "Reprice test plant " + plant.name());
        requireSuccess(response, "Reprice test plant " + plant.name());
    }

    public Response deleteSale(long saleId) {
        Response response = given()
                .spec(ApiAuthHelper.adminSpec())
                .when()
                .delete(SALES_PATH + "/" + saleId);
        if (response.statusCode() == 200) {
            saleIds.remove(saleId);
        }
        return response;
    }

    public RequestSpecification adminRequest() {
        return ApiAuthHelper.adminSpec();
    }

    public void cleanup() {
        List<String> failures = new ArrayList<>();

        boolean salesClean = deleteTracked(
                saleIds,
                id -> given().spec(ApiAuthHelper.adminSpec()).when().delete(SALES_PATH + "/" + id),
                "sale",
                failures
        );

        int deactivatedClients = deactivateTrackedClients(failures);

        boolean plantsClean = false;
        boolean subCategoriesClean = false;
        if (salesClean) {
            plantsClean = deleteTracked(
                    plantIds,
                    id -> given().spec(ApiAuthHelper.adminSpec()).when().delete(PLANTS_PATH + "/" + id),
                    "plant",
                    failures
            );
            if (plantsClean) {
                subCategoriesClean = deleteTracked(
                        subCategoryIds,
                        id -> given().spec(ApiAuthHelper.adminSpec()).when().delete(CATEGORIES_PATH + "/" + id),
                        "sub-category",
                        failures
                );
                if (subCategoriesClean) {
                    deleteTracked(
                            mainCategoryIds,
                            id -> given().spec(ApiAuthHelper.adminSpec()).when().delete(CATEGORIES_PATH + "/" + id),
                            "main category",
                            failures
                    );
                } else {
                    failures.add("Main category cleanup skipped because a test sub-category remains.");
                }
            } else {
                failures.add("Category cleanup skipped because a test plant remains.");
            }
        } else {
            failures.add("Plant and category cleanup skipped because a test sale remains.");
        }

        if (failures.isEmpty()) {
            System.out.printf(
                    "My Sales cleanup: removed all tracked sales, plants, and categories; "
                            + "deactivated %d temporary Client account(s).%n",
                    deactivatedClients
            );
            return;
        }

        throw new AssertionError(
                "My Sales cleanup was incomplete: " + String.join("; ", failures)
                        + ". Remaining tracked IDs: sales=" + saleIds
                        + ", plants=" + plantIds
                        + ", subCategories=" + subCategoryIds
                        + ", mainCategories=" + mainCategoryIds
                        + ", clients=" + clientAccounts.stream().map(ClientAccount::id).toList()
        );
    }

    private Sale rememberSale(
            Response response,
            String operation,
            String dateField,
            String fallbackCustomer,
            String fallbackCustomerType
    ) {
        long id = requiredId(response, "data.id", operation);
        saleIds.add(id);
        String customer = response.jsonPath().getString("data.customer");
        if (customer == null) {
            customer = fallbackCustomer;
        }
        String customerType = response.jsonPath().getString("data.customerType");
        if (customerType == null) {
            customerType = fallbackCustomerType;
        }
        return new Sale(
                id,
                requiredId(response, "data.plantId", operation),
                response.jsonPath().getString("data.plantName"),
                response.jsonPath().getInt("data.quantity"),
                requiredDecimal(response, "data.unitPrice", operation),
                requiredDecimal(response, "data.totalPrice", operation),
                response.jsonPath().getString("data." + dateField),
                customer,
                customerType
        );
    }

    private void ensureOwnedCategoryTree() {
        if (subCategoryId != null) {
            return;
        }

        String mainName = "M" + randomHex(9);
        Response mainResponse = given()
                .spec(ApiAuthHelper.adminSpec())
                .body(Map.of("name", mainName))
                .when()
                .post(CATEGORIES_PATH);
        requireStatus(mainResponse, 201, "Create test main category");
        requireSuccess(mainResponse, "Create test main category");
        mainCategoryId = requiredId(mainResponse, "data.id", "Create test main category");
        mainCategoryIds.add(mainCategoryId);

        String subName = "S" + randomHex(9);
        Response subResponse = given()
                .spec(ApiAuthHelper.adminSpec())
                .body(Map.of("name", subName, "parentId", mainCategoryId))
                .when()
                .post(CATEGORIES_PATH);
        requireStatus(subResponse, 201, "Create test sub-category");
        requireSuccess(subResponse, "Create test sub-category");
        subCategoryId = requiredId(subResponse, "data.id", "Create test sub-category");
        subCategoryIds.add(subCategoryId);
    }

    private int deactivateTrackedClients(List<String> failures) {
        int deactivated = 0;
        for (int index = clientAccounts.size() - 1; index >= 0; index--) {
            ClientAccount client = clientAccounts.get(index);
            Response response = given()
                    .spec(ApiAuthHelper.adminSpec())
                    .when()
                    .patch(ADMIN_USERS_PATH + "/" + client.id() + "/deactivate");
            if (response.statusCode() == 200) {
                clientAccounts.remove(index);
                deactivated++;
            } else {
                failures.add(
                        "Deactivate temporary Client " + client.id() + " returned HTTP "
                                + response.statusCode() + ". Response structure: "
                                + ApiAuthHelper.responseShape(response)
                );
            }
        }
        return deactivated;
    }

    private static boolean deleteTracked(
            List<Long> ids,
            LongFunction<Response> deleteRequest,
            String recordType,
            List<String> failures
    ) {
        for (int index = ids.size() - 1; index >= 0; index--) {
            long id = ids.get(index);
            Response response = deleteRequest.apply(id);
            if (response.statusCode() == 200) {
                ids.remove(index);
            } else {
                failures.add(
                        "Delete test " + recordType + " " + id + " returned HTTP "
                                + response.statusCode() + ". Response structure: "
                                + ApiAuthHelper.responseShape(response)
                );
            }
        }
        return ids.isEmpty();
    }

    private static long requiredId(Response response, String path, String operation) {
        Object value = response.jsonPath().get(path);
        if (value instanceof Number number) {
            return number.longValue();
        }
        throw new AssertionError(
                operation + " did not return numeric " + path + ". Response structure: "
                        + ApiAuthHelper.responseShape(response)
        );
    }

    private static BigDecimal requiredDecimal(Response response, String path, String operation) {
        Object value = response.jsonPath().get(path);
        if (value instanceof Number number) {
            return new BigDecimal(number.toString());
        }
        throw new AssertionError(
                operation + " did not return numeric " + path + ". Response structure: "
                        + ApiAuthHelper.responseShape(response)
        );
    }

    private static void requireStatus(Response response, int expected, String operation) {
        if (response.statusCode() != expected) {
            throw new AssertionError(
                    operation + " expected HTTP " + expected + " but got "
                            + response.statusCode() + ". Response structure: "
                            + ApiAuthHelper.responseShape(response)
            );
        }
    }

    private static void requireSuccess(Response response, String operation) {
        if (!response.jsonPath().getBoolean("success")) {
            throw new AssertionError(
                    operation + " returned success=false. Response structure: "
                            + ApiAuthHelper.responseShape(response)
            );
        }
    }

    private static String randomHex(int length) {
        return UUID.randomUUID().toString().replace("-", "").substring(0, length);
    }

    public record Plant(long id, String name, long categoryId, BigDecimal price, int initialStock) {
    }

    public record Sale(
            long id,
            long plantId,
            String plantName,
            int quantity,
            BigDecimal unitPrice,
            BigDecimal totalPrice,
            String soldDate,
            String customer,
            String customerType
    ) {
    }

    public static final class ClientAccount {
        private final long id;
        private String username;
        private final String password;
        private RequestSpecification requestSpecification;

        private ClientAccount(long id, String username, String password) {
            this.id = id;
            this.username = username;
            this.password = password;
        }

        public long id() {
            return id;
        }

        public String username() {
            return username;
        }

        public String password() {
            return password;
        }

        public RequestSpecification requestSpecification() {
            if (requestSpecification == null) {
                throw new IllegalStateException("Temporary Client authentication has not been initialized.");
            }
            return requestSpecification;
        }

        private void setRequestSpecification(RequestSpecification requestSpecification) {
            this.requestSpecification = requestSpecification;
        }

        private void setUsername(String username) {
            this.username = username;
        }
    }
}
