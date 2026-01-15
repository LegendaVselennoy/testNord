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
import static org.junit.jupiter.api.Assertions.assertNotNull;

@Epic("Session Management")
@Feature("LOGOUT Operation")
public class LogoutTest extends BaseTest {

    @Test
    @DisplayName("Successful LOGOUT after LOGIN")
    @Description("Verify that LOGOUT succeeds when token has previously logged in")
    @Severity(SeverityLevel.CRITICAL)
    @Story("User can successfully logout after login")
    void testSuccessfulLogoutAfterLogin() {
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

        // Выполнить ВЫХОД
        Response response = given()
                .header("X-Api-Key", API_KEY)
                .contentType(ContentType.URLENC)
                .formParam("token", token)
                .formParam("action", "LOGOUT")
                .accept(ContentType.JSON)
                .when()
                .post(ENDPOINT)
                .then()
                .statusCode(200)
                .contentType(ContentType.JSON)
                .extract()
                .response();

        assertEquals("OK", response.jsonPath().getString("result"));

        // Убедитесь, что внешняя служба НЕ была вызвана для ВЫХОДА из системы.
        wireMockServer.verify(0, postRequestedFor(urlEqualTo("/doAction")));
        wireMockServer.verify(0, postRequestedFor(urlEqualTo("/auth")));
    }

    @Test
    @DisplayName("LOGOUT fails when token has not logged in")
    @Description("Verify that LOGOUT fails when token has not performed LOGIN first")
    @Severity(SeverityLevel.NORMAL)
    @Story("System requires login before logout")
    void testLogoutFailsWithoutLogin() {
        String token = generateValidToken();

        // Попытка ВЫХОДА без ВХОДА
        Response response = given()
                .header("X-Api-Key", API_KEY)
                .contentType(ContentType.URLENC)
                .formParam("token", token)
                .formParam("action", "LOGOUT")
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
        wireMockServer.verify(0, postRequestedFor(urlEqualTo("/auth")));
    }

    @Test
    @DisplayName("LOGOUT fails with invalid token format")
    @Description("Verify that LOGOUT fails when token format is invalid")
    @Severity(SeverityLevel.NORMAL)
    @Story("System validates token format for logout")
    void testLogoutFailsWithInvalidToken() {
        String invalidToken = "INVALID_TOKEN_FORMAT";

        Response response = given()
                .header("X-Api-Key", API_KEY)
                .contentType(ContentType.URLENC)
                .formParam("token", invalidToken)
                .formParam("action", "LOGOUT")
                .accept(ContentType.JSON)
                .when()
                .post(ENDPOINT)
                .then()
                .statusCode(200)
                .contentType(ContentType.JSON)
                .extract()
                .response();

        assertEquals("ERROR", response.jsonPath().getString("result"));
    }

    @Test
    @DisplayName("LOGOUT fails without API key")
    @Description("Verify that LOGOUT fails when X-Api-Key header is missing")
    @Severity(SeverityLevel.CRITICAL)
    @Story("System enforces API key for logout")
    void testLogoutFailsWithoutApiKey() {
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

        //Попытка выхода из системы без ключа API.
        Response response = given()
                .contentType(ContentType.URLENC)
                .formParam("token", token)
                .formParam("action", "LOGOUT")
                .accept(ContentType.JSON)
                .when()
                .post(ENDPOINT)
                .then()
                .statusCode(200)
                .contentType(ContentType.JSON)
                .extract()
                .response();

        assertEquals("ERROR", response.jsonPath().getString("result"));
    }

    @Test
    @DisplayName("ACTION fails after LOGOUT")
    @Description("Verify that ACTION fails after LOGOUT has been performed")
    @Severity(SeverityLevel.CRITICAL)
    @Story("User cannot perform actions after logout")
    void testActionFailsAfterLogout() {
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

        // Выполнить ВЫХОД
        given()
                .header("X-Api-Key", API_KEY)
                .contentType(ContentType.URLENC)
                .formParam("token", token)
                .formParam("action", "LOGOUT")
                .accept(ContentType.JSON)
                .when()
                .post(ENDPOINT)
                .then()
                .statusCode(200);

        // Сброс и заглушка /doAction
        wireMockServer.resetRequests();
        wireMockServer.stubFor(post(urlEqualTo("/doAction"))
                .willReturn(aResponse().withStatus(200).withBody("OK")));

        //Попытка ДЕЙСТВИЯ после ВЫХОДА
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

        // Убедитесь, что внешняя служба НЕ была вызвана
        wireMockServer.verify(0, postRequestedFor(urlEqualTo("/doAction")));
    }

    @Test
    @DisplayName("Can LOGIN again after LOGOUT")
    @Description("Verify that user can LOGIN again after performing LOGOUT")
    @Severity(SeverityLevel.NORMAL)
    @Story("User can re-authenticate after logout")
    void testCanLoginAgainAfterLogout() {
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

        // Выполнить ВЫХОД
        given()
                .header("X-Api-Key", API_KEY)
                .contentType(ContentType.URLENC)
                .formParam("token", token)
                .formParam("action", "LOGOUT")
                .accept(ContentType.JSON)
                .when()
                .post(ENDPOINT)
                .then()
                .statusCode(200);

        // Reset and stub /auth again
        wireMockServer.resetRequests();
        wireMockServer.stubFor(post(urlEqualTo("/auth"))
                .willReturn(aResponse().withStatus(200).withBody("OK")));

        // Perform LOGIN again
        Response response = given()
                .header("X-Api-Key", API_KEY)
                .contentType(ContentType.URLENC)
                .formParam("token", token)
                .formParam("action", "LOGIN")
                .accept(ContentType.JSON)
                .when()
                .post(ENDPOINT)
                .then()
                .statusCode(200)
                .contentType(ContentType.JSON)
                .extract()
                .response();

        assertEquals("OK", response.jsonPath().getString("result"));

        // Verify that external service was called
        wireMockServer.verify(1, postRequestedFor(urlEqualTo("/auth")));
    }
}