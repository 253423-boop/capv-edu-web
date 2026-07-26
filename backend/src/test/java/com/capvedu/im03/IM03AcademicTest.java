package com.capvedu.im03;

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

class IM03AcademicTest {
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
    void listsCatalogsAndDashboardForAuthorizedUsers() throws Exception {
        HttpResponse<String> levels = send(get("/niveles", studentToken).build());
        HttpResponse<String> subjects = send(get("/materias", studentToken).build());
        HttpResponse<String> dashboard = send(get("/reportes/dashboard", studentToken).build());

        assertThat(levels.statusCode()).isEqualTo(200);
        assertThat(levels.body()).contains("\"code\":\"NIVELES_LISTADOS\"", "Primaria", "Secundaria");
        assertThat(subjects.statusCode()).isEqualTo(200);
        assertThat(subjects.body()).contains("\"code\":\"MATERIAS_LISTADAS\"", "Matematicas");
        assertThat(dashboard.statusCode()).isEqualTo(200);
        assertThat(dashboard.body()).contains(
                "\"code\":\"DASHBOARD_OBTENIDO\"",
                "\"estudiantes\":",
                "\"docentes\":",
                "\"niveles\":",
                "\"materias\":"
        );
    }

    @Test
    void writeCatalogOperationsRequireAdminRole() throws Exception {
        HttpResponse<String> response = send(post("/niveles", studentToken, """
                {"nombre":"Sin permiso"}
                """).build());

        assertThat(response.statusCode()).isEqualTo(403);
        assertThat(response.body()).contains("\"code\":\"ACCESO_DENEGADO\"");
    }

    @Test
    void createsLevelAndRejectsDuplicateNormalizedName() throws Exception {
        String name = "Arte " + UUID.randomUUID();
        HttpResponse<String> created = send(post("/niveles", adminToken, """
                {"nombre":"%s","descripcion":"Talleres artisticos"}
                """.formatted(name)).build());
        HttpResponse<String> duplicate = send(post("/niveles", adminToken, """
                {"nombre":" %s ","descripcion":"Duplicado"}
                """.formatted(name.toUpperCase())).build());

        assertThat(created.statusCode()).isEqualTo(201);
        assertThat(created.body()).contains("\"code\":\"NIVEL_CREADO\"", name);
        assertThat(duplicate.statusCode()).isEqualTo(409);
        assertThat(duplicate.body()).contains("\"code\":\"NOMBRE_DUPLICADO\"");
    }

    @Test
    void createsSubjectWithLevelsAndReplacesAssociationsTransactionally() throws Exception {
        long levelA = createLevel("Nivel A ");
        long levelB = createLevel("Nivel B ");
        String subjectName = "Robotica " + UUID.randomUUID();

        HttpResponse<String> createdSubject = send(post("/materias", adminToken, """
                {"nombre":"%s","descripcion":"Proyecto STEM","nivelIds":[%d]}
                """.formatted(subjectName, levelA)).build());
        long subjectId = extractLong(ID, createdSubject.body());
        HttpResponse<String> replaced = send(put("/materias/" + subjectId + "/niveles", adminToken, """
                {"nivelIds":[%d]}
                """.formatted(levelB)).build());
        HttpResponse<String> invalidReplace = send(put("/materias/" + subjectId + "/niveles", adminToken, """
                {"nivelIds":[999999]}
                """).build());

        assertThat(createdSubject.statusCode()).isEqualTo(201);
        assertThat(createdSubject.body()).contains("\"code\":\"MATERIA_CREADA\"", subjectName);
        assertThat(replaced.statusCode()).isEqualTo(200);
        assertThat(replaced.body()).contains("\"code\":\"MATERIA_NIVELES_ACTUALIZADOS\"", "Nivel B");
        assertThat(replaced.body()).doesNotContain("Nivel A");
        assertThat(invalidReplace.statusCode()).isEqualTo(422);
        assertThat(invalidReplace.body()).contains("\"nivelIds\":\"Contiene niveles inexistentes\"");
    }

    @Test
    void assignsExistingSubjectToAnAdditionalLevel() throws Exception {
        long firstLevel = createLevel("Primer nivel ");
        long additionalLevel = createLevel("Nivel adicional ");
        String subjectName = "Programacion " + UUID.randomUUID();

        send(post("/materias", adminToken, """
                {"nombre":"%s","nivelIds":[%d]}
                """.formatted(subjectName, firstLevel)).build());
        HttpResponse<String> assigned = send(post("/materias", adminToken, """
                {"nombre":" %s ","nivelIds":[%d]}
                """.formatted(subjectName.toUpperCase(), additionalLevel)).build());

        assertThat(assigned.statusCode()).isEqualTo(201);
        assertThat(assigned.body()).contains(subjectName, "Primer nivel", "Nivel adicional");
    }

    @Test
    void levelWithSubjectsCanBeSoftDeletedWithoutDeletingTheSubject() throws Exception {
        long levelId = createLevel("Uso " + UUID.randomUUID());
        String remainingLevelName = "Vigente " + UUID.randomUUID();
        long remainingLevelId = createLevel(remainingLevelName);
        long subjectId = extractLong(ID, send(post("/materias", adminToken, """
                {"nombre":"Materia uso %s","nivelIds":[%d,%d]}
                """.formatted(UUID.randomUUID(), levelId, remainingLevelId)).build()).body());

        HttpResponse<String> levelDelete = send(delete("/niveles/" + levelId, adminToken).build());
        HttpResponse<String> subjects = send(get("/materias", adminToken).build());
        HttpResponse<String> subjectDelete = send(delete("/materias/" + subjectId, adminToken).build());

        assertThat(levelDelete.statusCode()).isEqualTo(204);
        assertThat(subjects.body()).contains(remainingLevelName);
        assertThat(subjectDelete.statusCode()).isEqualTo(204);
    }

    @Test
    void validatesRequiredCatalogFields() throws Exception {
        HttpResponse<String> badLevel = send(post("/niveles", adminToken, """
                {"nombre":""}
                """).build());
        HttpResponse<String> badSubject = send(post("/materias", adminToken, """
                {"nombre":"Bi","nivelIds":[]}
                """).build());

        assertThat(badLevel.statusCode()).isEqualTo(422);
        assertThat(badLevel.body()).contains("\"nombre\":\"Campo obligatorio\"");
        assertThat(badSubject.statusCode()).isEqualTo(422);
        assertThat(badSubject.body()).contains("\"nivelIds\":\"Debe seleccionar al menos un nivel\"");
    }

    private static long createLevel(String prefix) throws Exception {
        String name = prefix + UUID.randomUUID();
        HttpResponse<String> response = send(post("/niveles", adminToken, """
                {"nombre":"%s"}
                """.formatted(name)).build());
        assertThat(response.statusCode()).isEqualTo(201);
        return extractLong(ID, response.body());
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

    private static HttpRequest.Builder put(String path, String accessToken, String body) {
        return HttpRequest.newBuilder(URI.create(baseUrl + path))
                .header("Authorization", "Bearer " + accessToken)
                .header("Content-Type", "application/json")
                .PUT(HttpRequest.BodyPublishers.ofString(body));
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
