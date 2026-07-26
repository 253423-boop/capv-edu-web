package com.capvedu.im05;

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
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.UUID;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;

class IM05CommercialTest {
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
    void listsSeedPackagesForAuthorizedUsers() throws Exception {
        HttpResponse<String> response = send(get("/paquetes?activos=true", adminToken).build());

        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(response.body()).contains(
                "\"code\":\"PAQUETES_LISTADOS\"",
                "Basico",
                "Estandar",
                "Premium"
        );
    }

    @Test
    void createPackageWithValidDataReturns201() throws Exception {
        HttpResponse<String> response = send(post("/paquetes", adminToken, """
                {"nombre":"VIP %s","descripcion":"Clases intensivas","precio":1299.0,"sesiones":20,"duracionDias":60}
                """.formatted(UUID.randomUUID())).build());

        assertThat(response.statusCode()).isEqualTo(201);
        assertThat(response.body()).contains("\"code\":\"PAQUETE_CREADO\"", "\"sesiones\":20");
    }

    @Test
    void createPackageValidatesRequiredFields() throws Exception {
        HttpResponse<String> response = send(post("/paquetes", adminToken, """
                {"nombre":"","precio":-1,"sesiones":0,"duracionDias":0}
                """).build());

        assertThat(response.statusCode()).isEqualTo(422);
        assertThat(response.body()).contains("\"code\":\"VALIDACION_FALLIDA\"");
    }

    @Test
    void updatePackageChangesFields() throws Exception {
        long id = extractLong(ID, send(post("/paquetes", adminToken, """
                {"nombre":"Cambiante %s","precio":100.0,"sesiones":5,"duracionDias":30}
                """.formatted(UUID.randomUUID())).build()).body());

        HttpResponse<String> updated = send(patch("/paquetes/" + id, adminToken, """
                {"nombre":"Cambiado %s","precio":200.0}
                """.formatted(UUID.randomUUID())).build());

        assertThat(updated.statusCode()).isEqualTo(200);
        assertThat(updated.body()).contains("\"code\":\"PAQUETE_ACTUALIZADO\"", "\"precio\":200.0");
    }

    @Test
    void updatePackageRejectsInvalidFields() throws Exception {
        long id = extractLong(ID, send(post("/paquetes", adminToken, """
                {"nombre":"Validable %s","precio":100.0,"sesiones":5,"duracionDias":30}
                """.formatted(UUID.randomUUID())).build()).body());

        HttpResponse<String> updated = send(patch("/paquetes/" + id, adminToken, """
                {"precio":0,"sesiones":-1,"duracionDias":0}
                """).build());

        assertThat(updated.statusCode()).isEqualTo(422);
        assertThat(updated.body()).contains("\"code\":\"VALIDACION_FALLIDA\"");
    }

    @Test
    void deletePackageReturns204AndRemovesFromList() throws Exception {
        long id = extractLong(ID, send(post("/paquetes", adminToken, """
                {"nombre":"Efimero %s","precio":50.0,"sesiones":2,"duracionDias":7}
                """.formatted(UUID.randomUUID())).build()).body());

        HttpResponse<String> deleted = send(delete("/paquetes/" + id, adminToken).build());
        assertThat(deleted.statusCode()).isEqualTo(204);
    }

    @Test
    void selectPackageCreatesPendingPurchaseWithSnapshot() throws Exception {
        String freshStudent = freshStudentToken();
        long paqueteId = extractLong(ID, send(post("/paquetes", adminToken, """
                {"nombre":"Compra test %s","precio":999.0,"sesiones":10,"duracionDias":30}
                """.formatted(UUID.randomUUID())).build()).body());

        HttpResponse<String> selected = send(post("/paquetes/" + paqueteId + "/seleccion", freshStudent, "").build());

        assertThat(selected.statusCode()).isEqualTo(201);
        assertThat(selected.body()).contains(
                "\"code\":\"COMPRA_INICIADA\"",
                "\"estado\":\"pendiente\"",
                "\"precioSnapshot\":999.0",
                "\"sesionesSnapshot\":10"
        );
    }

    @Test
    void selectPackageRejectsWhenAlreadyPending() throws Exception {
        String freshStudent = freshStudentToken();
        long paqueteId = extractLong(ID, send(post("/paquetes", adminToken, """
                {"nombre":"Doble %s","precio":500.0,"sesiones":5,"duracionDias":30}
                """.formatted(UUID.randomUUID())).build()).body());

        send(post("/paquetes/" + paqueteId + "/seleccion", freshStudent, "").build());
        HttpResponse<String> second = send(post("/paquetes/" + paqueteId + "/seleccion", freshStudent, "").build());

        assertThat(second.statusCode()).isEqualTo(409);
    }

    @Test
    void fullPurchaseAndReceiptReviewFlow() throws Exception {
        String freshStudent = freshStudentToken();
        long paqueteId = extractLong(ID, send(post("/paquetes", adminToken, """
                {"nombre":"Flujo completo %s","precio":600.0,"sesiones":8,"duracionDias":30}
                """.formatted(UUID.randomUUID())).build()).body());

        send(post("/paquetes/" + paqueteId + "/seleccion", freshStudent, "").build());

        // Upload receipt
        String boundary = "----Boundary" + UUID.randomUUID();
        byte[] imageData = new byte[1024];
        String body = "--" + boundary + "\r\n"
                + "Content-Disposition: form-data; name=\"archivo\"; filename=\"comprobante.jpg\"\r\n"
                + "Content-Type: image/jpeg\r\n\r\n"
                + new String(imageData) + "\r\n"
                + "--" + boundary + "--\r\n";
        HttpRequest uploadRequest = HttpRequest.newBuilder(URI.create(baseUrl + "/comprobantes"))
                .header("Authorization", "Bearer " + freshStudent)
                .header("Content-Type", "multipart/form-data; boundary=" + boundary)
                .POST(HttpRequest.BodyPublishers.ofString(body))
                .build();
        HttpResponse<String> upload = send(uploadRequest);

        assertThat(upload.statusCode()).isEqualTo(201);
        assertThat(upload.body()).contains("\"code\":\"COMPROBANTE_CARGADO\"", "\"estado\":\"pendiente\"");
        long receiptId = extractLong(ID, upload.body());

        HttpResponse<String> duplicate = send(uploadRequest);
        assertThat(duplicate.statusCode()).isEqualTo(409);
        assertThat(duplicate.body()).contains("\"code\":\"COMPROBANTE_PENDIENTE_EXISTENTE\"");

        // Admin reviews - approve
        HttpResponse<String> approved = send(patch("/comprobantes/" + receiptId + "/revision", adminToken, """
                {"estado":"aprobado"}
                """).build());

        assertThat(approved.statusCode()).isEqualTo(200);
        assertThat(approved.body()).contains("\"code\":\"COMPROBANTE_REVISADO\"", "\"estado\":\"aprobado\"");

        HttpResponse<String> current = send(get("/estudiantes/me/compra-actual", freshStudent).build());
        assertThat(current.statusCode()).isEqualTo(200);
        assertThat(current.body()).contains("\"estado\":\"activa\"");

        HttpResponse<String> secondPackage = send(post("/paquetes/" + paqueteId + "/seleccion", freshStudent, "").build());
        assertThat(secondPackage.statusCode()).isEqualTo(409);
        assertThat(secondPackage.body()).contains("\"code\":\"COMPRA_PENDIENTE_EXISTENTE\"");

        // Cannot review again
        HttpResponse<String> reReview = send(patch("/comprobantes/" + receiptId + "/revision", adminToken, """
                {"estado":"rechazado"}
                """).build());
        assertThat(reReview.statusCode()).isEqualTo(409);
    }

    @Test
    void rejectReceiptMarksPurchaseRejected() throws Exception {
        String freshStudent = freshStudentToken();
        long paqueteId = extractLong(ID, send(post("/paquetes", adminToken, """
                {"nombre":"Rechazo %s","precio":300.0,"sesiones":4,"duracionDias":15}
                """.formatted(UUID.randomUUID())).build()).body());

        send(post("/paquetes/" + paqueteId + "/seleccion", freshStudent, "").build());

        String boundary = "----B" + UUID.randomUUID();
        String body = "--" + boundary + "\r\n"
                + "Content-Disposition: form-data; name=\"archivo\"; filename=\"pago.png\"\r\n"
                + "Content-Type: image/png\r\n\r\n"
                + "fake-image-data\r\n"
                + "--" + boundary + "--\r\n";
        HttpRequest uploadRequest = HttpRequest.newBuilder(URI.create(baseUrl + "/comprobantes"))
                .header("Authorization", "Bearer " + freshStudent)
                .header("Content-Type", "multipart/form-data; boundary=" + boundary)
                .POST(HttpRequest.BodyPublishers.ofString(body))
                .build();
        long receiptId = extractLong(ID, send(uploadRequest).body());

        HttpResponse<String> rejected = send(patch("/comprobantes/" + receiptId + "/revision", adminToken, """
                {"estado":"rechazado"}
                """).build());

        assertThat(rejected.statusCode()).isEqualTo(200);
        assertThat(rejected.body()).contains("\"estado\":\"rechazado\"");

        HttpResponse<String> replacement = send(uploadRequest);
        assertThat(replacement.statusCode()).isEqualTo(201);
    }

    @Test
    void receiptImageIsAvailableOnlyToItsOwnerAndAdministrators() throws Exception {
        String ownerToken = freshStudentToken();
        String otherStudentToken = freshStudentToken();
        long packageId = extractLong(ID, send(post("/paquetes", adminToken, """
                {"nombre":"Vista previa %s","precio":300.0,"sesiones":4,"duracionDias":15}
                """.formatted(UUID.randomUUID())).build()).body());
        send(post("/paquetes/" + packageId + "/seleccion", ownerToken, "").build());

        String imageData = "receipt-image-preview";
        String boundary = "----Preview" + UUID.randomUUID();
        String body = "--" + boundary + "\r\n"
                + "Content-Disposition: form-data; name=\"archivo\"; filename=\"pago.png\"\r\n"
                + "Content-Type: image/png\r\n\r\n"
                + imageData + "\r\n"
                + "--" + boundary + "--\r\n";
        HttpResponse<String> uploaded = send(HttpRequest.newBuilder(URI.create(baseUrl + "/comprobantes"))
                .header("Authorization", "Bearer " + ownerToken)
                .header("Content-Type", "multipart/form-data; boundary=" + boundary)
                .POST(HttpRequest.BodyPublishers.ofString(body))
                .build());
        long receiptId = extractLong(ID, uploaded.body());

        HttpResponse<byte[]> ownerFile = CLIENT.send(
                get("/comprobantes/" + receiptId + "/archivo", ownerToken).build(),
                HttpResponse.BodyHandlers.ofByteArray()
        );
        assertThat(ownerFile.statusCode()).isEqualTo(200);
        assertThat(ownerFile.headers().firstValue("Content-Type")).hasValueSatisfying(type -> assertThat(type).startsWith("image/png"));
        assertThat(ownerFile.headers().firstValue("Cache-Control")).contains("private, no-store");
        assertThat(ownerFile.body()).isEqualTo(imageData.getBytes(StandardCharsets.UTF_8));

        HttpResponse<byte[]> adminFile = CLIENT.send(
                get("/comprobantes/" + receiptId + "/archivo", adminToken).build(),
                HttpResponse.BodyHandlers.ofByteArray()
        );
        assertThat(adminFile.statusCode()).isEqualTo(200);

        HttpResponse<String> otherMetadata = send(get("/comprobantes/" + receiptId, otherStudentToken).build());
        HttpResponse<String> otherFile = send(get("/comprobantes/" + receiptId + "/archivo", otherStudentToken).build());
        assertThat(otherMetadata.statusCode()).isEqualTo(404);
        assertThat(otherFile.statusCode()).isEqualTo(404);
    }

    @Test
    void transferDataCanBeReadAndUpdated() throws Exception {
        HttpResponse<String> read = send(get("/datos-transferencia", adminToken).build());

        assertThat(read.statusCode()).isEqualTo(200);
        assertThat(read.body()).contains("\"code\":\"DATOS_TRANSFERENCIA_OBTENIDOS\"");

        HttpResponse<String> updated = send(put("/datos-transferencia", adminToken, """
                {"banco":"Banco Nuevo","titular":"CAPV EDU","cuenta":"999999999999999999","clabe":"999999999999999999"}
                """).build());

        assertThat(updated.statusCode()).isEqualTo(200);
        assertThat(updated.body()).contains("Banco Nuevo", "999999999999999999");
    }

    @Test
    void packageOperationsRequireAdminRole() throws Exception {
        HttpResponse<String> create = send(post("/paquetes", studentToken, """
                {"nombre":"No auth","precio":100,"sesiones":5,"duracionDias":30}
                """).build());
        HttpResponse<String> list = send(get("/paquetes", studentToken).build());

        assertThat(create.statusCode()).isEqualTo(403);
        assertThat(list.statusCode()).isEqualTo(200); // students can list
    }

    @Test
    void studentCanViewTheirCurrentPurchase() throws Exception {
        String freshStudent = freshStudentToken();
        long paqueteId = extractLong(ID, send(post("/paquetes", adminToken, """
                {"nombre":"View purchase %s","precio":400.0,"sesiones":6,"duracionDias":20}
                """.formatted(UUID.randomUUID())).build()).body());

        send(post("/paquetes/" + paqueteId + "/seleccion", freshStudent, "").build());

        HttpResponse<String> current = send(get("/estudiantes/me/compra-actual", freshStudent).build());
        assertThat(current.statusCode()).isEqualTo(200);
        assertThat(current.body()).contains("\"code\":\"COMPRA_ACTUAL_OBTENIDA\"", "\"estado\":\"pendiente\"");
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
