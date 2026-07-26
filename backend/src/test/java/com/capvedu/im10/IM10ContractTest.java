package com.capvedu.im10;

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

class IM10ContractTest {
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

    /* ── Response format ── */

    @Test
    void allResponsesHaveRequiredFields() throws Exception {
        for (var endpoint : List.of(
                get("/niveles", adminToken),
                get("/materias", adminToken),
                get("/reportes/dashboard", adminToken),
                get("/estudiantes", adminToken),
                get("/docentes", adminToken),
                get("/paquetes", adminToken),
                get("/datos-transferencia", adminToken),
                get("/reservas", adminToken),
                get("/sesiones", adminToken),
                get("/disponibilidades", adminToken)
        )) {
            HttpResponse<String> resp = send(endpoint.build());
            assertThat(resp.statusCode()).isEqualTo(200);
            String body = resp.body();
            assertThat(body).contains("\"success\":true");
            assertThat(body).contains("\"code\":\"");
            assertThat(body).contains("\"message\":\"");
            assertThat(body).contains("\"requestId\":\"");
            assertThat(body).contains("\"timestamp\":");
        }
    }

    /* ── 401 Unauthenticated ── */

    @Test
    void allPrivateEndpointsRejectWithoutToken() throws Exception {
        var publicPrefixes = List.of("/health", "/auth/login", "/auth/registro", "/auth/recuperar-contrasena");
        String[] endpoints = {
                "/niveles", "/materias", "/reportes/dashboard",
                "/estudiantes", "/estudiantes/1", "/docentes", "/docentes/1",
                "/paquetes", "/datos-transferencia", "/comprobantes", "/comprobantes/1/archivo",
                "/disponibilidades", "/reservas", "/reservas/me", "/reservas/1", "/sesiones", "/sesiones/me",
                "/calificaciones", "/calificaciones/me",
                "/reportes/operativos", "/reportes/demanda-materia",
                "/docentes/me/disponibilidades", "/docentes/me/dashboard",
                "/estudiantes/me/dashboard", "/estudiantes/me/comprobantes",
                "/estudiantes/me/compra-actual", "/estudiantes/me/compras",
                "/usuarios/me", "/usuarios/me/historial"
        };
        for (String path : endpoints) {
            HttpResponse<String> resp = send(HttpRequest.newBuilder(URI.create(baseUrl + path)).GET().build());
            assertThat(resp.statusCode())
                    .as("GET " + path + " debe rechazar 401 sin token")
                    .isEqualTo(401);
            assertThat(resp.body()).contains("\"code\":\"TOKEN_REQUERIDO\"");
        }
    }

    /* ── 403 Wrong role ── */

    @Test
    void studentCannotAccessAdminEndpoints() throws Exception {
        List<HttpRequest.Builder> endpoints = List.of(
                get("/estudiantes", studentToken),
                post("/niveles", studentToken, "{\"nombre\":\"X\"}"),
                post("/materias", studentToken, "{\"nombre\":\"X\",\"nivelIds\":[]}"),
                post("/paquetes", studentToken, "{\"nombre\":\"X\",\"sesiones\":1,\"precio\":100}"),
                post("/docentes", studentToken, "{\"nombreCompleto\":\"X\",\"correo\":\"x@x.x\",\"asignaciones\":[]}"),
                get("/comprobantes", studentToken),
                get("/reservas", studentToken),
                get("/sesiones", studentToken),
                get("/calificaciones", studentToken),
                get("/reportes/operativos", studentToken)
        );
        for (var builder : endpoints) {
            HttpResponse<String> resp = send(builder.build());
            assertThat(resp.statusCode())
                    .as("estudiante debe recibir 403 en endpoint admin")
                    .isEqualTo(403);
            assertThat(resp.body()).contains("\"code\":\"ACCESO_DENEGADO\"");
        }
    }

    @Test
    void studentCannotAccessTeacherDashboard() throws Exception {
        HttpResponse<String> resp = send(get("/docentes/me/dashboard", studentToken).build());
        assertThat(resp.statusCode()).isEqualTo(403);
    }

    @Test
    void teacherCannotAccessStudentDashboard() throws Exception {
        HttpResponse<String> resp = send(get("/estudiantes/me/dashboard", teacherToken).build());
        assertThat(resp.statusCode()).isEqualTo(403);
    }

    @Test
    void studentCannotAccessTeacherAvailability() throws Exception {
        HttpResponse<String> resp = send(post("/docentes/me/disponibilidades", studentToken,
                "{\"fechaInicio\":\"2026-12-01T10:00:00Z\",\"fechaFin\":\"2026-12-01T11:00:00Z\"}").build());
        assertThat(resp.statusCode()).isEqualTo(403);
    }

    /* ── 404 Not found ── */

    @Test
    void notFoundReturnsProperCode() throws Exception {
        List<HttpRequest.Builder> endpoints = List.of(
                get("/estudiantes/99999", adminToken),
                get("/docentes/99999", adminToken),
                get("/reservas/99999", adminToken),
                get("/comprobantes/99999", adminToken)
        );
        for (var builder : endpoints) {
            HttpResponse<String> resp = send(builder.build());
            assertThat(resp.statusCode()).isEqualTo(404);
            assertThat(resp.body()).contains("\"code\":\"RECURSO_NO_ENCONTRADO\"");
        }
    }

    /* ── 422 Validation ── */

    @Test
    void validationReturns422WithFieldErrors() throws Exception {
        HttpResponse<String> resp = send(post("/auth/registro", null, """
                {"nombreCompleto":"","correo":"invalido"}
                """).build());
        assertThat(resp.statusCode()).isEqualTo(422);
        assertThat(resp.body()).contains("\"code\":\"VALIDACION_FALLIDA\"");
    }

    @Test
    void gradeOutOfRangeReturns422() throws Exception {
        HttpResponse<String> resp = send(post("/calificaciones", studentToken, """
                {"claseId":1,"estrellas":6,"comentario":"mal"}
                """).build());
        assertThat(resp.statusCode()).isEqualTo(422);
        assertThat(resp.body()).contains("\"code\":\"VALIDACION_FALLIDA\"");
    }

    @Test
    void loginWithInvalidBodyReturns422() throws Exception {
        HttpResponse<String> resp = send(post("/auth/login", null, "{\"correo\":\"\"}").build());
        assertThat(resp.statusCode()).isEqualTo(422);
    }

    /* ── 409 Conflict ── */

    @Test
    void duplicateEmailReturns409() throws Exception {
        HttpResponse<String> resp = send(post("/auth/registro", null, """
                {"nombreCompleto":"Dup","correo":"estudiante@capvedu.local","contrasena":"TestPass123!"}
                """).build());
        assertThat(resp.statusCode()).isEqualTo(409);
        assertThat(resp.body()).contains("\"code\":\"CORREO_YA_REGISTRADO\"");
    }

    @Test
    void overlappingAvailabilityReturns409() throws Exception {
        String start = Instant.now().plusSeconds(86400).toString();
        String end = Instant.now().plusSeconds(86400 + 3600).toString();
        String body = "{\"fechaInicio\":\"%s\",\"fechaFin\":\"%s\"}".formatted(start, end);

        send(post("/docentes/me/disponibilidades", teacherToken, body).build());
        HttpResponse<String> resp = send(post("/docentes/me/disponibilidades", teacherToken, body).build());
        assertThat(resp.statusCode()).isEqualTo(409);
        assertThat(resp.body()).contains("\"code\":\"");
    }

    /* ── Pagination pattern ── */

    @Test
    void paginatedEndpointsReturnMetadata() throws Exception {
        List<HttpRequest.Builder> endpoints = List.of(
                get("/estudiantes?page=1&pageSize=5", adminToken),
                get("/docentes?page=1&pageSize=5", adminToken)
        );
        for (var builder : endpoints) {
            HttpResponse<String> resp = send(builder.build());
            assertThat(resp.statusCode()).isEqualTo(200);
            String body = resp.body();
            assertThat(body).contains("\"page\":");
            assertThat(body).contains("\"pageSize\":");
            assertThat(body).contains("\"totalItems\":");
            assertThat(body).contains("\"totalPages\":");
        }
    }

    /* ── Session flow: 409 conflict on double-reserve ── */

    @Test
    void doubleReserveReturns409() throws Exception {
        String start = Instant.now().plusSeconds(86400).toString();
        String end = Instant.now().plusSeconds(86400 + 3600).toString();

        long availId = extractLong(ID, send(post("/docentes/me/disponibilidades", teacherToken, """
                {"fechaInicio":"%s","fechaFin":"%s"}
                """.formatted(start, end)).build()).body());

        send(post("/reservas", studentToken, "{\"disponibilidadId\":%d}".formatted(availId)).build());
        HttpResponse<String> dup = send(post("/reservas", studentToken,
                "{\"disponibilidadId\":%d}".formatted(availId)).build());
        assertThat(dup.statusCode()).isEqualTo(409);
        assertThat(dup.body()).contains("\"code\":\"");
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
