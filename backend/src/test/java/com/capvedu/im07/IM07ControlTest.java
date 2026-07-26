package com.capvedu.im07;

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

class IM07ControlTest {
    private static final String SECRET = "secreto-de-prueba-con-mas-de-treinta-y-dos-caracteres";
    private static final Pattern ACCESS_TOKEN = Pattern.compile("\"accessToken\":\"([^\"]+)\"");
    private static final Pattern ID = Pattern.compile("\"id\":(\\d+)");
    private static final Pattern SESSION_ID = Pattern.compile("\"id\":(\\d+)");
    private static final Pattern SESSION_BALANCE = Pattern.compile("\"saldoSesiones\":(\\d+)");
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

    @Test
    void fullSessionFlow() throws Exception {
        String start = Instant.now().plusSeconds(86400).toString();
        String end = Instant.now().plusSeconds(86400 + 3600).toString();

        long availId = extractLong(ID, send(post("/docentes/me/disponibilidades", teacherToken, """
                {"fechaInicio":"%s","fechaFin":"%s"}
                """.formatted(start, end)).build()).body());

        long reservaId = extractLong(ID, send(post("/reservas", studentToken, """
                {"disponibilidadId":%d}
                """.formatted(availId)).build()).body());

        HttpResponse<String> accepted = send(patch("/reservas/" + reservaId + "/estado", teacherToken, """
                {"estado":"confirmada","urlSesion":"https://meet.google.com/im07-demo"}
                """).build());
        assertThat(accepted.statusCode()).isEqualTo(200);
        assertThat(accepted.body()).contains("\"estado\":\"confirmada\"");

        HttpResponse<String> started = send(post("/sesiones/" + reservaId + "/iniciar", teacherToken, "").build());
        assertThat(started.statusCode()).isEqualTo(201);
        assertThat(started.body()).contains("\"code\":\"CLASE_INICIADA\"");

        HttpResponse<String> finished = send(post("/sesiones/" + reservaId + "/finalizar", teacherToken, "").build());
        assertThat(finished.statusCode()).isEqualTo(200);
        assertThat(finished.body()).contains("\"code\":\"CLASE_FINALIZADA\"");

        long sesionId = extractLong(SESSION_ID, finished.body());

        HttpResponse<String> rated = send(post("/calificaciones", studentToken, """
                {"claseId":%d,"estrellas":5,"comentario":"Excelente clase"}
                """.formatted(sesionId)).build());
        assertThat(rated.statusCode()).isEqualTo(201);
        assertThat(rated.body()).contains("\"code\":\"CALIFICACION_CREADA\"");

        HttpResponse<String> allSessions = send(get("/sesiones", adminToken).build());
        assertThat(allSessions.statusCode()).isEqualTo(200);
        assertThat(allSessions.body()).contains("\"code\":\"CLASES_LISTADAS\"");

        HttpResponse<String> mySessions = send(get("/sesiones/me", studentToken).build());
        assertThat(mySessions.statusCode()).isEqualTo(200);
        assertThat(mySessions.body()).contains("\"code\":\"MIS_CLASES\"");

        HttpResponse<String> allGrades = send(get("/calificaciones", adminToken).build());
        assertThat(allGrades.statusCode()).isEqualTo(200);
        assertThat(allGrades.body()).contains("\"code\":\"CALIFICACIONES_LISTADAS\"");

        HttpResponse<String> myGrades = send(get("/calificaciones/me", studentToken).build());
        assertThat(myGrades.statusCode()).isEqualTo(200);
        assertThat(myGrades.body()).contains("\"code\":\"MIS_CALIFICACIONES\"");
    }

    @Test
    void noShowConsumesOneStudentSession() throws Exception {
        int before = Integer.parseInt(extract(SESSION_BALANCE,
                send(get("/estudiantes/me/dashboard", studentToken).build()).body()));
        String start = Instant.now().plusSeconds(172800).toString();
        String end = Instant.now().plusSeconds(176400).toString();
        long availId = extractLong(ID, send(post("/docentes/me/disponibilidades", teacherToken, """
                {"fechaInicio":"%s","fechaFin":"%s"}
                """.formatted(start, end)).build()).body());
        long reservaId = extractLong(ID, send(post("/reservas", studentToken, """
                {"disponibilidadId":%d}
                """.formatted(availId)).build()).body());
        send(patch("/reservas/" + reservaId + "/estado", teacherToken, """
                {"estado":"confirmada","urlSesion":"https://meet.google.com/im07-no-show"}
                """).build());

        HttpResponse<String> noShow = send(patch("/reservas/" + reservaId + "/estado", teacherToken,
                "{\"estado\":\"no_asistio\"}").build());
        assertThat(noShow.statusCode()).isEqualTo(200);
        assertThat(noShow.body()).contains("\"estado\":\"no_asistio\"");

        int after = Integer.parseInt(extract(SESSION_BALANCE,
                send(get("/estudiantes/me/dashboard", studentToken).build()).body()));
        assertThat(after).isEqualTo(before - 1);
    }

    @Test
    void adminAccessesReports() throws Exception {
        HttpResponse<String> summary = send(get("/reportes/resumen", adminToken).build());
        assertThat(summary.statusCode()).isEqualTo(200);
        assertThat(summary.body()).contains("\"code\":\"REPORTE_RESUMEN\"", "\"operativos\"", "\"demandaMateria\"");

        HttpResponse<String> operativos = send(get("/reportes/operativos", adminToken).build());
        assertThat(operativos.statusCode()).isEqualTo(200);
        assertThat(operativos.body()).contains("\"code\":\"REPORTE_OPERATIVOS\"");

        HttpResponse<String> demandaMateria = send(get("/reportes/demanda-materia", adminToken).build());
        assertThat(demandaMateria.statusCode()).isEqualTo(200);
        assertThat(demandaMateria.body()).contains("\"code\":\"REPORTE_DEMANDA_MATERIA\"");

        HttpResponse<String> demandaNivel = send(get("/reportes/demanda-nivel", adminToken).build());
        assertThat(demandaNivel.statusCode()).isEqualTo(200);
        assertThat(demandaNivel.body()).contains("\"code\":\"REPORTE_DEMANDA_NIVEL\"");

        HttpResponse<String> horarios = send(get("/reportes/horarios-solicitados", adminToken).build());
        assertThat(horarios.statusCode()).isEqualTo(200);
        assertThat(horarios.body()).contains("\"code\":\"REPORTE_HORARIOS_SOLICITADOS\"");

        HttpResponse<String> sesionesDocente = send(get("/reportes/sesiones-docente", adminToken).build());
        assertThat(sesionesDocente.statusCode()).isEqualTo(200);
        assertThat(sesionesDocente.body()).contains("\"code\":\"REPORTE_SESIONES_DOCENTE\"");

        HttpResponse<String> docentesCalif = send(get("/reportes/docentes-calificados", adminToken).build());
        assertThat(docentesCalif.statusCode()).isEqualTo(200);
        assertThat(docentesCalif.body()).contains("\"code\":\"REPORTE_DOCENTES_CALIFICADOS\"");

        HttpResponse<String> paquetes = send(get("/reportes/paquetes-seleccionados", adminToken).build());
        assertThat(paquetes.statusCode()).isEqualTo(200);
        assertThat(paquetes.body()).contains("\"code\":\"REPORTE_PAQUETES_SELECCIONADOS\"");

        HttpResponse<String> comprobantes = send(get("/reportes/comprobantes-estado", adminToken).build());
        assertThat(comprobantes.statusCode()).isEqualTo(200);
        assertThat(comprobantes.body()).contains("\"code\":\"REPORTE_COMPROBANTES_ESTADO\"");

        HttpResponse<String> reservas = send(get("/reportes/reservas-estado", adminToken).build());
        assertThat(reservas.statusCode()).isEqualTo(200);
        assertThat(reservas.body()).contains("\"code\":\"REPORTE_RESERVAS_ESTADO\"");

        HttpResponse<String> sesionesPeriodo = send(get("/reportes/sesiones-periodo", adminToken).build());
        assertThat(sesionesPeriodo.statusCode()).isEqualTo(200);
        assertThat(sesionesPeriodo.body()).contains("\"code\":\"REPORTE_SESIONES_PERIODO\"");
    }

    @Test
    void unauthenticatedReturns401() throws Exception {
        HttpResponse<String> response = send(HttpRequest.newBuilder(URI.create(baseUrl + "/sesiones")).GET().build());
        assertThat(response.statusCode()).isEqualTo(401);
    }

    @Test
    void studentCannotStartSession() throws Exception {
        HttpResponse<String> response = send(post("/sesiones/1/iniciar", studentToken, "").build());
        assertThat(response.statusCode()).isEqualTo(403);
    }

    @Test
    void invalidGradeRangeReturns422() throws Exception {
        HttpResponse<String> response = send(post("/calificaciones", studentToken, """
                {"claseId":1,"estrellas":6,"comentario":"mal"}
                """).build());
        assertThat(response.statusCode()).isEqualTo(422);
        assertThat(response.body()).contains("\"code\":\"VALIDACION_FALLIDA\"");
    }

    @Test
    void gradeWithoutStarsReturns422() throws Exception {
        HttpResponse<String> response = send(post("/calificaciones", studentToken, """
                {"claseId":1,"comentario":"sin estrellas"}
                """).build());
        assertThat(response.statusCode()).isEqualTo(422);
    }

    @Test
    void studentCanViewOwnSessions() throws Exception {
        HttpResponse<String> response = send(get("/sesiones/me", studentToken).build());
        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(response.body()).contains("\"code\":\"MIS_CLASES\"");
    }

    @Test
    void teacherCanViewOwnSessions() throws Exception {
        HttpResponse<String> response = send(get("/sesiones/me", teacherToken).build());
        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(response.body()).contains("\"code\":\"MIS_CLASES\"");
    }

    @Test
    void adminCanViewAllGrades() throws Exception {
        HttpResponse<String> response = send(get("/calificaciones", adminToken).build());
        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(response.body()).contains("\"code\":\"CALIFICACIONES_LISTADAS\"");
    }

    @Test
    void studentCannotViewAllGrades() throws Exception {
        HttpResponse<String> response = send(get("/calificaciones", studentToken).build());
        assertThat(response.statusCode()).isEqualTo(403);
    }

    @Test
    void teacherCannotViewAllGrades() throws Exception {
        HttpResponse<String> response = send(get("/calificaciones", teacherToken).build());
        assertThat(response.statusCode()).isEqualTo(403);
    }

    @Test
    void startNonExistentSessionReturns404() throws Exception {
        HttpResponse<String> response = send(post("/sesiones/99999/iniciar", teacherToken, "").build());
        assertThat(response.statusCode()).isEqualTo(404);
    }

    @Test
    void finishNonExistentSessionReturns404() throws Exception {
        HttpResponse<String> response = send(post("/sesiones/99999/finalizar", teacherToken, "").build());
        assertThat(response.statusCode()).isEqualTo(404);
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
        HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create(baseUrl + path))
                .header("Authorization", "Bearer " + accessToken)
                .header("Content-Type", "application/json");
        if (body.isEmpty()) {
            builder.POST(HttpRequest.BodyPublishers.noBody());
        } else {
            builder.POST(HttpRequest.BodyPublishers.ofString(body));
        }
        return builder;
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
        assertThat(matcher.find()).as("valor presente en respuesta").isTrue();
        return matcher.group(1);
    }

    private static long extractLong(Pattern pattern, String body) {
        return Long.parseLong(extract(pattern, body));
    }
}
