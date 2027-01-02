package utils;

import java.util.*;

import static io.restassured.RestAssured.given;

/** Reads and removes category test data through the Admin API. */
public final class CategoryTestData {

    private static final String PATH = "/api/admin/categories";

    private CategoryTestData() {
    }

    /** Every category, across all pages. */
    public static List<Map<String, Object>> all() {
        List<Map<String, Object>> result = new ArrayList<>();
        int page = 1;
        int totalPages;
        do {
            io.restassured.response.Response res = given().spec(ApiAuthHelper.adminSpec())
                    .queryParam("page", page).queryParam("size", 100)
                    .when().get(PATH);
            res.then().statusCode(200);
            List<Map<String, Object>> items = res.jsonPath().getList("data.content");
            result.addAll(items);
            totalPages = res.jsonPath().getInt("data.totalPages");
            page++;
        } while (page <= totalPages);
        return result;
    }

    /** Deletes the main category with this name (ignoring case) and its sub-categories. */
    public static void deleteMain(String name) {
        List<Map<String, Object>> items = all();
        for (Map<String, Object> item : items) {
            if (item.get("parentId") != null || !name.equalsIgnoreCase((String) item.get("name"))) {
                continue;
            }
            for (Map<String, Object> child : items) {
                if (item.get("id").equals(child.get("parentId"))) {
                    deleteById(child.get("id"));
                }
            }
            deleteById(item.get("id"));
        }
    }

    public static void deleteById(Object id) {
        given().spec(ApiAuthHelper.adminSpec()).when().delete(PATH + "/" + id);
    }
}
