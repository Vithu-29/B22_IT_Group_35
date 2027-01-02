package utils;

import io.restassured.builder.RequestSpecBuilder;
import io.restassured.http.ContentType;
import io.restassured.response.Response;
import io.restassured.specification.RequestSpecification;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import static io.restassured.RestAssured.given;

/**
 * Provides reusable Rest Assured request specifications and cached JWT auth tokens.
 */
public final class ApiAuthHelper {

    private static final Map<String, String> TOKEN_CACHE = new ConcurrentHashMap<>();

    // Verify these exact paths in Swagger UI once the Spring Boot JAR is running
    private static final String ADMIN_LOGIN_PATH = "/api/admin/auth/login";
    private static final String CLIENT_LOGIN_PATH = "/api/client/public/auth/login";

    private ApiAuthHelper() {
        // Prevent instantiation
    }

    public static RequestSpecification baseSpec() {
        return new RequestSpecBuilder()
                .setBaseUri(Config.getBaseUrl())
                .setContentType(ContentType.JSON)
                .setAccept(ContentType.JSON)
                .build();
    }

    public static RequestSpecification adminSpec() {
        return new RequestSpecBuilder()
                .addRequestSpecification(baseSpec())
                .addHeader("Authorization", "Bearer " + getAdminToken())
                .build();
    }

    public static RequestSpecification clientSpec() {
        return new RequestSpecBuilder()
                .addRequestSpecification(baseSpec())
                .addHeader("Authorization", "Bearer " + getClientToken())
                .build();
    }

    public static String getAdminToken() {
        return TOKEN_CACHE.computeIfAbsent("ADMIN",
                k -> fetchToken(ADMIN_LOGIN_PATH, Config.getAdminUsername(), Config.getAdminPassword()));
    }

    public static String getClientToken() {
        return TOKEN_CACHE.computeIfAbsent("CLIENT",
                k -> fetchToken(CLIENT_LOGIN_PATH, Config.getClientUsername(), Config.getClientPassword()));
    }

    public static void clearTokenCache() {
        TOKEN_CACHE.clear();
    }

    private static String fetchToken(String loginPath, String username, String password) {
        Map<String, String> credentials = Map.of(
                "username", username,
                "password", password
        );

        Response response = given()
                .spec(baseSpec())
                .body(credentials)
                .when()
                .post(loginPath);

        if (response.statusCode() != 200) {
            throw new IllegalStateException(
                    "Authentication failed at " + loginPath + " with status " + response.statusCode()
                            + ". Response body: " + response.asString()
            );
        }

        // Check your Swagger login response: adjust path if token is at "token", "data.token", or "data.accessToken"
        String token = response.jsonPath().getString("data.token");
        if (token == null || token.isBlank()) {
            token = response.jsonPath().getString("token");
        }
        if (token == null || token.isBlank()) {
            throw new IllegalStateException("No JWT token found in login response: " + response.asString());
        }
        return token;
    }
}