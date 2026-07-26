package com.capvedu.im04;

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

class IM04UserManagementTest {
    private static final String SECRET = "secreto-de-prueba-con-mas-de-treinta-y-dos-caracteres";
    private static final Pattern ACCESS_TOKEN = Pattern.compile("\"accessToken\":\"([^\"]+)\"");
    private static final Pattern ID = Pattern.compile("\"id\":(\\d+)");
    private static final HttpClient CLIENT = HttpClient.newHttpClient();

    private static AppServices services;
    private static Javalin app;
    private static String baseUrl;
    private static String adminToken;
    private static String studentToken;

    @BeforeAll
    static void startApi() throws Exception {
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
        adminToken = extract(ACCESS_TOKEN, login("admin@capvedu.local", "DemoAdmin123!").body());
        studentToken = extract(ACCESS_TOKEN, login("estudiante@capvedu.local", "DemoEstudiante123!").body());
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
    void listStudentsReturnsPaginatedResultsForAdmin() throws Exception {
        HttpResponse<String> response = send(get("/estudiantes?page=1&pageSize=10", adminToken).build());

        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(response.body()).contains(
                "\"code\":\"ESTUDIANTES_LISTADOS\"",
                "\"items\":",
                "\"totalItems\":",
                "\"totalPages\":"
        );
        assertThat(response.body()).contains("Elena Estudiante", "\"paqueteActivo\"", "\"sesionesDisponibles\"", "\"sesionesTotales\"");
    }

    @Test
    void listStudentsRequiresAdminRole() throws Exception {
        HttpResponse<String> response = send(get("/estudiantes", studentToken).build());

        assertThat(response.statusCode()).isEqualTo(403);
        assertThat(response.body()).contains("\"code\":\"ACCESO_DENEGADO\"");
    }

    @Test
    void findStudentByIdReturnsStudentForAdmin() throws Exception {
        // The demo student Elena is user 3 (admin=1, docente=2, estudiante=3)
        HttpResponse<String> response = send(get("/estudiantes/3", adminToken).build());

        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(response.body()).contains(
                "\"code\":\"ESTUDIANTE_OBTENIDO\"",
                "Elena Estudiante",
                "estudiante@capvedu.local"
        );
    }

    @Test
    void findStudentByIdReturns404ForNonExistent() throws Exception {
        HttpResponse<String> response = send(get("/estudiantes/99999", adminToken).build());

        assertThat(response.statusCode()).isEqualTo(404);
        assertThat(response.body()).contains("\"code\":\"RECURSO_NO_ENCONTRADO\"");
    }

    @Test
    void createTeacherCreatesUserAndProfileWithAssignments() throws Exception {
        String email = "nuevo.docente." + UUID.randomUUID() + "@capvedu.local";
        HttpResponse<String> response = send(post("/docentes", adminToken, """
                {"nombreCompleto":"Nuevo Docente","correo":"%s","contrasena":"Docente123!","asignaciones":[{"materiaId":1,"nivelId":1},{"materiaId":4,"nivelId":3}]}
                """.formatted(email)).build());

        assertThat(response.statusCode()).isEqualTo(201);
        assertThat(response.body()).contains(
                "\"code\":\"DOCENTE_CREADO\"",
                "Nuevo Docente",
                email,
                "Matematicas",
                "Primaria",
                "Ingles",
                "Preparatoria"
        );
        assertThat(login(email, "Docente123!").statusCode()).isEqualTo(200);
    }

    @Test
    void createTeacherRejectsDuplicateEmail() throws Exception {
        HttpResponse<String> response = send(post("/docentes", adminToken, """
                {"nombreCompleto":"Duplicado","correo":"admin@capvedu.local","contrasena":"Docente123!","asignaciones":[{"materiaId":1,"nivelId":1}]}
                """).build());

        assertThat(response.statusCode()).isEqualTo(409);
        assertThat(response.body()).contains("\"code\":\"CORREO_YA_REGISTRADO\"");
    }

    @Test
    void createTeacherValidatesRequiredFields() throws Exception {
        HttpResponse<String> emptyName = send(post("/docentes", adminToken, """
                {"nombreCompleto":"","correo":"invalido","contrasena":"Docente123!","asignaciones":[]}
                """).build());

        assertThat(emptyName.statusCode()).isEqualTo(422);
        assertThat(emptyName.body()).contains("\"code\":\"VALIDACION_FALLIDA\"");
    }

    @Test
    void listTeachersReturnsAllTeachersWithAssignments() throws Exception {
        HttpResponse<String> response = send(get("/docentes?page=1&pageSize=10", adminToken).build());

        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(response.body()).contains(
                "\"code\":\"DOCENTES_LISTADOS\"",
                "Mario Docente"
        );
    }

    @Test
    void findTeacherByIdReturnsDetailForExistingTeacher() throws Exception {
        String email = "teacher.detail." + UUID.randomUUID() + "@capvedu.local";
        long teacherId = extractLong(ID, send(post("/docentes", adminToken, """
                {"nombreCompleto":"Detail Teacher","correo":"%s","contrasena":"Docente123!","asignaciones":[{"materiaId":2,"nivelId":2}]}
                """.formatted(email)).build()).body());

        HttpResponse<String> detail = send(get("/docentes/" + teacherId, adminToken).build());

        assertThat(detail.statusCode()).isEqualTo(200);
        assertThat(detail.body()).contains(
                "\"code\":\"DOCENTE_OBTENIDO\"",
                "Detail Teacher",
                "\"materiaNombre\":\"Fisica\"",
                "\"nivelNombre\":\"Secundaria\""
        );
    }

    @Test
    void findTeacherByIdReturns404() throws Exception {
        HttpResponse<String> response = send(get("/docentes/99999", adminToken).build());

        assertThat(response.statusCode()).isEqualTo(404);
        assertThat(response.body()).contains("\"code\":\"RECURSO_NO_ENCONTRADO\"");
    }

    @Test
    void updateTeacherChangesProfileAndAssignments() throws Exception {
        String email = "update.teacher." + UUID.randomUUID() + "@capvedu.local";
        long teacherId = extractLong(ID, send(post("/docentes", adminToken, """
                {"nombreCompleto":"Original Name","correo":"%s","contrasena":"Docente123!","asignaciones":[{"materiaId":1,"nivelId":1}]}
                """.formatted(email)).build()).body());

        HttpResponse<String> updated = send(patch("/docentes/" + teacherId, adminToken, """
                {"nombreCompleto":"Updated Name","asignaciones":[{"materiaId":3,"nivelId":4}]}
                """).build());

        assertThat(updated.statusCode()).isEqualTo(200);
        assertThat(updated.body()).contains(
                "\"code\":\"DOCENTE_ACTUALIZADO\"",
                "Updated Name",
                "\"materiaNombre\":\"Quimica\"",
                "\"nivelNombre\":\"Universidad\""
        );
        assertThat(updated.body()).doesNotContain("Original Name", "Matematicas");
    }

    @Test
    void updateTeacherValidatesNameMinLength() throws Exception {
        String email = "valid.update." + UUID.randomUUID() + "@capvedu.local";
        long teacherId = extractLong(ID, send(post("/docentes", adminToken, """
                {"nombreCompleto":"Valid Teacher","correo":"%s","contrasena":"Docente123!","asignaciones":[{"materiaId":1,"nivelId":1}]}
                """.formatted(email)).build()).body());

        HttpResponse<String> response = send(patch("/docentes/" + teacherId, adminToken, """
                {"nombreCompleto":"Ab"}
                """).build());

        assertThat(response.statusCode()).isEqualTo(422);
    }

    @Test
    void teacherOperationsRequireAdminRole() throws Exception {
        HttpResponse<String> create = send(post("/docentes", studentToken, """
                {"nombreCompleto":"Hacker","correo":"hacker@test.com","contrasena":"Docente123!","asignaciones":[{"materiaId":1,"nivelId":1}]}
                """).build());
        HttpResponse<String> patch = send(patch("/docentes/1", studentToken, """
                {"nombreCompleto":"Hacker"}
                """).build());
        HttpResponse<String> find = send(get("/docentes/1", studentToken).build());

        assertThat(create.statusCode()).isEqualTo(403);
        assertThat(patch.statusCode()).isEqualTo(403);
        // GET /docentes is allowed for ESTUDIANTE per contract
        assertThat(find.statusCode()).isEqualTo(200);
    }

    @Test
    void updateUserStatusActivatesAndDeactivates() throws Exception {
        String email = "status.test." + UUID.randomUUID() + "@capvedu.local";
        long teacherId = extractLong(ID, send(post("/docentes", adminToken, """
                {"nombreCompleto":"Status Test","correo":"%s","contrasena":"Docente123!","asignaciones":[{"materiaId":1,"nivelId":1}]}
                """.formatted(email)).build()).body());

        // Find the user ID by email - the demo users are 1,2,3; new teachers get incrementing IDs
        // Login to get the user id
        send(post("/docentes", adminToken, """
                {"nombreCompleto":"Status User","correo":"%s","contrasena":"Docente123!","asignaciones":[{"materiaId":1,"nivelId":1}]}
                """.formatted("status.user." + UUID.randomUUID() + "@capvedu.local")).build());

        HttpResponse<String> deactivate = send(patch("/usuarios/4/estado", adminToken, """
                {"estado":"inactivo"}
                """).build());

        assertThat(deactivate.statusCode()).isEqualTo(200);
        assertThat(deactivate.body()).contains("\"code\":\"ESTADO_ACTUALIZADO\"", "\"estado\":\"inactivo\"");

        HttpResponse<String> reactivate = send(patch("/usuarios/4/estado", adminToken, """
                {"estado":"activo"}
                """).build());

        assertThat(reactivate.statusCode()).isEqualTo(200);
        assertThat(reactivate.body()).contains("\"estado\":\"activo\"");
    }

    @Test
    void updateUserStatusRejectsInvalidState() throws Exception {
        HttpResponse<String> response = send(patch("/usuarios/1/estado", adminToken, """
                {"estado":"unknown"}
                """).build());

        assertThat(response.statusCode()).isEqualTo(422);
        assertThat(response.body()).contains("\"code\":\"VALIDACION_FALLIDA\"");
    }

    @Test
    void softDeleteUserBlocksLogin() throws Exception {
        String email = "delete.test." + UUID.randomUUID() + "@capvedu.local";
        HttpResponse<String> create = send(post("/docentes", adminToken, """
                {"nombreCompleto":"Delete Me","correo":"%s","contrasena":"Docente123!","asignaciones":[{"materiaId":1,"nivelId":1}]}
                """.formatted(email)).build());
        String tempPwd = "Docente123!";

        HttpResponse<String> beforeDelete = login(email, tempPwd);
        assertThat(beforeDelete.statusCode()).isEqualTo(200);
        String userAccessToken = extract(ACCESS_TOKEN, beforeDelete.body());

        Pattern userIdPattern = Pattern.compile("\"id\":(\\d+),\"nombreCompleto\"");
        long userId = extractLong(userIdPattern, send(get("/usuarios/me", userAccessToken).build()).body());

        HttpResponse<String> delete = send(delete("/usuarios/" + userId, adminToken).build());
        assertThat(delete.statusCode()).isEqualTo(204);

        HttpResponse<String> afterDelete = login(email, tempPwd);
        assertThat(afterDelete.statusCode()).isEqualTo(403);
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
