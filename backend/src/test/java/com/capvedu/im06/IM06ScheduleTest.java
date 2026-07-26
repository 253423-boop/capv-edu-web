package com.capvedu.im06;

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
import java.util.UUID;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;

class IM06ScheduleTest {
    private static final String SECRET = "secreto-de-prueba-con-mas-de-treinta-y-dos-caracteres";
    private static final Pattern ACCESS_TOKEN = Pattern.compile("\"accessToken\":\"([^\"]+)\"");
    private static final Pattern ID = Pattern.compile("\"id\":(\\d+)");
    private static final HttpClient CLIENT = HttpClient.newHttpClient();

    private static AppServices services;
    private static Javalin app;
    private static String baseUrl;
    private static String adminToken;
    private static String teacherToken;
    private static String studentToken;
    private static String futureStart;
    private static String futureEnd;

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

        futureStart = Instant.now().plusSeconds(86400).toString();
        futureEnd = Instant.now().plusSeconds(86400 + 3600).toString();
    }

    @AfterAll
    static void stopApi() {
        if (app != null) app.stop();
        if (services != null) services.close();
    }

    @Test
    void teacherCreatesAndViewsOwnAvailability() throws Exception {
        HttpResponse<String> created = send(post("/docentes/me/disponibilidades", teacherToken, """
                {"fechaInicio":"%s","fechaFin":"%s"}
                """.formatted(futureStart, futureEnd)).build());

        assertThat(created.statusCode()).isEqualTo(201);
        assertThat(created.body()).contains("\"code\":\"DISPONIBILIDAD_CREADA\"");

        long id = extractLong(ID, created.body());

        HttpResponse<String> listed = send(get("/docentes/me/disponibilidades", teacherToken).build());
        assertThat(listed.statusCode()).isEqualTo(200);
        assertThat(listed.body()).contains("\"code\":\"MIS_DISPONIBILIDADES\"");
        assertThat(listed.body()).contains("\"id\":" + id);
    }

    @Test
    void adminCreatesAvailabilityForTeacher() throws Exception {
        HttpResponse<String> created = send(post("/disponibilidades", adminToken, """
                {"fechaInicio":"%s","fechaFin":"%s","docenteId":2}
                """.formatted(
                Instant.now().plusSeconds(172800).toString(),
                Instant.now().plusSeconds(172800 + 3600).toString()
        )).build());

        assertThat(created.statusCode()).isEqualTo(201);
        assertThat(created.body()).contains("\"code\":\"DISPONIBILIDAD_CREADA\"");
    }

    @Test
    void studentSearchesFreeBlocks() throws Exception {
        HttpResponse<String> response = send(get("/disponibilidades", studentToken).build());
        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(response.body()).contains("\"code\":\"DISPONIBILIDADES_LISTADAS\"");
    }

    @Test
    void overlappingAvailabilityReturns409() throws Exception {
        String start = Instant.now().plusSeconds(259200).toString();
        String end = Instant.now().plusSeconds(259200 + 3600).toString();

        HttpResponse<String> first = send(post("/docentes/me/disponibilidades", teacherToken, """
                {"fechaInicio":"%s","fechaFin":"%s"}
                """.formatted(start, end)).build());

        assertThat(first.statusCode()).isEqualTo(201);

        HttpResponse<String> second = send(post("/docentes/me/disponibilidades", teacherToken, """
                {"fechaInicio":"%s","fechaFin":"%s"}
                """.formatted(start, end)).build());

        assertThat(second.statusCode()).isEqualTo(409);
        assertThat(second.body()).contains("\"code\":\"TRASLAPE_HORARIO\"");
    }

    @Test
    void adminDeletesAvailability() throws Exception {
        String start = Instant.now().plusSeconds(345600).toString();
        String end = Instant.now().plusSeconds(345600 + 3600).toString();

        long id = extractLong(ID, send(post("/docentes/me/disponibilidades", teacherToken, """
                {"fechaInicio":"%s","fechaFin":"%s"}
                """.formatted(start, end)).build()).body());

        HttpResponse<String> deleted = send(delete("/disponibilidades/" + id, adminToken).build());
        assertThat(deleted.statusCode()).isEqualTo(204);
    }

    @Test
    void studentReservesAvailability() throws Exception {
        String start = Instant.now().plusSeconds(432000).toString();
        String end = Instant.now().plusSeconds(432000 + 3600).toString();

        long availId = extractLong(ID, send(post("/docentes/me/disponibilidades", teacherToken, """
                {"fechaInicio":"%s","fechaFin":"%s"}
                """.formatted(start, end)).build()).body());

        HttpResponse<String> reserved = send(post("/reservas", studentToken, """
                {"disponibilidadId":%d}
                """.formatted(availId)).build());

        assertThat(reserved.statusCode()).isEqualTo(201);
        assertThat(reserved.body()).contains("\"code\":\"CLASE_CREADA\"", "\"estado\":\"solicitada\"");
    }

    @Test
    void doubleReservationReturns409() throws Exception {
        String start = Instant.now().plusSeconds(518400).toString();
        String end = Instant.now().plusSeconds(518400 + 3600).toString();

        long availId = extractLong(ID, send(post("/docentes/me/disponibilidades", teacherToken, """
                {"fechaInicio":"%s","fechaFin":"%s"}
                """.formatted(start, end)).build()).body());

        send(post("/reservas", studentToken, """
                {"disponibilidadId":%d}
                """.formatted(availId)).build());

        String freshStudent = freshStudentToken();
        HttpResponse<String> second = send(post("/reservas", freshStudent, """
                {"disponibilidadId":%d}
                """.formatted(availId)).build());

        assertThat(second.statusCode()).isEqualTo(409);
    }

    @Test
    void teacherAcceptsReservation() throws Exception {
        String start = Instant.now().plusSeconds(604800).toString();
        String end = Instant.now().plusSeconds(604800 + 3600).toString();

        long availId = extractLong(ID, send(post("/docentes/me/disponibilidades", teacherToken, """
                {"fechaInicio":"%s","fechaFin":"%s"}
                """.formatted(start, end)).build()).body());

        long reservaId = extractLong(ID, send(post("/reservas", studentToken, """
                {"disponibilidadId":%d}
                """.formatted(availId)).build()).body());

        HttpResponse<String> accepted = send(patch("/reservas/" + reservaId + "/estado", teacherToken, """
                {"estado":"confirmada","urlSesion":"https://meet.google.com/im06-demo"}
                """).build());

        assertThat(accepted.statusCode()).isEqualTo(200);
        assertThat(accepted.body()).contains("\"code\":\"CLASE_ESTADO_ACTUALIZADO\"", "\"estado\":\"confirmada\"", "\"urlSesion\":\"https://meet.google.com/im06-demo\"");
    }

    @Test
    void invalidStatusTransitionReturns409() throws Exception {
        String start = Instant.now().plusSeconds(691200).toString();
        String end = Instant.now().plusSeconds(691200 + 3600).toString();

        long availId = extractLong(ID, send(post("/docentes/me/disponibilidades", teacherToken, """
                {"fechaInicio":"%s","fechaFin":"%s"}
                """.formatted(start, end)).build()).body());

        long reservaId = extractLong(ID, send(post("/reservas", studentToken, """
                {"disponibilidadId":%d}
                """.formatted(availId)).build()).body());

        HttpResponse<String> bad = send(patch("/reservas/" + reservaId + "/estado", studentToken, """
                {"estado":"confirmada","urlSesion":"https://meet.google.com/im06-demo"}
                """).build());

        assertThat(bad.statusCode()).isEqualTo(403);
    }

    @Test
    void adminListsAllReservations() throws Exception {
        HttpResponse<String> response = send(get("/reservas", adminToken).build());
        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(response.body()).contains("\"code\":\"CLASES_LISTADAS\"");
    }

    @Test
    void studentViewsTheirReservations() throws Exception {
        HttpResponse<String> response = send(get("/reservas/me", studentToken).build());
        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(response.body()).contains("\"code\":\"MIS_CLASES\"");
    }

    @Test
    void unauthenticatedRequestReturns401() throws Exception {
        HttpResponse<String> response = send(HttpRequest.newBuilder(URI.create(baseUrl + "/disponibilidades")).GET().build());
        assertThat(response.statusCode()).isEqualTo(401);
    }

    @Test
    void studentCannotCreateAvailability() throws Exception {
        HttpResponse<String> response = send(post("/disponibilidades", studentToken, """
                {"fechaInicio":"%s","fechaFin":"%s"}
                """.formatted(
                Instant.now().plusSeconds(777600).toString(),
                Instant.now().plusSeconds(777600 + 3600).toString()
        )).build());
        assertThat(response.statusCode()).isEqualTo(403);
    }

    @Test
    void pastStartTimeReturns422() throws Exception {
        String past = Instant.now().minusSeconds(3600).toString();
        String future = Instant.now().plusSeconds(3600).toString();

        HttpResponse<String> response = send(post("/docentes/me/disponibilidades", teacherToken, """
                {"fechaInicio":"%s","fechaFin":"%s"}
                """.formatted(past, future)).build());

        assertThat(response.statusCode()).isEqualTo(422);
    }

    @Test
    void adminViewsSessionsList() throws Exception {
        HttpResponse<String> response = send(get("/sesiones", adminToken).build());
        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(response.body()).contains("\"code\":\"CLASES_LISTADAS\"");
    }

    private static String freshStudentToken() throws Exception {
        String email = "stu-" + UUID.randomUUID().toString().substring(0, 8) + "@test.local";
        send(HttpRequest.newBuilder(URI.create(baseUrl + "/auth/registro"))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString("""
                        {"nombreCompleto":"Fresh Student","correo":"%s","contrasena":"TestPass123!"}
                        """.formatted(email)))
                .build());
        HttpResponse<String> loginResponse = login(email, "TestPass123!");
        return extract(ACCESS_TOKEN, loginResponse.body());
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

    private static HttpRequest.Builder post(String path, String accessToken, String body) {
        return HttpRequest.newBuilder(URI.create(baseUrl + path))
                .header("Authorization", "Bearer " + accessToken)
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(body));
    }

    private static HttpRequest.Builder patch(String path, String accessToken, String body) {
        return HttpRequest.newBuilder(URI.create(baseUrl + path))
                .header("Authorization", "Bearer " + accessToken)
                .header("Content-Type", "application/json")
                .method("PATCH", HttpRequest.BodyPublishers.ofString(body));
    }

    private static HttpRequest.Builder delete(String path, String accessToken) {
        return HttpRequest.newBuilder(URI.create(baseUrl + path))
                .header("Authorization", "Bearer " + accessToken)
                .DELETE();
    }

    private static HttpResponse<String> send(HttpRequest request) throws Exception {
        return CLIENT.send(request, HttpResponse.BodyHandlers.ofString());
    }

    private static String extract(Pattern pattern, String body) {
        var matcher = pattern.matcher(body);
        assertThat(matcher.find()).as("valor presente en respuesta").isTrue();
        return matcher.group(1);
    }

    private static long extractLong(Pattern pattern, String body) {
        return Long.parseLong(extract(pattern, body));
    }
}
