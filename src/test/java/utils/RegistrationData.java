package utils;

import io.restassured.http.ContentType;

import java.util.Map;
import java.util.UUID;

import static io.restassured.RestAssured.given;

/** Test data for the client registration module. */
public final class RegistrationData {

    private RegistrationData() {
    }

    public record Client(String username, String email) {
    }

    /** Registers a new Client, then deactivates it with the Admin API. */
    public static Client createInactiveClient() {
        String s = UUID.randomUUID().toString().replace("-", "").substring(0, 6);
        Client client = new Client("anush_" + s, "anush_" + s + "@gmail.com");

        int id = given()
                .baseUri(Config.getBaseUrl())
                .contentType(ContentType.JSON)
                .body(Map.of("fullName", "Anush Thambimuthu", "email", client.email(), "username", client.username(),
                        "password", "Anush1234", "confirmPassword", "Anush1234"))
                .when()
                .post("/api/client/public/auth/register")
                .then().statusCode(201)
                .extract().jsonPath().getInt("data.id");

        String token = given()
                .baseUri(Config.getBaseUrl())
                .contentType(ContentType.JSON)
                .body(Map.of("username", Config.getAdminUsername(), "password", Config.getAdminPassword()))
                .when()
                .post("/api/admin/auth/login")
                .then().statusCode(200)
                .extract().jsonPath().getString("data.token");

        given()
                .baseUri(Config.getBaseUrl())
                .header("Authorization", "Bearer " + token)
                .when()
                .patch("/api/admin/users/" + id + "/deactivate")
                .then().statusCode(200);

        return client;
    }
}
