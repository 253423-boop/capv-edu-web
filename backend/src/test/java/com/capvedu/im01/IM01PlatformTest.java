package com.capvedu.im01;

import com.capvedu.config.AppConfig;
import com.capvedu.config.AppServices;
import com.capvedu.config.RouteConfig;
import com.capvedu.model.Role;
import com.capvedu.model.UserPrincipal;
import com.capvedu.security.TokenPair;
import io.javalin.Javalin;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class IM01PlatformTest {
    private static final String SECRET = "secreto-de-prueba-con-mas-de-treinta-y-dos-caracteres";
    private static final HttpClient CLIENT = HttpClient.newHttpClient();

    private static AppConfig config;
    private static AppServices services;
    private static Javalin app;
    private static String baseUrl;

    @BeforeAll
    static void startApi() {
        config = new AppConfig(
                "test",
                0,
                "/api/v1",
                List.of("http://localhost:5500"),
                false,
                SECRET,
                "capv-edu-test",
                Duration.ofMinutes(5),
                Duration.ofDays(1),
                10,
                "jdbc:mysql://localhost:3306/capv_edu",
                "capv_app",
                "",
                10,
                2,
                1_000,
                "local",
                Path.of("uploads-test"),
                5_242_880,
                "us-east-1",
                "",
                "comprobantes/"
        );
        services = AppServices.create(config);
        app = Javalin.create(javalin -> RouteConfig.register(javalin, config, services)).start(0);
        baseUrl = "http://localhost:" + app.port() + config.basePath();
    }

    @AfterAll
    static void stopApi() {
        if (app != null) {
            app.stop();
        }
        if (services != null) {
            services.close();
        }
    }

    @Test
    void healthEndpointsReturnUniformResponsesWithRequestId() throws Exception {
        for (String path : List.of("/health", "/health/live", "/health/ready")) {
            HttpResponse<String> response = send(get(path)
                    .header("X-Request-Id", "im01-request")
                    .build());

            assertThat(response.statusCode()).isEqualTo(200);
            assertThat(response.headers().firstValue("X-Request-Id")).contains("im01-request");
            assertThat(response.headers().firstValue("Content-Type").orElse("")).contains("application/json");
            assertThat(response.body()).contains(
                    "\"success\":true",
                    "\"code\":\"SALUD_OK\"",
                    "\"requestId\":\"im01-request\"",
                    "\"database\":\"no_configurada\""
            );
        }
    }

    @Test
    void corsOnlyAllowsConfiguredOrigins() throws Exception {
        HttpResponse<String> allowed = send(get("/health")
                .header("Origin", "http://localhost:5500")
                .build());
        HttpResponse<String> denied = send(get("/health")
                .header("Origin", "http://evil.local")
                .build());

        assertThat(allowed.headers().firstValue("Access-Control-Allow-Origin")).contains("http://localhost:5500");
        assertThat(denied.headers().firstValue("Access-Control-Allow-Origin")).isEmpty();
    }

    @Test
    void errorsDoNotExposeInternalTraces() throws Exception {
        HttpResponse<String> response = send(get("/no-existe").build());

        assertThat(response.statusCode()).isEqualTo(404);
        assertThat(response.body()).contains(
                "\"success\":false",
                "\"code\":\"RECURSO_NO_ENCONTRADO\"",
                "\"requestId\":"
        );
        assertThat(response.body()).doesNotContain("Exception", "at com.capvedu", "stackTrace");
    }

    @Test
    void protectedRoutesDistinguishMissingTokenAndWrongRole() throws Exception {
        HttpResponse<String> missingToken = send(get("/estudiantes").build());
        TokenPair docenteToken = services.jwtService().issue(new UserPrincipal(
                20L,
                "docente@capvedu.local",
                "Docente Test",
                Role.DOCENTE
        ));
        HttpResponse<String> wrongRole = send(get("/estudiantes")
                .header("Authorization", "Bearer " + docenteToken.accessToken())
                .build());

        assertThat(missingToken.statusCode()).isEqualTo(401);
        assertThat(missingToken.body()).contains("\"code\":\"TOKEN_REQUERIDO\"");
        assertThat(wrongRole.statusCode()).isEqualTo(403);
        assertThat(wrongRole.body()).contains("\"code\":\"ACCESO_DENEGADO\"");
    }

    private static HttpRequest.Builder get(String path) {
        return HttpRequest.newBuilder(URI.create(baseUrl + path)).GET();
    }

    private static HttpResponse<String> send(HttpRequest request) throws Exception {
        return CLIENT.send(request, HttpResponse.BodyHandlers.ofString());
    }
}
