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
import static org.junit.jupiter.api.Assertions.assertTrue;

@Epic("Authentication")
@Feature("LOGIN Action")
public class LoginTest extends BaseTest {

    @Test
    @DisplayName("Successful LOGIN with valid token")
    @Description("Verify that LOGIN action succeeds when external service returns 200 OK")
    @Severity(SeverityLevel.CRITICAL)
    @Story("User can successfully login with valid credentials")
    void testSuccessfulLogin() {
        String token = generateValidToken();

        // Макет внешней конечной точки службы/аутентификации для возврата 200 ОК
        wireMockServer.stubFor(post(urlEqualTo("/auth"))
                .withHeader("Content-Type", containing("application/x-www-form-urlencoded"))
                .withRequestBody(containing("token=" + token))
                .willReturn(aResponse()
                        .withStatus(200)
                        .withBody("OK")));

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

        // Убедитесь, что была вызвана внешняя служба
        wireMockServer.verify(1, postRequestedFor(urlEqualTo("/auth"))
                .withRequestBody(containing("token=" + token)));
    }

    @Test
    @DisplayName("LOGIN fails when external service returns error")
    @Description("Verify that LOGIN action fails when external service returns non-200 status")
    @Severity(SeverityLevel.CRITICAL)
    @Story("Login fails when authentication service is unavailable")
    void testLoginFailsWhenExternalServiceReturnsError() {
        String token = generateValidToken();

        // Имитируйте конечную точку внешней службы/аутентификации, чтобы вернуть 500 Внутренняя ошибка сервера
        wireMockServer.stubFor(post(urlEqualTo("/auth"))
                .willReturn(aResponse()
                        .withStatus(500)
                        .withBody("Internal Server Error")));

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

        assertEquals("ERROR", response.jsonPath().getString("result"));
        assertNotNull(response.jsonPath().getString("message"));

        // Убедитесь, что была вызвана внешняя служба
        wireMockServer.verify(1, postRequestedFor(urlEqualTo("/auth")));
    }

    @Test
    @DisplayName("LOGIN fails with invalid token format")
    @Description("Verify that LOGIN action fails when token is not 32 characters")
    @Severity(SeverityLevel.NORMAL)
    @Story("System validates token format")
    void testLoginFailsWithInvalidTokenFormat() {
        String invalidToken = "SHORT_TOKEN";

        Response response = given()
                .header("X-Api-Key", API_KEY)
                .contentType(ContentType.URLENC)
                .formParam("token", invalidToken)
                .formParam("action", "LOGIN")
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
        wireMockServer.verify(0, postRequestedFor(urlEqualTo("/auth")));
    }

    @Test
    @DisplayName("LOGIN fails with token containing invalid characters")
    @Description("Verify that LOGIN action fails when token contains characters other than A-Z0-9")
    @Severity(SeverityLevel.NORMAL)
    @Story("System validates token character set")
    void testLoginFailsWithInvalidTokenCharacters() {
        String invalidToken = "ABCDEFGHIJKLMNOPQRSTUVWXYZ01234!"; // Contains '!' which is invalid

        Response response = given()
                .header("X-Api-Key", API_KEY)
                .contentType(ContentType.URLENC)
                .formParam("token", invalidToken)
                .formParam("action", "LOGIN")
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
        wireMockServer.verify(0, postRequestedFor(urlEqualTo("/auth")));
    }

    @Test
    @DisplayName("LOGIN fails without API key")
    @Description("Verify that LOGIN action fails when X-Api-Key header is missing")
    @Severity(SeverityLevel.CRITICAL)
    @Story("System enforces API key authentication")
    void testLoginFailsWithoutApiKey() {
        String token = generateValidToken();

        Response response = given()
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

        assertEquals("ERROR", response.jsonPath().getString("result"));

        // Убедитесь, что внешняя служба НЕ была вызвана
        wireMockServer.verify(0, postRequestedFor(urlEqualTo("/auth")));
    }

    @Test
    @DisplayName("LOGIN fails with incorrect API key")
    @Description("Verify that LOGIN action fails when X-Api-Key header contains wrong value")
    @Severity(SeverityLevel.CRITICAL)
    @Story("System validates API key")
    void testLoginFailsWithIncorrectApiKey() {
        String token = generateValidToken();

        Response response = given()
                .header("X-Api-Key", "wrong-key")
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

        assertEquals("ERROR", response.jsonPath().getString("result"));

        // Убедитесь, что внешняя служба НЕ была вызвана
        wireMockServer.verify(0, postRequestedFor(urlEqualTo("/auth")));
    }

    @Test
    @Severity(SeverityLevel.NORMAL)
    void testLoginHandlesTimeout() {
        String token = generateValidToken();

        wireMockServer.stubFor(post(urlEqualTo("/auth"))
                .willReturn(aResponse()
                        .withStatus(200)
                        .withFixedDelay(10000))); // 10 second delay

        Response response = given()
                .header("X-Api-Key", API_KEY)
                .contentType(ContentType.URLENC)
                .formParam("token", token)
                .formParam("action", "LOGIN")
                .accept(ContentType.JSON)
                .when()
                .post(ENDPOINT)
                .then()
                .extract()
                .response();

        // Должен либо истечь тайм-аут, либо вернуть ошибку
        assertTrue(response.getStatusCode() >= 400 ||
                "ERROR".equals(response.jsonPath().getString("result")));
    }
}