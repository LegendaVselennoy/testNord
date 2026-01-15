package code;

import com.github.tomakehurst.wiremock.WireMockServer;
import io.qameta.allure.restassured.AllureRestAssured;
import io.restassured.RestAssured;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;

import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.wireMockConfig;

public abstract class BaseTest {
    protected static final String BASE_URL = "http://localhost:8080";
    protected static final String API_KEY = "qazWSXedc";
    protected static final String ENDPOINT = BASE_URL + "/endpoint";

    protected WireMockServer wireMockServer;
    protected static final int WIREMOCK_PORT = 8888;
    protected static final String MOCK_BASE_URL = "http://localhost:" + WIREMOCK_PORT;

    @BeforeEach
    void setUp() {
        // Start WireMock server
        wireMockServer = new WireMockServer(wireMockConfig().port(WIREMOCK_PORT));
        wireMockServer.start();

        // Configure REST Assured
        RestAssured.baseURI = BASE_URL;
        RestAssured.filters(new AllureRestAssured());
        RestAssured.enableLoggingOfRequestAndResponseIfValidationFails();
    }

    @AfterEach
    void tearDown() {
        if (wireMockServer != null && wireMockServer.isRunning()) {
            wireMockServer.stop();
        }
    }

    /**
     * Создает действительный 32-значный токен, состоящий из A-Z0-9.
     */
    protected String generateValidToken() {
        String chars = "ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789";
        StringBuilder token = new StringBuilder(32);
        for (int i = 0; i < 32; i++) {
            int index = (int) (Math.random() * chars.length());
            token.append(chars.charAt(index));
        }
        return token.toString();
    }
}