package com.capvedu.im08;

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
import java.time.Instant;
import java.util.List;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;

class IM08StudentPortalTest {
    private static final String SECRET = "secreto-de-prueba-con-mas-de-treinta-y-dos-caracteres";
    private static final Pattern ACCESS_TOKEN = Pattern.compile("\"accessToken\":\"([^\"]+)\"");
    private static final HttpClient CLIENT = HttpClient.newHttpClient();

    private static AppServices services;
    private static Javalin app;
    private static String baseUrl;
    private static String adminToken;
    private static String teacherToken;
    private static String studentToken;
    private static String secondStudentToken;

    @BeforeAll
    static void startApi() throws Exception {
        AppConfig config = new AppConfig(
                "test", 0, "/api/v1",
                List.of("http://localhost:5500"), true,
                SECRET, "capv-edu-test",
                Duration.ofMinutes(5), Duration.ofDays(1), 10,
                "jdbc:mysql://localhost:3306/capv_edu", "capv_app", "",
                10, 2, 1_000,
                "local", Path.of("uploads-test"), 5_242_880,
                "us-east-1", "", "comprobantes/"
        );
        services = AppServices.create(config);
        app = Javalin.create(javalin -> RouteConfig.register(javalin, config, services)).start(0);
        baseUrl = "http://localhost:" + app.port() + config.basePath();
        adminToken = extract(ACCESS_TOKEN, login("admin@capvedu.local", "DemoAdmin123!").body());
        teacherToken = extract(ACCESS_TOKEN, login("docente@capvedu.local", "DemoDocente123!").body());
        studentToken = extract(ACCESS_TOKEN, login("estudiante@capvedu.local", "DemoEstudiante123!").body());

        String email = "stu2-" + java.util.UUID.randomUUID().toString().substring(0, 8) + "@test.local";
        send(HttpRequest.newBuilder(URI.create(baseUrl + "/auth/registro"))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString("""
                        {"nombreCompleto":"Second Student","correo":"%s","contrasena":"TestPass123!"}
                        """.formatted(email)))
                .build());
        secondStudentToken = extract(ACCESS_TOKEN, login(email, "TestPass123!").body());
    }

    @AfterAll
    static void stopApi() {
        if (app != null) app.stop();
        if (services != null) services.close();
    }

    @Test
    void studentDashboardReturnsData() throws Exception {
        HttpResponse<String> response = send(get("/estudiantes/me/dashboard", studentToken).build());
        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(response.body()).contains("\"code\":\"DASHBOARD_ESTUDIANTE\"");
        assertThat(response.body()).contains("\"paqueteActivo\"", "\"paqueteNombre\":\"Basico\"", "\"saldoSesiones\"", "\"proximaClase\"");
    }

    @Test
    void studentListsOwnReceipts() throws Exception {
        HttpResponse<String> response = send(get("/estudiantes/me/comprobantes", studentToken).build());
        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(response.body()).contains("\"code\":\"COMPROBANTES_LISTADOS\"");
    }

    @Test
    void studentViewsOwnHistory() throws Exception {
        HttpResponse<String> response = send(get("/usuarios/me/historial", studentToken).build());
        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(response.body()).contains("\"code\":\"HISTORIAL_OBTENIDO\"");
        assertThat(response.body()).contains("\"clases\"", "\"calificaciones\"");
    }

    @Test
    void teacherViewsOwnHistory() throws Exception {
        HttpResponse<String> response = send(get("/usuarios/me/historial", teacherToken).build());
        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(response.body()).contains("\"code\":\"HISTORIAL_OBTENIDO\"");
        assertThat(response.body()).contains("\"clases\"", "\"calificaciones\"");
    }

    @Test
    void unauthenticatedReturns401() throws Exception {
        HttpResponse<String> dash = send(HttpRequest.newBuilder(URI.create(baseUrl + "/estudiantes/me/dashboard")).GET().build());
        assertThat(dash.statusCode()).isEqualTo(401);

        HttpResponse<String> hist = send(HttpRequest.newBuilder(URI.create(baseUrl + "/usuarios/me/historial")).GET().build());
        assertThat(hist.statusCode()).isEqualTo(401);

        HttpResponse<String> rec = send(HttpRequest.newBuilder(URI.create(baseUrl + "/estudiantes/me/comprobantes")).GET().build());
        assertThat(rec.statusCode()).isEqualTo(401);
    }

    @Test
    void studentOnlyEndpointsRejectTeacher() throws Exception {
        HttpResponse<String> dash = send(get("/estudiantes/me/dashboard", teacherToken).build());
        assertThat(dash.statusCode()).isEqualTo(403);

        HttpResponse<String> rec = send(get("/estudiantes/me/comprobantes", teacherToken).build());
        assertThat(rec.statusCode()).isEqualTo(403);
    }

    @Test
    void adminCannotAccessStudentDashboard() throws Exception {
        HttpResponse<String> response = send(get("/estudiantes/me/dashboard", adminToken).build());
        assertThat(response.statusCode()).isEqualTo(403);
    }

    private static HttpResponse<String> login(String email, String password) throws Exception {
        return send(HttpRequest.newBuilder(URI.create(baseUrl + "/auth/login"))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString("""
                        {"correo":"%s","contrasena":"%s"}
                        """.formatted(email, password)))
                .build());
    }

    private static HttpRequest.Builder get(String path, String accessToken) {
        return HttpRequest.newBuilder(URI.create(baseUrl + path))
                .header("Authorization", "Bearer " + accessToken)
                .GET();
    }

    private static HttpResponse<String> send(HttpRequest request) throws Exception {
        return CLIENT.send(request, HttpResponse.BodyHandlers.ofString());
    }

    private static String extract(Pattern pattern, String body) {
        var matcher = pattern.matcher(body);
        assertThat(matcher.find()).as("valor presente en respuesta").isTrue();
        return matcher.group(1);
    }
}
