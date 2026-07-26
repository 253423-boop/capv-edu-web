package com.capvedu.im02;

import com.capvedu.config.AppConfig;
import com.capvedu.config.AppServices;
import com.capvedu.config.RouteConfig;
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
import java.util.UUID;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;

class IM02AuthTest {
    private static final String SECRET = "secreto-de-prueba-con-mas-de-treinta-y-dos-caracteres";
    private static final Pattern ACCESS_TOKEN = Pattern.compile("\"accessToken\":\"([^\"]+)\"");
    private static final Pattern REFRESH_TOKEN = Pattern.compile("\"refreshToken\":\"([^\"]+)\"");
    private static final HttpClient CLIENT = HttpClient.newHttpClient();

    private static AppServices services;
    private static Javalin app;
    private static String baseUrl;

    @BeforeAll
    static void startApi() {
        AppConfig config = new AppConfig(
                "test",
                0,
                "/api/v1",
                List.of("http://localhost:5500"),
                true,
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
    void loginAndProfileFlowWorksForDemoUser() throws Exception {
        HttpResponse<String> login = login("estudiante@capvedu.local", "DemoEstudiante123!");
        String accessToken = extract(ACCESS_TOKEN, login.body());

        HttpResponse<String> profile = send(get("/usuarios/me", accessToken).build());

        assertThat(login.statusCode()).isEqualTo(200);
        assertThat(login.body()).contains("\"code\":\"SESION_INICIADA\"", "\"role\":\"ESTUDIANTE\"");
        assertThat(login.body()).doesNotContain("DemoEstudiante123!", "contrasena", "password");
        assertThat(profile.statusCode()).isEqualTo(200);
        assertThat(profile.body()).contains(
                "\"code\":\"PERFIL_OBTENIDO\"",
                "\"correo\":\"estudiante@capvedu.local\"",
                "\"estado\":\"activo\""
        );
    }

    @Test
    void rejectsInvalidCredentialsAndInvalidRegistrationFields() throws Exception {
        HttpResponse<String> badLogin = login("estudiante@capvedu.local", "incorrecta");
        HttpResponse<String> badRegister = send(post("/auth/registro", """
                {"nombreCompleto":"Al","correo":"correo-invalido","contrasena":"123"}
                """).build());

        assertThat(badLogin.statusCode()).isEqualTo(401);
        assertThat(badLogin.body()).contains("\"code\":\"CREDENCIALES_INVALIDAS\"");
        assertThat(badRegister.statusCode()).isEqualTo(422);
        assertThat(badRegister.body()).contains(
                "\"code\":\"VALIDACION_FALLIDA\"",
                "\"correo\":\"Correo electrónico inválido\"",
                "\"contrasena\":\"Debe contener al menos 8 caracteres\""
        );
    }

    @Test
    void publicRegistrationCreatesOnlyStudentAndRejectsDuplicateEmail() throws Exception {
        String email = "nuevo-" + UUID.randomUUID() + "@capvedu.local";

        HttpResponse<String> created = send(post("/auth/registro", """
                {"nombreCompleto":"Nueva Estudiante","correo":"%s","contrasena":"NuevaClave123"}
                """.formatted(email)).build());
        HttpResponse<String> duplicate = send(post("/auth/registro", """
                {"nombreCompleto":"Otra Estudiante","correo":"%s","contrasena":"OtraClave123"}
                """.formatted(email)).build());

        assertThat(created.statusCode()).isEqualTo(201);
        assertThat(created.body()).contains("\"code\":\"CUENTA_CREADA\"", "\"role\":\"ESTUDIANTE\"");
        assertThat(duplicate.statusCode()).isEqualTo(409);
        assertThat(duplicate.body()).contains("\"code\":\"CORREO_YA_REGISTRADO\"");
        assertThat(login(email, "NuevaClave123").statusCode()).isEqualTo(200);
    }

    @Test
    void refreshTokenIsStoredRotatedAndRevokedOnReuse() throws Exception {
        HttpResponse<String> login = login("docente@capvedu.local", "DemoDocente123!");
        String refreshToken = extract(REFRESH_TOKEN, login.body());

        HttpResponse<String> refreshed = send(post("/auth/refresh", """
                {"refreshToken":"%s"}
                """.formatted(refreshToken)).build());
        HttpResponse<String> reused = send(post("/auth/refresh", """
                {"refreshToken":"%s"}
                """.formatted(refreshToken)).build());

        assertThat(refreshed.statusCode()).isEqualTo(200);
        assertThat(refreshed.body()).contains("\"code\":\"TOKEN_RENOVADO\"");
        assertThat(reused.statusCode()).isEqualTo(401);
        assertThat(reused.body()).contains("\"code\":\"TOKEN_INVALIDO\"");
    }

    @Test
    void updateProfileValidatesAndPersistsName() throws Exception {
        HttpResponse<String> login = login("admin@capvedu.local", "DemoAdmin123!");
        String accessToken = extract(ACCESS_TOKEN, login.body());

        HttpResponse<String> invalid = send(patch("/usuarios/me", accessToken, """
                {"nombreCompleto":"An"}
                """).build());
        HttpResponse<String> updated = send(patch("/usuarios/me", accessToken, """
                {"nombreCompleto":"Ana Admin Actualizada"}
                """).build());

        assertThat(invalid.statusCode()).isEqualTo(422);
        assertThat(invalid.body()).contains("\"nombreCompleto\":\"Debe contener al menos 3 caracteres\"");
        assertThat(updated.statusCode()).isEqualTo(200);
        assertThat(updated.body()).contains("\"code\":\"PERFIL_ACTUALIZADO\"", "Ana Admin Actualizada");
        assertThat(send(get("/usuarios/me", accessToken).build()).body()).contains("Ana Admin Actualizada");
    }

    @Test
    void logoutRequiresTokenAndRevokesUserRefreshTokens() throws Exception {
        HttpResponse<String> login = login("estudiante@capvedu.local", "DemoEstudiante123!");
        String accessToken = extract(ACCESS_TOKEN, login.body());
        String refreshToken = extract(REFRESH_TOKEN, login.body());

        HttpResponse<String> missingToken = send(post("/auth/logout", "").build());
        HttpResponse<String> logout = send(HttpRequest.newBuilder(URI.create(baseUrl + "/auth/logout"))
                .header("Authorization", "Bearer " + accessToken)
                .POST(HttpRequest.BodyPublishers.noBody())
                .build());
        HttpResponse<String> refreshedAfterLogout = send(post("/auth/refresh", """
                {"refreshToken":"%s"}
                """.formatted(refreshToken)).build());

        assertThat(missingToken.statusCode()).isEqualTo(401);
        assertThat(logout.statusCode()).isEqualTo(204);
        assertThat(refreshedAfterLogout.statusCode()).isEqualTo(401);
        assertThat(refreshedAfterLogout.body()).contains("\"code\":\"TOKEN_INVALIDO\"");
    }

    private static HttpResponse<String> login(String email, String password) throws Exception {
        return send(post("/auth/login", """
                {"correo":"%s","contrasena":"%s"}
                """.formatted(email, password)).build());
    }

    private static HttpRequest.Builder get(String path, String accessToken) {
        return HttpRequest.newBuilder(URI.create(baseUrl + path))
                .header("Authorization", "Bearer " + accessToken)
                .GET();
    }

    private static HttpRequest.Builder post(String path, String body) {
        return HttpRequest.newBuilder(URI.create(baseUrl + path))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(body));
    }

    private static HttpRequest.Builder patch(String path, String accessToken, String body) {
        return HttpRequest.newBuilder(URI.create(baseUrl + path))
                .header("Authorization", "Bearer " + accessToken)
                .header("Content-Type", "application/json")
                .method("PATCH", HttpRequest.BodyPublishers.ofString(body));
    }

    private static HttpResponse<String> send(HttpRequest request) throws Exception {
        return CLIENT.send(request, HttpResponse.BodyHandlers.ofString());
    }

    private static String extract(Pattern pattern, String body) {
        var matcher = pattern.matcher(body);
        assertThat(matcher.find()).as("token presente en respuesta").isTrue();
        return matcher.group(1);
    }
}
