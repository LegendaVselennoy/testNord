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
import static com.github.tomakehurst.wiremock.client.WireMock.containing;
import static com.github.tomakehurst.wiremock.client.WireMock.post;
import static com.github.tomakehurst.wiremock.client.WireMock.postRequestedFor;
import static com.github.tomakehurst.wiremock.client.WireMock.urlEqualTo;
import static io.restassured.RestAssured.given;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

@Epic("User Actions")
@Feature("ACTION Operation")
public class ActionTest extends BaseTest {

    @Test
    @DisplayName("Successful ACTION after LOGIN")
    @Description("Verify that ACTION succeeds when token has previously logged in")
    @Severity(SeverityLevel.CRITICAL)
    @Story("User can perform actions after successful login")
    void testSuccessfulActionAfterLogin() {
        String token = generateValidToken();

        // Сначала выполните ВХОД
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

        // Сброс WireMock для захвата вызовов /doAction
        wireMockServer.resetRequests();
        wireMockServer.stubFor(post(urlEqualTo("/doAction"))
                .withHeader("Content-Type", containing("application/x-www-form-urlencoded"))
                .withRequestBody(containing("token=" + token))
                .willReturn(aResponse()
                        .withStatus(200)
                        .withBody("Action completed")));

        // Теперь выполните ДЕЙСТВИЕ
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
                .contentType(ContentType.JSON)
                .extract()
                .response();

        assertEquals("OK", response.jsonPath().getString("result"));

        // Убедитесь, что была вызвана внешняя служба /doAction.
        wireMockServer.verify(1, postRequestedFor(urlEqualTo("/doAction"))
                .withRequestBody(containing("token=" + token)));
    }

    @Test
    @DisplayName("ACTION fails when token has not logged in")
    @Description("Verify that ACTION fails when token has not performed LOGIN first")
    @Severity(SeverityLevel.CRITICAL)
    @Story("System requires login before actions")
    void testActionFailsWithoutLogin() {
        String token = generateValidToken();

        // Попытка ДЕЙСТВИЯ без ВХОДА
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
                .contentType(ContentType.JSON)
                .extract()
                .response();

        assertEquals("ERROR", response.jsonPath().getString("result"));
        assertNotNull(response.jsonPath().getString("message"));

        // Убедитесь, что внешняя служба НЕ была вызвана
        wireMockServer.verify(0, postRequestedFor(urlEqualTo("/doAction")));
    }

    @Test
    @DisplayName("ACTION fails when external service returns error")
    @Description("Verify that ACTION fails when external service returns non-200 status")
    @Severity(SeverityLevel.NORMAL)
    @Story("System handles external service errors")
    void testActionFailsWhenExternalServiceReturnsError() {
        String token = generateValidToken();

        // Сначала выполните ВХОД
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

        // Сбросьте и заглушите /doAction, чтобы вернуть ошибку.
        wireMockServer.resetRequests();
        wireMockServer.stubFor(post(urlEqualTo("/doAction"))
                .willReturn(aResponse()
                        .withStatus(500)
                        .withBody("Internal Server Error")));

        // Попытка ДЕЙСТВИЯ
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
                .contentType(ContentType.JSON)
                .extract()
                .response();

        assertEquals("ERROR", response.jsonPath().getString("result"));

        // Убедитесь, что была вызвана внешняя служба
        wireMockServer.verify(1, postRequestedFor(urlEqualTo("/doAction")));
    }

    @Test
    @DisplayName("ACTION fails with invalid token")
    @Description("Verify that ACTION fails when token format is invalid")
    @Severity(SeverityLevel.NORMAL)
    @Story("System validates token format for actions")
    void testActionFailsWithInvalidToken() {
        String invalidToken = "INVALID_TOKEN_FORMAT";

        Response response = given()
                .header("X-Api-Key", API_KEY)
                .contentType(ContentType.URLENC)
                .formParam("token", invalidToken)
                .formParam("action", "ACTION")
                .accept(ContentType.JSON)
                .when()
                .post(ENDPOINT)
                .then()
                .statusCode(200)
                .contentType(ContentType.JSON)
                .extract()
                .response();

        assertEquals("ERROR", response.jsonPath().getString("result"));

        // Убедитесь, что внешняя служба НЕ была вызвана
        wireMockServer.verify(0, postRequestedFor(urlEqualTo("/doAction")));
    }

    @Test
    @DisplayName("ACTION fails without API key")
    @Description("Verify that ACTION fails when X-Api-Key header is missing")
    @Severity(SeverityLevel.CRITICAL)
    @Story("System enforces API key for actions")
    void testActionFailsWithoutApiKey() {
        String token = generateValidToken();

        // Сначала выполните ВХОД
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

        // Попытка ДЕЙСТВИЯ без ключа API
        Response response = given()
                .contentType(ContentType.URLENC)
                .formParam("token", token)
                .formParam("action", "ACTION")
                .accept(ContentType.JSON)
                .when()
                .post(ENDPOINT)
                .then()
                .statusCode(200)
                .contentType(ContentType.JSON)
                .extract()
                .response();

        assertEquals("ERROR", response.jsonPath().getString("result"));

        // Убедитесь, что внешняя служба НЕ была вызвана
        wireMockServer.verify(0, postRequestedFor(urlEqualTo("/doAction")));
    }

    @Test
    @DisplayName("Multiple ACTIONs succeed after single LOGIN")
    @Description("Verify that multiple ACTIONs can be performed after a single LOGIN")
    @Severity(SeverityLevel.NORMAL)
    @Story("User can perform multiple actions per session")
    void testMultipleActionsAfterSingleLogin() {
        String token = generateValidToken();

        // Сначала выполните ВХОД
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

        // Сброс и заглушка /doAction
        wireMockServer.resetRequests();
        wireMockServer.stubFor(post(urlEqualTo("/doAction"))
                .willReturn(aResponse().withStatus(200).withBody("OK")));

        // Выполните первое ДЕЙСТВИЕ
        Response response1 = given()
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

        assertEquals("OK", response1.jsonPath().getString("result"));

        // Выполните второе ДЕЙСТВИЕ
        Response response2 = given()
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

        assertEquals("OK", response2.jsonPath().getString("result"));

        // Убедитесь, что внешняя служба была вызвана дважды.
        wireMockServer.verify(2, postRequestedFor(urlEqualTo("/doAction")));
    }
}