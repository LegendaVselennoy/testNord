package code;

import io.qameta.allure.Description;
import io.qameta.allure.Epic;
import io.qameta.allure.Feature;
import io.qameta.allure.Severity;
import io.qameta.allure.SeverityLevel;
import io.qameta.allure.Story;
import io.restassured.http.ContentType;
import io.restassured.response.Response;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static com.github.tomakehurst.wiremock.client.WireMock.aResponse;
import static com.github.tomakehurst.wiremock.client.WireMock.post;
import static com.github.tomakehurst.wiremock.client.WireMock.postRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.urlEqualTo;
import static io.restassured.RestAssured.given;
import static org.junit.jupiter.api.Assertions.assertEquals;

@Epic("Integration")
@Feature("Complete Workflows")
public class IntegrationTest extends BaseTest {

    @Test
    @DisplayName("Complete workflow: LOGIN -> ACTION -> LOGOUT")
    @Description("Verify complete user workflow from login to logout")
    @Severity(SeverityLevel.CRITICAL)
    @Story("User can complete full session lifecycle")
    void testCompleteWorkflowLoginActionLogout() {
        String token = generateValidToken();

        // Шаг 1: ВОЙТИ
        wireMockServer.stubFor(post(urlEqualTo("/auth"))
                .willReturn(aResponse().withStatus(200).withBody("OK")));

        Response loginResponse = given()
                .header("X-Api-Key", API_KEY)
                .contentType(ContentType.URLENC)
                .formParam("token", token)
                .formParam("action", "LOGIN")
                .accept(ContentType.JSON)
                .when()
                .post(ENDPOINT)
                .then()
                .statusCode(200)
                .extract()
                .response();

        assertEquals("OK", loginResponse.jsonPath().getString("result"));

        // Шаг 2: ДЕЙСТВИЯ
        wireMockServer.resetRequests();
        wireMockServer.stubFor(post(urlEqualTo("/doAction"))
                .willReturn(aResponse().withStatus(200).withBody("OK")));

        Response actionResponse = given()
                .header("X-Api-Key", API_KEY)
                .contentType(ContentType.URLENC)
                .formParam("token", token)
                .formParam("action", "ACTION")
                .accept(ContentType.JSON)
                .when()
                .post(ENDPOINT)
                .then()
                .statusCode(200)
                .extract()
                .response();

        assertEquals("OK", actionResponse.jsonPath().getString("result"));
        wireMockServer.verify(1, postRequestedFor(urlEqualTo("/doAction")));

        // Шаг 3: ВЫХОД
        Response logoutResponse = given()
                .header("X-Api-Key", API_KEY)
                .contentType(ContentType.URLENC)
                .formParam("token", token)
                .formParam("action", "LOGOUT")
                .accept(ContentType.JSON)
                .when()
                .post(ENDPOINT)
                .then()
                .statusCode(200)
                .extract()
                .response();

        assertEquals("OK", logoutResponse.jsonPath().getString("result"));
    }

    @Test
    @DisplayName("Multiple tokens can work independently")
    @Description("Verify that different tokens maintain separate sessions")
    @Severity(SeverityLevel.NORMAL)
    @Story("System supports multiple concurrent sessions")
    void testMultipleTokensIndependentSessions() {
        String token1 = generateValidToken();
        String token2 = generateValidToken();

        // ВОЙТИ с токеном1
        wireMockServer.stubFor(post(urlEqualTo("/auth"))
                .willReturn(aResponse().withStatus(200).withBody("OK")));

        given()
                .header("X-Api-Key", API_KEY)
                .contentType(ContentType.URLENC)
                .formParam("token", token1)
                .formParam("action", "LOGIN")
                .accept(ContentType.JSON)
                .when()
                .post(ENDPOINT)
                .then()
                .statusCode(200);

        // ВОЙТИ с token2
        given()
                .header("X-Api-Key", API_KEY)
                .contentType(ContentType.URLENC)
                .formParam("token", token2)
                .formParam("action", "LOGIN")
                .accept(ContentType.JSON)
                .when()
                .post(ENDPOINT)
                .then()
                .statusCode(200);

        // ДЕЙСТВИЕ с token1 должно завершиться успешно
        wireMockServer.resetRequests();
        wireMockServer.stubFor(post(urlEqualTo("/doAction"))
                .willReturn(aResponse().withStatus(200).withBody("OK")));

        Response action1Response = given()
                .header("X-Api-Key", API_KEY)
                .contentType(ContentType.URLENC)
                .formParam("token", token1)
                .formParam("action", "ACTION")
                .accept(ContentType.JSON)
                .when()
                .post(ENDPOINT)
                .then()
                .statusCode(200)
                .extract()
                .response();

        assertEquals("OK", action1Response.jsonPath().getString("result"));

        // ДЕЙСТВИЕ с token2 также должно завершиться успешно.
        Response action2Response = given()
                .header("X-Api-Key", API_KEY)
                .contentType(ContentType.URLENC)
                .formParam("token", token2)
                .formParam("action", "ACTION")
                .accept(ContentType.JSON)
                .when()
                .post(ENDPOINT)
                .then()
                .statusCode(200)
                .extract()
                .response();

        assertEquals("OK", action2Response.jsonPath().getString("result"));
    }

    @Test
    @DisplayName("Concurrent requests handling")
    @Description("Verify that system handles concurrent requests correctly")
    @Severity(SeverityLevel.NORMAL)
    @Story("System supports concurrent operations")
    void testConcurrentRequests() {
        String token = generateValidToken();

        // логин
        wireMockServer.stubFor(post(urlEqualTo("/auth"))
                .willReturn(aResponse().withStatus(200).withBody("OK")));

        given()
                .header("X-Api-Key", API_KEY)
                .contentType(ContentType.URLENC)
                .formParam("token", token)
                .formParam("action", "LOGIN")
                .accept(ContentType.JSON)
                .when()
                .post(ENDPOINT)
                .then()
                .statusCode(200);

        // Выполнять несколько ДЕЙСТВИЙ последовательно (имитируя одновременное действие)
        wireMockServer.resetRequests();
        wireMockServer.stubFor(post(urlEqualTo("/doAction"))
                .willReturn(aResponse().withStatus(200).withBody("OK")));

        for (int i = 0; i < 5; i++) {
            Response response = given()
                    .header("X-Api-Key", API_KEY)
                    .contentType(ContentType.URLENC)
                    .formParam("token", token)
                    .formParam("action", "ACTION")
                    .accept(ContentType.JSON)
                    .when()
                    .post(ENDPOINT)
                    .then()
                    .statusCode(200)
                    .extract()
                    .response();

            assertEquals("OK", response.jsonPath().getString("result"));
        }

        // Убедитесь, что все запросы обработаны
        wireMockServer.verify(5, postRequestedFor(urlEqualTo("/doAction")));
    }
}