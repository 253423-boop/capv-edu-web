package com.capvedu.im11;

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

class IM11ContractTest {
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
    }

    @AfterAll
    static void stopApi() {
        if (app != null) app.stop();
        if (services != null) services.close();
    }

    /* ── 1. Route alias: POST /auth/recuperar ── */

    @Test
    void recoverPasswordAliasWorks() throws Exception {
        HttpResponse<String> resp = send(post("/auth/recuperar", null,
                "{\"correo\":\"test@example.com\"}").build());
        assertThat(resp.statusCode()).isIn(200, 202);
    }

    /* ── 2. Route alias: POST /estudiantes/me/compras ── */

    @Test
    void selectPackageByBodyWorks() throws Exception {
        long pkgId = extractLong(ID, send(get("/paquetes?activos=true", adminToken).build()).body());
        HttpResponse<String> resp = send(post("/estudiantes/me/compras", studentToken,
                "{\"paqueteId\":%d}".formatted(pkgId)).build());
        assertThat(resp.statusCode()).isEqualTo(201);
    }

    /* ── 3. Route alias: GET /docentes/me/clase-actual ── */

    @Test
    void currentClassReturns204WhenNoActiveClass() throws Exception {
        HttpResponse<String> resp = send(get("/docentes/me/clase-actual", teacherToken).build());
        assertThat(resp.statusCode()).isEqualTo(204);
    }

    /* ── 4. Route alias: POST /sesiones/reserva/{id}/iniciar ── */

    @Test
    void startClassByReservaRouteWorks() throws Exception {
        long availId = createAvailability();
        long resId = extractLong(ID, send(post("/reservas", studentToken,
                "{\"disponibilidadId\":%d}".formatted(availId)).build()).body());
        send(patch("/reservas/%d/estado".formatted(resId), teacherToken,
                "{\"estado\":\"confirmada\",\"urlSesion\":\"https://meet.google.com/im11-demo\"}").build());
        HttpResponse<String> resp = send(post("/sesiones/reserva/%d/iniciar".formatted(resId), teacherToken,
                "").build());
        assertThat(resp.statusCode()).isEqualTo(201);
    }

    /* ── 5. Route alias: POST /sesiones/reserva/{id}/finalizar ── */

    @Test
    void finishClassByReservaRouteWorks() throws Exception {
        long availId = createAvailability();
        long resId = extractLong(ID, send(post("/reservas", studentToken,
                "{\"disponibilidadId\":%d}".formatted(availId)).build()).body());
        send(patch("/reservas/%d/estado".formatted(resId), teacherToken,
                "{\"estado\":\"confirmada\",\"urlSesion\":\"https://meet.google.com/im11-demo\"}").build());
        send(post("/sesiones/reserva/%d/iniciar".formatted(resId), teacherToken, "").build());
        HttpResponse<String> resp = send(post("/sesiones/reserva/%d/finalizar".formatted(resId), teacherToken,
                "").build());
        assertThat(resp.statusCode()).isEqualTo(200);
    }

    /* ── 6. Error responses include `error` envelope ── */

    @Test
    void errorResponseIncludesEnvelope() throws Exception {
        HttpResponse<String> resp = send(get("/estudiantes/99999", adminToken).build());
        assertThat(resp.statusCode()).isEqualTo(404);
        String body = resp.body();
        assertThat(body).contains("\"error\":");
        assertThat(body).contains("\"code\":\"RECURSO_NO_ENCONTRADO\"");
        assertThat(body).contains("\"message\":\"");
        assertThat(body).contains("\"fields\":");
    }

    @Test
    void validationErrorIncludesEnvelope() throws Exception {
        HttpResponse<String> resp = send(post("/auth/registro", null,
                "{\"nombreCompleto\":\"\",\"correo\":\"invalido\"}").build());
        assertThat(resp.statusCode()).isEqualTo(422);
        String body = resp.body();
        assertThat(body).contains("\"error\":");
        assertThat(body).contains("\"code\":\"VALIDACION_FALLIDA\"");
        assertThat(body).contains("\"fields\":");
    }

    @Test
    void authErrorIncludesEnvelope() throws Exception {
        HttpResponse<String> resp = send(get("/estudiantes", null).build());
        assertThat(resp.statusCode()).isEqualTo(401);
        String body = resp.body();
        assertThat(body).contains("\"error\":");
        assertThat(body).contains("\"code\":\"TOKEN_REQUERIDO\"");
    }

    /* ── 7. All 20 contract methods return valid responses ── */

    @Test
    void allContractMethodsAreAccessible() throws Exception {
        var results = List.of(
            send(get("/niveles", adminToken).build()),
            send(get("/materias", adminToken).build()),
            send(get("/reportes/dashboard?rol=administrador", adminToken).build()),
            send(get("/docentes", adminToken).build()),
            send(get("/estudiantes", adminToken).build()),
            send(get("/paquetes", adminToken).build()),
            send(get("/comprobantes", adminToken).build()),
            send(get("/estudiantes/me/compra-actual", studentToken).build()),
            send(get("/estudiantes/me/comprobantes", studentToken).build()),
            send(get("/disponibilidades", adminToken).build()),
            send(get("/docentes/me/disponibilidades", teacherToken).build()),
            send(get("/reservas/me", studentToken).build()),
            send(get("/reservas", adminToken).build()),
            send(get("/sesiones/me", teacherToken).build()),
            send(get("/sesiones", adminToken).build()),
            send(get("/calificaciones/me", studentToken).build()),
            send(get("/calificaciones", adminToken).build()),
            send(get("/usuarios/me/historial", studentToken).build()),
            send(get("/reportes/operativos", adminToken).build()),
            send(get("/usuarios/me", adminToken).build())
        );
        for (var r : results) {
            assertThat(r.statusCode()).as("GET " + r.request().uri() + " status=" + r.statusCode())
                    .isIn(200, 204);
            if (r.statusCode() == 200) {
                assertThat(r.body()).contains("\"success\":true");
            }
        }
    }

    /* ── 8. Demo credentials match frontend ── */

    @Test
    void demoCredentialsMatchFrontend() throws Exception {
        HttpResponse<String> admin = login("admin@capvedu.local", "DemoAdmin123!");
        assertThat(admin.statusCode()).isEqualTo(200);
        HttpResponse<String> teacher = login("docente@capvedu.local", "DemoDocente123!");
        assertThat(teacher.statusCode()).isEqualTo(200);
        HttpResponse<String> student = login("estudiante@capvedu.local", "DemoEstudiante123!");
        assertThat(student.statusCode()).isEqualTo(200);
    }

    /* ── 9. Pagination query params ── */

    @Test
    void paginationQueryParamsMatchFrontend() throws Exception {
        HttpResponse<String> resp = send(get("/estudiantes?page=1&pageSize=5", adminToken).build());
        assertThat(resp.statusCode()).isEqualTo(200);
        String body = resp.body();
        assertThat(body).contains("\"page\":");
        assertThat(body).contains("\"pageSize\":");
        assertThat(body).contains("\"totalItems\":");
        assertThat(body).contains("\"totalPages\":");
    }

    /* ── 10. Frontend-style query params ── */

    @Test
    void listAvailabilitiesWithFrontendParams() throws Exception {
        HttpResponse<String> resp = send(get("/disponibilidades?docenteId=&soloDisponibles=true", adminToken).build());
        assertThat(resp.statusCode()).isEqualTo(200);
    }

    /* ── helpers ── */

    private static HttpResponse<String> login(String email, String password) throws Exception {
        return send(HttpRequest.newBuilder(URI.create(baseUrl + "/auth/login"))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString("""
                        {"correo":"%s","contrasena":"%s"}
                        """.formatted(email, password)))
                .build());
    }

    private static HttpRequest.Builder get(String path, String accessToken) {
        var builder = HttpRequest.newBuilder(URI.create(baseUrl + path)).GET();
        if (accessToken != null) {
            builder.header("Authorization", "Bearer " + accessToken);
        }
        return builder;
    }

    private static HttpRequest.Builder post(String path, String accessToken, String body) {
        var builder = HttpRequest.newBuilder(URI.create(baseUrl + path))
                .header("Content-Type", "application/json");
        if (accessToken != null) {
            builder.header("Authorization", "Bearer " + accessToken);
        }
        builder.POST(HttpRequest.BodyPublishers.ofString(body));
        return builder;
    }

    private static HttpRequest.Builder patch(String path, String accessToken, String body) {
        var builder = HttpRequest.newBuilder(URI.create(baseUrl + path))
                .header("Content-Type", "application/json");
        if (accessToken != null) {
            builder.header("Authorization", "Bearer " + accessToken);
        }
        builder.method("PATCH", HttpRequest.BodyPublishers.ofString(body));
        return builder;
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

    private static int availCounter = 0;

    private static long createAvailability() throws Exception {
        long offset = 86400 + availCounter++ * 86400;
        String start = Instant.now().plusSeconds(offset).toString();
        String end = Instant.now().plusSeconds(offset + 3600).toString();
        HttpResponse<String> resp = send(post("/docentes/me/disponibilidades", teacherToken,
                "{\"fechaInicio\":\"%s\",\"fechaFin\":\"%s\"}".formatted(start, end)).build());
        assertThat(resp.statusCode()).as("createAvailability: " + resp.body()).isEqualTo(201);
        String body = resp.body();
        assertThat(body).as("createAvailability body missing id").contains("\"id\":");
        return extractLong(ID, body);
    }
}
