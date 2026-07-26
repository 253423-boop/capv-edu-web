package com.capvedu.im12;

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
import java.time.Instant;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;

class IM12ContractTest {
    private static final String SECRET = "secreto-de-prueba-con-mas-de-treinta-y-dos-caracteres";
    private static final Pattern ACCESS_TOKEN = Pattern.compile("\"accessToken\":\"([^\"]+)\"");
    private static final Pattern ROUTE = Pattern.compile("javalin\\.routes\\.(get|post|put|patch|delete)\\(api \\+ \"([^\"]+)\"");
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

    /* ── IM12-T01: No 501 responses ── */

    @Test
    void noEndpointReturns501() throws Exception {
        var endpoints = List.of(
            get("/health", null).build(),
            get("/health/live", null).build(),
            get("/health/ready", null).build(),
            get("/niveles", adminToken).build(),
            get("/materias", adminToken).build(),
            get("/reportes/dashboard?rol=administrador", adminToken).build(),
            get("/docentes", adminToken).build(),
            get("/estudiantes", adminToken).build(),
            get("/paquetes", adminToken).build(),
            get("/comprobantes", adminToken).build(),
            get("/datos-transferencia", adminToken).build(),
            get("/estudiantes/me/compra-actual", studentToken).build(),
            get("/estudiantes/me/comprobantes", studentToken).build(),
            get("/disponibilidades", adminToken).build(),
            get("/docentes/me/disponibilidades", teacherToken).build(),
            get("/reservas/me", studentToken).build(),
            get("/reservas", adminToken).build(),
            get("/sesiones/me", teacherToken).build(),
            get("/sesiones", adminToken).build(),
            get("/calificaciones/me", studentToken).build(),
            get("/calificaciones", adminToken).build(),
            get("/usuarios/me/historial", studentToken).build(),
            get("/docentes/me/clase-actual", teacherToken).build(),
            get("/reportes/operativos", adminToken).build(),
            get("/reportes/demanda-materia", adminToken).build(),
            get("/reportes/demanda-nivel", adminToken).build(),
            get("/reportes/horarios-solicitados", adminToken).build(),
            get("/reportes/sesiones-docente", adminToken).build(),
            get("/reportes/docentes-calificados", adminToken).build(),
            get("/reportes/paquetes-seleccionados", adminToken).build(),
            get("/reportes/comprobantes-estado", adminToken).build(),
            get("/reportes/reservas-estado", adminToken).build(),
            get("/reportes/sesiones-periodo", adminToken).build(),
            get("/estudiantes/me/dashboard", studentToken).build(),
            get("/docentes/me/dashboard", teacherToken).build(),
            get("/usuarios/me", adminToken).build()
        );
        for (var req : endpoints) {
            HttpResponse<String> resp = CLIENT.send(req, HttpResponse.BodyHandlers.ofString());
            assertThat(resp.statusCode())
                    .as("GET %s should not be 501, got %d".formatted(req.uri(), resp.statusCode()))
                    .isNotEqualTo(501);
        }
    }

    @Test
    void everyRegisteredEndpointHasSmokeVerification() throws Exception {
        List<RouteDef> registered = registeredRoutesFromSource();
        List<Smoke> smoke = smokeRequests();

        assertThat(smoke.stream().map(Smoke::route).toList())
                .containsExactlyElementsOf(registered);

        for (Smoke route : smoke) {
            HttpResponse<String> resp = send(route.request());
            assertThat(resp.statusCode())
                    .as("%s %s returned %d with body: %s".formatted(
                            route.method(), route.path(), resp.statusCode(), resp.body()))
                    .isNotEqualTo(501)
                    .isLessThan(500);
        }
    }

    @Test
    void noPostEndpointReturns501() throws Exception {
        HttpResponse<String> resp = send(post("/auth/recuperar", null, "{\"correo\":\"test@example.com\"}").build());
        assertThat(resp.statusCode()).isNotEqualTo(501);

        long pkgId = extractLong(ID, send(get("/paquetes?activos=true", adminToken).build()).body());
        resp = send(post("/estudiantes/me/compras", studentToken, "{\"paqueteId\":%d}".formatted(pkgId)).build());
        assertThat(resp.statusCode()).isNotEqualTo(501);
    }

    /* ── IM12-T01: PendingController is removed — RouteConfig has no fallback loop ── */

    @Test
    void pendingControllerIsRemoved() throws Exception {
        String source = java.nio.file.Files.readString(
                Path.of("src/main/java/com/capvedu/config/RouteConfig.java"));
        assertThat(source).doesNotContain("PendingController");
        assertThat(source).doesNotContain("ApiEndpointCatalog");
        assertThat(source).doesNotContain("isImplementedInIm");
    }

    /* ── IM12-T01: S3FileStorage selection ── */

    @Test
    void s3FileStorageCanBeInstantiated() {
        AppConfig s3Config = new AppConfig(
                "test", 0, "/api/v1",
                List.of("*"), false,
                SECRET, "capv-edu-test",
                Duration.ofMinutes(5), Duration.ofDays(1), 10,
                "", "", "",
                10, 2, 1_000,
                "s3", Path.of("uploads"), 5_242_880,
                "us-east-1", "receipts-bucket", "comprobantes/"
        );
        try (AppServices svc = AppServices.create(s3Config)) {
            assertThat(svc).isNotNull();
        }
    }

    /* ── IM12-T01: All endpoints pass even with invalid tokens (no 501) ── */

    @Test
    void invalidTokenDoesNotTrigger501() throws Exception {
        var endpoints = List.of(
            "/niveles", "/materias", "/docentes", "/estudiantes",
            "/paquetes", "/comprobantes", "/datos-transferencia",
            "/disponibilidades", "/reservas", "/sesiones",
            "/calificaciones", "/reportes/operativos"
        );
        for (String path : endpoints) {
            HttpResponse<String> resp = send(get(path, "token-invalido").build());
            assertThat(resp.statusCode())
                    .as("GET %s with invalid token got %d".formatted(path, resp.statusCode()))
                    .isNotEqualTo(501);
        }
    }

    private static List<Smoke> smokeRequests() throws Exception {
        String suffix = Long.toString(System.nanoTime());
        long levelToDelete = createLevel("Smoke delete " + suffix);
        long subjectId = createSubject("Smoke subject " + suffix);
        long teacherId = createTeacher("smoke.teacher." + suffix + "@capvedu.local");
        long packageId = createPackage("Smoke package " + suffix);
        long packageToDelete = createPackage("Smoke package delete " + suffix);
        String freshStudent = freshStudentToken("smoke.student." + suffix + "@capvedu.local");
        String receiptStudent = freshStudentToken("smoke.receipt." + suffix + "@capvedu.local");
        long receiptPackageId = createPackage("Smoke receipt package " + suffix);
        send(post("/estudiantes/me/compras", receiptStudent, "{\"paqueteId\":%d}".formatted(receiptPackageId)).build());
        long receiptId = extractLong(ID, send(multipartPost("/comprobantes", receiptStudent, "archivo", "comprobante.jpg", "image/jpeg", "fake-image-data")).body());
        long adminAvailabilityToDelete = createAvailability(adminToken, 2, 30);
        long teacherAvailabilityToDelete = createAvailability(teacherToken, null, 40);
        long reservationId = createReservation(createAvailability(teacherToken, null, 50));
        long legacySessionReservationId = createConfirmedReservation(60);
        long aliasSessionReservationId = createConfirmedReservation(70);

        List<Smoke> smoke = new ArrayList<>();
        smoke.add(new Smoke("GET", "/health", get("/health", null).build()));
        smoke.add(new Smoke("GET", "/health/live", get("/health/live", null).build()));
        smoke.add(new Smoke("GET", "/health/ready", get("/health/ready", null).build()));
        smoke.add(new Smoke("POST", "/auth/login", post("/auth/login", null, "{\"correo\":\"admin@capvedu.local\",\"contrasena\":\"DemoAdmin123!\"}").build()));
        smoke.add(new Smoke("POST", "/auth/registro", post("/auth/registro", null, "{\"nombreCompleto\":\"Smoke Student %s\",\"correo\":\"smoke.register.%s@capvedu.local\",\"contrasena\":\"DemoStudent123!\"}".formatted(suffix, suffix)).build()));
        smoke.add(new Smoke("POST", "/auth/recuperar-contrasena", post("/auth/recuperar-contrasena", null, "{\"correo\":\"admin@capvedu.local\"}").build()));
        smoke.add(new Smoke("POST", "/auth/recuperar", post("/auth/recuperar", null, "{\"correo\":\"admin@capvedu.local\"}").build()));
        smoke.add(new Smoke("POST", "/auth/refresh", post("/auth/refresh", null, "{\"refreshToken\":\"invalid-refresh-token\"}").build()));
        smoke.add(new Smoke("POST", "/auth/logout", post("/auth/logout", adminToken, "{}").build()));
        smoke.add(new Smoke("GET", "/usuarios/me", get("/usuarios/me", adminToken).build()));
        smoke.add(new Smoke("PATCH", "/usuarios/me", patch("/usuarios/me", adminToken, "{\"nombreCompleto\":\"Admin Smoke\"}").build()));
        smoke.add(new Smoke("GET", "/niveles", get("/niveles", adminToken).build()));
        smoke.add(new Smoke("POST", "/niveles", post("/niveles", adminToken, "{\"nombre\":\"Smoke level %s\",\"descripcion\":\"Smoke\"}".formatted(suffix)).build()));
        smoke.add(new Smoke("DELETE", "/niveles/{id}", delete("/niveles/" + levelToDelete, adminToken).build()));
        smoke.add(new Smoke("GET", "/materias", get("/materias", adminToken).build()));
        smoke.add(new Smoke("POST", "/materias", post("/materias", adminToken, "{\"nombre\":\"Smoke materia %s\",\"descripcion\":\"Smoke\",\"nivelIds\":[1]}".formatted(suffix)).build()));
        smoke.add(new Smoke("PUT", "/materias/{id}/niveles", put("/materias/" + subjectId + "/niveles", adminToken, "{\"nivelIds\":[1]}").build()));
        smoke.add(new Smoke("DELETE", "/materias/{id}", delete("/materias/" + subjectId, adminToken).build()));
        smoke.add(new Smoke("GET", "/reportes/dashboard", get("/reportes/dashboard", adminToken).build()));
        smoke.add(new Smoke("GET", "/estudiantes", get("/estudiantes", adminToken).build()));
        smoke.add(new Smoke("GET", "/estudiantes/{id}", get("/estudiantes/3", adminToken).build()));
        smoke.add(new Smoke("PATCH", "/estudiantes/{id}", patch("/estudiantes/3", adminToken, "{\"nombreCompleto\":\"Smoke Student Updated\"}").build()));
        smoke.add(new Smoke("GET", "/docentes", get("/docentes", adminToken).build()));
        smoke.add(new Smoke("POST", "/docentes", post("/docentes", adminToken, "{\"nombreCompleto\":\"Smoke Teacher %s\",\"correo\":\"smoke.teacher.new.%s@capvedu.local\",\"contrasena\":\"Docente123!\",\"asignaciones\":[{\"materiaId\":1,\"nivelId\":1}]}".formatted(suffix, suffix)).build()));
        smoke.add(new Smoke("GET", "/docentes/{id}", get("/docentes/" + teacherId, adminToken).build()));
        smoke.add(new Smoke("PATCH", "/docentes/{id}", patch("/docentes/" + teacherId, adminToken, "{\"nombreCompleto\":\"Smoke Teacher Updated\",\"asignaciones\":[{\"materiaId\":1,\"nivelId\":1}]}").build()));
        smoke.add(new Smoke("PATCH", "/usuarios/{id}/estado", patch("/usuarios/" + teacherId + "/estado", adminToken, "{\"estado\":\"activo\"}").build()));
        smoke.add(new Smoke("DELETE", "/usuarios/{id}", delete("/usuarios/" + teacherId, adminToken).build()));
        smoke.add(new Smoke("GET", "/paquetes", get("/paquetes", adminToken).build()));
        smoke.add(new Smoke("POST", "/paquetes", post("/paquetes", adminToken, "{\"nombre\":\"Smoke post package %s\",\"descripcion\":\"Smoke\",\"precio\":100.0,\"sesiones\":2,\"duracionDias\":15}".formatted(suffix)).build()));
        smoke.add(new Smoke("PATCH", "/paquetes/{id}", patch("/paquetes/" + packageId, adminToken, "{\"nombre\":\"Smoke package updated %s\",\"precio\":150.0}".formatted(suffix)).build()));
        smoke.add(new Smoke("PATCH", "/paquetes/{id}/estado", patch("/paquetes/" + packageId + "/estado", adminToken, "{\"activo\":true}").build()));
        smoke.add(new Smoke("DELETE", "/paquetes/{id}", delete("/paquetes/" + packageToDelete, adminToken).build()));
        smoke.add(new Smoke("POST", "/paquetes/{id}/seleccion", post("/paquetes/" + packageId + "/seleccion", freshStudent, "{}").build()));
        smoke.add(new Smoke("GET", "/estudiantes/me/compra-actual", get("/estudiantes/me/compra-actual", freshStudent).build()));
        smoke.add(new Smoke("GET", "/estudiantes/me/compras", get("/estudiantes/me/compras", freshStudent).build()));
        smoke.add(new Smoke("GET", "/datos-transferencia", get("/datos-transferencia", adminToken).build()));
        smoke.add(new Smoke("PUT", "/datos-transferencia", put("/datos-transferencia", adminToken, "{\"banco\":\"Banco Smoke\",\"titular\":\"CAPV EDU\",\"cuenta\":\"123456789012345678\",\"clabe\":\"123456789012345678\"}").build()));
        smoke.add(new Smoke("POST", "/comprobantes", multipartPost("/comprobantes", receiptStudent, "archivo", "comprobante2.jpg", "image/jpeg", "fake-image-data-2")));
        smoke.add(new Smoke("GET", "/comprobantes", get("/comprobantes", adminToken).build()));
        smoke.add(new Smoke("GET", "/comprobantes/{id}", get("/comprobantes/" + receiptId, adminToken).build()));
        smoke.add(new Smoke("GET", "/comprobantes/{id}/archivo", get("/comprobantes/" + receiptId + "/archivo", adminToken).build()));
        smoke.add(new Smoke("PATCH", "/comprobantes/{id}/revision", patch("/comprobantes/" + receiptId + "/revision", adminToken, "{\"estado\":\"aprobado\"}").build()));
        smoke.add(new Smoke("GET", "/disponibilidades", get("/disponibilidades", adminToken).build()));
        smoke.add(new Smoke("POST", "/disponibilidades", post("/disponibilidades", adminToken, availabilityBody(2, 80)).build()));
        smoke.add(new Smoke("DELETE", "/disponibilidades/{id}", delete("/disponibilidades/" + adminAvailabilityToDelete, adminToken).build()));
        smoke.add(new Smoke("GET", "/docentes/me/disponibilidades", get("/docentes/me/disponibilidades", teacherToken).build()));
        smoke.add(new Smoke("POST", "/docentes/me/disponibilidades", post("/docentes/me/disponibilidades", teacherToken, availabilityBody(null, 90)).build()));
        smoke.add(new Smoke("DELETE", "/docentes/me/disponibilidades/{id}", delete("/docentes/me/disponibilidades/" + teacherAvailabilityToDelete, teacherToken).build()));
        smoke.add(new Smoke("GET", "/clases", get("/clases", adminToken).build()));
        smoke.add(new Smoke("GET", "/clases/me", get("/clases/me", studentToken).build()));
        smoke.add(new Smoke("POST", "/clases", post("/clases", studentToken, "{\"disponibilidadId\":%d}".formatted(createAvailability(teacherToken, null, 95))).build()));
        smoke.add(new Smoke("GET", "/clases/{id}", get("/clases/" + reservationId, adminToken).build()));
        smoke.add(new Smoke("PATCH", "/clases/{id}/estado", patch("/clases/" + reservationId + "/estado", teacherToken, "{\"estado\":\"confirmada\",\"urlSesion\":\"https://meet.google.com/im12-demo\"}").build()));
        smoke.add(new Smoke("GET", "/reservas", get("/reservas", adminToken).build()));
        smoke.add(new Smoke("GET", "/reservas/me", get("/reservas/me", studentToken).build()));
        smoke.add(new Smoke("POST", "/reservas", post("/reservas", studentToken, "{\"disponibilidadId\":%d}".formatted(createAvailability(teacherToken, null, 100))).build()));
        smoke.add(new Smoke("GET", "/reservas/{id}", get("/reservas/" + reservationId, adminToken).build()));
        smoke.add(new Smoke("PATCH", "/reservas/{id}/estado", patch("/reservas/" + reservationId + "/estado", teacherToken, "{\"estado\":\"confirmada\",\"urlSesion\":\"https://meet.google.com/im12-demo\"}").build()));
        smoke.add(new Smoke("GET", "/sesiones", get("/sesiones", adminToken).build()));
        smoke.add(new Smoke("POST", "/clases/{id}/iniciar", post("/clases/" + legacySessionReservationId + "/iniciar", teacherToken, "{}").build()));
        smoke.add(new Smoke("POST", "/clases/{id}/finalizar", post("/clases/" + legacySessionReservationId + "/finalizar", teacherToken, "{}").build()));
        smoke.add(new Smoke("GET", "/sesiones/me", get("/sesiones/me", teacherToken).build()));
        smoke.add(new Smoke("POST", "/sesiones/{id}/iniciar", post("/sesiones/" + legacySessionReservationId + "/iniciar", teacherToken, "{}").build()));
        smoke.add(new Smoke("POST", "/sesiones/{id}/finalizar", post("/sesiones/" + legacySessionReservationId + "/finalizar", teacherToken, "{}").build()));
        smoke.add(new Smoke("GET", "/calificaciones", get("/calificaciones", adminToken).build()));
        smoke.add(new Smoke("GET", "/calificaciones/me", get("/calificaciones/me", studentToken).build()));
        smoke.add(new Smoke("POST", "/calificaciones", post("/calificaciones", studentToken, "{\"claseId\":99999,\"estrellas\":5,\"comentario\":\"Smoke\"}").build()));
        smoke.add(new Smoke("GET", "/reportes/operativos", get("/reportes/operativos", adminToken).build()));
        smoke.add(new Smoke("GET", "/reportes/demanda-materia", get("/reportes/demanda-materia", adminToken).build()));
        smoke.add(new Smoke("GET", "/reportes/demanda-nivel", get("/reportes/demanda-nivel", adminToken).build()));
        smoke.add(new Smoke("GET", "/reportes/horarios-solicitados", get("/reportes/horarios-solicitados", adminToken).build()));
        smoke.add(new Smoke("GET", "/reportes/sesiones-docente", get("/reportes/sesiones-docente", adminToken).build()));
        smoke.add(new Smoke("GET", "/reportes/docentes-calificados", get("/reportes/docentes-calificados", adminToken).build()));
        smoke.add(new Smoke("GET", "/reportes/paquetes-seleccionados", get("/reportes/paquetes-seleccionados", adminToken).build()));
        smoke.add(new Smoke("GET", "/reportes/comprobantes-estado", get("/reportes/comprobantes-estado", adminToken).build()));
        smoke.add(new Smoke("GET", "/reportes/reservas-estado", get("/reportes/reservas-estado", adminToken).build()));
        smoke.add(new Smoke("GET", "/reportes/clases-estado", get("/reportes/clases-estado", adminToken).build()));
        smoke.add(new Smoke("GET", "/reportes/sesiones-periodo", get("/reportes/sesiones-periodo", adminToken).build()));
        smoke.add(new Smoke("GET", "/docentes/me/clase-actual", get("/docentes/me/clase-actual", teacherToken).build()));
        smoke.add(new Smoke("POST", "/sesiones/reserva/{reservationId}/iniciar", post("/sesiones/reserva/" + aliasSessionReservationId + "/iniciar", teacherToken, "{}").build()));
        smoke.add(new Smoke("POST", "/sesiones/reserva/{reservationId}/finalizar", post("/sesiones/reserva/" + aliasSessionReservationId + "/finalizar", teacherToken, "{}").build()));
        smoke.add(new Smoke("GET", "/estudiantes/me/comprobantes", get("/estudiantes/me/comprobantes", receiptStudent).build()));
        smoke.add(new Smoke("POST", "/estudiantes/me/comprobantes", multipartPost("/estudiantes/me/comprobantes", receiptStudent, "archivo", "comprobante3.jpg", "image/jpeg", "fake-image-data-3")));
        smoke.add(new Smoke("POST", "/estudiantes/me/compras", post("/estudiantes/me/compras", freshStudentToken("smoke.purchase." + suffix + "@capvedu.local"), "{\"paqueteId\":%d}".formatted(packageId)).build()));
        smoke.add(new Smoke("GET", "/estudiantes/me/dashboard", get("/estudiantes/me/dashboard", studentToken).build()));
        smoke.add(new Smoke("GET", "/usuarios/me/historial", get("/usuarios/me/historial", studentToken).build()));
        smoke.add(new Smoke("GET", "/docentes/me/dashboard", get("/docentes/me/dashboard", teacherToken).build()));
        return smoke;
    }

    private static List<RouteDef> registeredRoutesFromSource() throws Exception {
        String source = java.nio.file.Files.readString(Path.of("src/main/java/com/capvedu/config/RouteConfig.java"));
        var matcher = ROUTE.matcher(source);
        List<RouteDef> routes = new ArrayList<>();
        while (matcher.find()) {
            routes.add(new RouteDef(matcher.group(1).toUpperCase(), matcher.group(2)));
        }
        return routes;
    }

    /* ── helpers ── */

    private static HttpRequest.Builder send(HttpRequest.Builder builder) {
        return builder;
    }

    private static HttpResponse<String> login(String email, String password) throws Exception {
        return send(HttpRequest.newBuilder(URI.create(baseUrl + "/auth/login"))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString("""
                        {"correo":"%s","contrasena":"%s"}
                        """.formatted(email, password)))
                .build());
    }

    private static HttpRequest.Builder get(String path, String userToken) {
        var builder = HttpRequest.newBuilder(URI.create(baseUrl + path)).GET();
        if (userToken != null) {
            builder.header("Authorization", "Bearer " + userToken);
        }
        return builder;
    }

    private static HttpResponse<String> send(HttpRequest request) throws Exception {
        return CLIENT.send(request, HttpResponse.BodyHandlers.ofString());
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

    private static HttpRequest.Builder put(String path, String accessToken, String body) {
        var builder = HttpRequest.newBuilder(URI.create(baseUrl + path))
                .header("Content-Type", "application/json");
        if (accessToken != null) {
            builder.header("Authorization", "Bearer " + accessToken);
        }
        builder.PUT(HttpRequest.BodyPublishers.ofString(body));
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

    private static HttpRequest.Builder delete(String path, String accessToken) {
        var builder = HttpRequest.newBuilder(URI.create(baseUrl + path));
        if (accessToken != null) {
            builder.header("Authorization", "Bearer " + accessToken);
        }
        builder.DELETE();
        return builder;
    }

    private static HttpRequest multipartPost(String path, String accessToken, String field, String filename, String contentType, String content) {
        String boundary = "----SmokeBoundary" + System.nanoTime();
        String body = "--" + boundary + "\r\n"
                + "Content-Disposition: form-data; name=\"" + field + "\"; filename=\"" + filename + "\"\r\n"
                + "Content-Type: " + contentType + "\r\n\r\n"
                + content + "\r\n"
                + "--" + boundary + "--\r\n";
        return HttpRequest.newBuilder(URI.create(baseUrl + path))
                .header("Authorization", "Bearer " + accessToken)
                .header("Content-Type", "multipart/form-data; boundary=" + boundary)
                .POST(HttpRequest.BodyPublishers.ofString(body))
                .build();
    }

    private static long createLevel(String name) throws Exception {
        HttpResponse<String> response = send(post("/niveles", adminToken, "{\"nombre\":\"%s\"}".formatted(name)).build());
        assertThat(response.statusCode()).as(response.body()).isEqualTo(201);
        return extractLong(ID, response.body());
    }

    private static long createSubject(String name) throws Exception {
        HttpResponse<String> response = send(post("/materias", adminToken, "{\"nombre\":\"%s\",\"nivelIds\":[1]}".formatted(name)).build());
        assertThat(response.statusCode()).as(response.body()).isEqualTo(201);
        return extractLong(ID, response.body());
    }

    private static long createTeacher(String email) throws Exception {
        HttpResponse<String> response = send(post("/docentes", adminToken, "{\"nombreCompleto\":\"Smoke Teacher\",\"correo\":\"%s\",\"contrasena\":\"Docente123!\",\"asignaciones\":[{\"materiaId\":1,\"nivelId\":1}]}".formatted(email)).build());
        assertThat(response.statusCode()).as(response.body()).isEqualTo(201);
        return extractLong(ID, response.body());
    }

    private static long createPackage(String name) throws Exception {
        HttpResponse<String> response = send(post("/paquetes", adminToken, "{\"nombre\":\"%s\",\"descripcion\":\"Smoke\",\"precio\":100.0,\"sesiones\":2,\"duracionDias\":15}".formatted(name)).build());
        assertThat(response.statusCode()).as(response.body()).isEqualTo(201);
        return extractLong(ID, response.body());
    }

    private static String freshStudentToken(String email) throws Exception {
        HttpResponse<String> registered = send(post("/auth/registro", null, "{\"nombreCompleto\":\"Smoke Student\",\"correo\":\"%s\",\"contrasena\":\"DemoStudent123!\"}".formatted(email)).build());
        assertThat(registered.statusCode()).as(registered.body()).isEqualTo(201);
        return extract(ACCESS_TOKEN, login(email, "DemoStudent123!").body());
    }

    private static long createAvailability(String token, Integer teacherId, int daysAhead) throws Exception {
        String path = teacherId == null ? "/docentes/me/disponibilidades" : "/disponibilidades";
        HttpResponse<String> response = send(post(path, token, availabilityBody(teacherId, daysAhead)).build());
        assertThat(response.statusCode()).as(response.body()).isEqualTo(201);
        return extractLong(ID, response.body());
    }

    private static String availabilityBody(Integer teacherId, int daysAhead) {
        String start = Instant.now().plusSeconds(daysAhead * 86_400L).toString();
        String end = Instant.now().plusSeconds(daysAhead * 86_400L + 3_600L).toString();
        if (teacherId == null) {
            return "{\"fechaInicio\":\"%s\",\"fechaFin\":\"%s\"}".formatted(start, end);
        }
        return "{\"fechaInicio\":\"%s\",\"fechaFin\":\"%s\",\"docenteId\":%d}".formatted(start, end, teacherId);
    }

    private static long createReservation(long availabilityId) throws Exception {
        HttpResponse<String> response = send(post("/reservas", studentToken, "{\"disponibilidadId\":%d}".formatted(availabilityId)).build());
        assertThat(response.statusCode()).as(response.body()).isEqualTo(201);
        return extractLong(ID, response.body());
    }

    private static long createConfirmedReservation(int daysAhead) throws Exception {
        long reservationId = createReservation(createAvailability(teacherToken, null, daysAhead));
        HttpResponse<String> confirmed = send(patch("/reservas/" + reservationId + "/estado", teacherToken, "{\"estado\":\"confirmada\",\"urlSesion\":\"https://meet.google.com/im12-demo\"}").build());
        assertThat(confirmed.statusCode()).as(confirmed.body()).isEqualTo(200);
        return reservationId;
    }

    private static String extract(Pattern pattern, String body) {
        var matcher = pattern.matcher(body);
        assertThat(matcher.find()).as("valor presente en respuesta").isTrue();
        return matcher.group(1);
    }

    private static long extractLong(Pattern pattern, String body) {
        return Long.parseLong(extract(pattern, body));
    }

    private record RouteDef(String method, String path) {}

    private record Smoke(String method, String path, HttpRequest request) {
        RouteDef route() {
            return new RouteDef(method, path);
        }
    }
}
