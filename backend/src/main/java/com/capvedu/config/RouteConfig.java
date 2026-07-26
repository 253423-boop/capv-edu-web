package com.capvedu.config;

import com.capvedu.controller.AcademicController;
import com.capvedu.controller.AuthController;
import com.capvedu.controller.HealthController;
import com.capvedu.controller.AvailabilityController;
import com.capvedu.controller.GradeController;
import com.capvedu.controller.PackageController;
import com.capvedu.controller.ReceiptController;
import com.capvedu.controller.ReportController;
import com.capvedu.controller.ReservationController;
import com.capvedu.controller.SessionController;
import com.capvedu.controller.StudentController;
import com.capvedu.controller.StudentPortalController;
import com.capvedu.controller.TeacherController;
import com.capvedu.controller.TeacherPortalController;
import com.capvedu.controller.TransferDataController;
import com.capvedu.controller.UserAdminController;
import com.capvedu.controller.UserController;
import com.capvedu.exception.ApiException;
import com.capvedu.exception.ErrorHandler;
import com.capvedu.middleware.AuthMiddleware;
import com.capvedu.middleware.CorsMiddleware;
import com.capvedu.middleware.RequestIdMiddleware;
import com.capvedu.model.Role;
import io.javalin.config.JavalinConfig;
import io.javalin.http.HttpStatus;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class RouteConfig {
    private static final Logger LOGGER = LoggerFactory.getLogger(RouteConfig.class);

    private RouteConfig() {}

    public static void register(JavalinConfig javalin, AppConfig appConfig, AppServices services) {
        String api = appConfig.basePath();
        HealthController health = new HealthController(appConfig, services.healthService());
        AuthController auth = new AuthController(services.authService());
        UserController users = new UserController(services.authService());
        AcademicController academic = new AcademicController(services.academicService());

        javalin.http.defaultContentType = "application/json";
        javalin.http.maxRequestSize = appConfig.maxReceiptBytes() + 1_048_576;

        javalin.routes.before(ctx -> {
            RequestIdMiddleware.apply(ctx);
            CorsMiddleware.apply(ctx, appConfig);
        });
        javalin.routes.after(ctx -> LOGGER.info(
                "{} {} status={} requestId={}",
                ctx.method(),
                ctx.path(),
                ctx.status().getCode(),
                ErrorHandler.requestId(ctx)
        ));

        javalin.routes.options("/*", ctx -> ctx.status(HttpStatus.NO_CONTENT));
        javalin.routes.get(api + "/health", health::health);
        javalin.routes.get(api + "/health/live", health::health);
        javalin.routes.get(api + "/health/ready", health::health);

        javalin.routes.post(api + "/auth/login", auth::login);
        javalin.routes.post(api + "/auth/registro", auth::registerStudent);
        javalin.routes.post(api + "/auth/recuperar-contrasena", auth::recoverPassword);
        javalin.routes.post(api + "/auth/recuperar", auth::recoverPassword);
        javalin.routes.post(api + "/auth/refresh", auth::refresh);
        javalin.routes.post(api + "/auth/logout", ctx -> {
            AuthMiddleware.requireUser(ctx, services.jwtService());
            auth.logout(ctx);
        });
        javalin.routes.get(api + "/usuarios/me", ctx -> {
            AuthMiddleware.requireRole(ctx, services.jwtService(), Role.ADMINISTRADOR, Role.DOCENTE, Role.ESTUDIANTE);
            users.me(ctx);
        });
        javalin.routes.patch(api + "/usuarios/me", ctx -> {
            AuthMiddleware.requireRole(ctx, services.jwtService(), Role.ADMINISTRADOR, Role.DOCENTE, Role.ESTUDIANTE);
            users.updateMe(ctx);
        });
        javalin.routes.get(api + "/niveles", ctx -> {
            AuthMiddleware.requireRole(ctx, services.jwtService(), Role.ADMINISTRADOR, Role.DOCENTE, Role.ESTUDIANTE);
            academic.listLevels(ctx);
        });
        javalin.routes.post(api + "/niveles", ctx -> {
            AuthMiddleware.requireRole(ctx, services.jwtService(), Role.ADMINISTRADOR);
            academic.createLevel(ctx);
        });
        javalin.routes.delete(api + "/niveles/{id}", ctx -> {
            AuthMiddleware.requireRole(ctx, services.jwtService(), Role.ADMINISTRADOR);
            academic.deleteLevel(ctx);
        });
        javalin.routes.get(api + "/materias", ctx -> {
            AuthMiddleware.requireRole(ctx, services.jwtService(), Role.ADMINISTRADOR, Role.DOCENTE, Role.ESTUDIANTE);
            academic.listSubjects(ctx);
        });
        javalin.routes.post(api + "/materias", ctx -> {
            AuthMiddleware.requireRole(ctx, services.jwtService(), Role.ADMINISTRADOR);
            academic.createSubject(ctx);
        });
        javalin.routes.put(api + "/materias/{id}/niveles", ctx -> {
            AuthMiddleware.requireRole(ctx, services.jwtService(), Role.ADMINISTRADOR);
            academic.replaceSubjectLevels(ctx);
        });
        javalin.routes.delete(api + "/materias/{id}", ctx -> {
            AuthMiddleware.requireRole(ctx, services.jwtService(), Role.ADMINISTRADOR);
            academic.deleteSubject(ctx);
        });
        javalin.routes.get(api + "/reportes/dashboard", ctx -> {
            AuthMiddleware.requireRole(ctx, services.jwtService(), Role.ADMINISTRADOR, Role.DOCENTE, Role.ESTUDIANTE);
            academic.dashboard(ctx);
        });

        StudentController students = new StudentController(services.studentService());
        TeacherController teachers = new TeacherController(services.teacherService());
        UserAdminController userAdmin = new UserAdminController(services.userStatusService());

        javalin.routes.get(api + "/estudiantes", ctx -> {
            AuthMiddleware.requireRole(ctx, services.jwtService(), Role.ADMINISTRADOR);
            students.listStudents(ctx);
        });
        javalin.routes.get(api + "/estudiantes/{id}", ctx -> {
            AuthMiddleware.requireRole(ctx, services.jwtService(), Role.ADMINISTRADOR);
            students.findStudentById(ctx);
        });
        javalin.routes.patch(api + "/estudiantes/{id}", ctx -> {
            AuthMiddleware.requireRole(ctx, services.jwtService(), Role.ADMINISTRADOR);
            students.updateStudent(ctx);
        });
        javalin.routes.get(api + "/docentes", ctx -> {
            AuthMiddleware.requireRole(ctx, services.jwtService(), Role.ADMINISTRADOR, Role.ESTUDIANTE);
            teachers.listTeachers(ctx);
        });
        javalin.routes.post(api + "/docentes", ctx -> {
            AuthMiddleware.requireRole(ctx, services.jwtService(), Role.ADMINISTRADOR);
            teachers.createTeacher(ctx);
        });
        javalin.routes.get(api + "/docentes/{id}", ctx -> {
            AuthMiddleware.requireRole(ctx, services.jwtService(), Role.ADMINISTRADOR, Role.ESTUDIANTE);
            teachers.findTeacherById(ctx);
        });
        javalin.routes.patch(api + "/docentes/{id}", ctx -> {
            AuthMiddleware.requireRole(ctx, services.jwtService(), Role.ADMINISTRADOR);
            teachers.updateTeacher(ctx);
        });
        javalin.routes.patch(api + "/usuarios/{id}/estado", ctx -> {
            AuthMiddleware.requireRole(ctx, services.jwtService(), Role.ADMINISTRADOR);
            userAdmin.updateStatus(ctx);
        });
        javalin.routes.delete(api + "/usuarios/{id}", ctx -> {
            AuthMiddleware.requireRole(ctx, services.jwtService(), Role.ADMINISTRADOR);
            userAdmin.softDelete(ctx);
        });

        PackageController pkg = new PackageController(services.packageService());
        TransferDataController transfer = new TransferDataController(services.transferDataService());
        ReceiptController receipt = new ReceiptController(services.receiptService());

        javalin.routes.get(api + "/paquetes", ctx -> {
            AuthMiddleware.requireRole(ctx, services.jwtService(), Role.ADMINISTRADOR, Role.ESTUDIANTE);
            pkg.listPackages(ctx);
        });
        javalin.routes.post(api + "/paquetes", ctx -> {
            AuthMiddleware.requireRole(ctx, services.jwtService(), Role.ADMINISTRADOR);
            pkg.createPackage(ctx);
        });
        javalin.routes.patch(api + "/paquetes/{id}", ctx -> {
            AuthMiddleware.requireRole(ctx, services.jwtService(), Role.ADMINISTRADOR);
            pkg.updatePackage(ctx);
        });
        javalin.routes.patch(api + "/paquetes/{id}/estado", ctx -> {
            AuthMiddleware.requireRole(ctx, services.jwtService(), Role.ADMINISTRADOR);
            pkg.updatePackageStatus(ctx);
        });
        javalin.routes.delete(api + "/paquetes/{id}", ctx -> {
            AuthMiddleware.requireRole(ctx, services.jwtService(), Role.ADMINISTRADOR);
            pkg.deletePackage(ctx);
        });
        javalin.routes.post(api + "/paquetes/{id}/seleccion", ctx -> {
            AuthMiddleware.requireRole(ctx, services.jwtService(), Role.ESTUDIANTE);
            pkg.selectPackage(ctx);
        });
        javalin.routes.get(api + "/estudiantes/me/compra-actual", ctx -> {
            AuthMiddleware.requireRole(ctx, services.jwtService(), Role.ESTUDIANTE);
            pkg.currentPurchase(ctx);
        });
        javalin.routes.get(api + "/estudiantes/me/compras", ctx -> {
            AuthMiddleware.requireRole(ctx, services.jwtService(), Role.ESTUDIANTE);
            pkg.listPurchases(ctx);
        });
        javalin.routes.get(api + "/datos-transferencia", ctx -> {
            AuthMiddleware.requireRole(ctx, services.jwtService(), Role.ADMINISTRADOR, Role.ESTUDIANTE);
            transfer.getActive(ctx);
        });
        javalin.routes.put(api + "/datos-transferencia", ctx -> {
            AuthMiddleware.requireRole(ctx, services.jwtService(), Role.ADMINISTRADOR);
            transfer.save(ctx);
        });
        javalin.routes.post(api + "/comprobantes", ctx -> {
            AuthMiddleware.requireRole(ctx, services.jwtService(), Role.ESTUDIANTE);
            receipt.upload(ctx);
        });
        javalin.routes.get(api + "/comprobantes", ctx -> {
            AuthMiddleware.requireRole(ctx, services.jwtService(), Role.ADMINISTRADOR);
            receipt.listAll(ctx);
        });
        javalin.routes.get(api + "/comprobantes/{id}", ctx -> {
            AuthMiddleware.requireRole(ctx, services.jwtService(), Role.ADMINISTRADOR, Role.ESTUDIANTE);
            receipt.findById(ctx);
        });
        javalin.routes.get(api + "/comprobantes/{id}/archivo", ctx -> {
            AuthMiddleware.requireRole(ctx, services.jwtService(), Role.ADMINISTRADOR, Role.ESTUDIANTE);
            receipt.viewFile(ctx);
        });
        javalin.routes.patch(api + "/comprobantes/{id}/revision", ctx -> {
            AuthMiddleware.requireRole(ctx, services.jwtService(), Role.ADMINISTRADOR);
            receipt.review(ctx);
        });

        AvailabilityController availability = new AvailabilityController(services.availabilityService());
        ReservationController reservation = new ReservationController(services.reservationService());
        SessionController session = new SessionController(services.reservationService());
        GradeController grade = new GradeController(services.gradeService());
        ReportController report = new ReportController(services.reportService());

        javalin.routes.get(api + "/disponibilidades", ctx -> {
            AuthMiddleware.requireRole(ctx, services.jwtService(), Role.ADMINISTRADOR, Role.ESTUDIANTE);
            availability.listFree(ctx);
        });
        javalin.routes.post(api + "/disponibilidades", ctx -> {
            AuthMiddleware.requireRole(ctx, services.jwtService(), Role.ADMINISTRADOR);
            availability.create(ctx);
        });
        javalin.routes.delete(api + "/disponibilidades/{id}", ctx -> {
            AuthMiddleware.requireRole(ctx, services.jwtService(), Role.ADMINISTRADOR);
            availability.delete(ctx);
        });
        javalin.routes.get(api + "/docentes/me/disponibilidades", ctx -> {
            AuthMiddleware.requireRole(ctx, services.jwtService(), Role.DOCENTE);
            availability.listMyAvailabilities(ctx);
        });
        javalin.routes.post(api + "/docentes/me/disponibilidades", ctx -> {
            AuthMiddleware.requireRole(ctx, services.jwtService(), Role.DOCENTE);
            availability.createMyAvailability(ctx);
        });
        javalin.routes.delete(api + "/docentes/me/disponibilidades/{id}", ctx -> {
            AuthMiddleware.requireRole(ctx, services.jwtService(), Role.DOCENTE);
            availability.deleteMyAvailability(ctx);
        });

        javalin.routes.get(api + "/clases", ctx -> {
            AuthMiddleware.requireRole(ctx, services.jwtService(), Role.ADMINISTRADOR);
            reservation.listAll(ctx);
        });
        javalin.routes.get(api + "/clases/me", ctx -> {
            AuthMiddleware.requireRole(ctx, services.jwtService(), Role.DOCENTE, Role.ESTUDIANTE);
            reservation.listMine(ctx);
        });
        javalin.routes.post(api + "/clases", ctx -> {
            AuthMiddleware.requireRole(ctx, services.jwtService(), Role.ESTUDIANTE);
            reservation.create(ctx);
        });
        javalin.routes.get(api + "/clases/{id}", ctx -> {
            AuthMiddleware.requireRole(ctx, services.jwtService(), Role.ADMINISTRADOR, Role.DOCENTE, Role.ESTUDIANTE);
            reservation.findById(ctx);
        });
        javalin.routes.patch(api + "/clases/{id}/estado", ctx -> {
            AuthMiddleware.requireRole(ctx, services.jwtService(), Role.ADMINISTRADOR, Role.DOCENTE, Role.ESTUDIANTE);
            reservation.updateStatus(ctx);
        });

        javalin.routes.get(api + "/reservas", ctx -> {
            AuthMiddleware.requireRole(ctx, services.jwtService(), Role.ADMINISTRADOR);
            reservation.listAll(ctx);
        });
        javalin.routes.get(api + "/reservas/me", ctx -> {
            AuthMiddleware.requireRole(ctx, services.jwtService(), Role.DOCENTE, Role.ESTUDIANTE);
            reservation.listMine(ctx);
        });
        javalin.routes.post(api + "/reservas", ctx -> {
            AuthMiddleware.requireRole(ctx, services.jwtService(), Role.ESTUDIANTE);
            reservation.create(ctx);
        });
        javalin.routes.get(api + "/reservas/{id}", ctx -> {
            AuthMiddleware.requireRole(ctx, services.jwtService(), Role.ADMINISTRADOR, Role.DOCENTE, Role.ESTUDIANTE);
            reservation.findById(ctx);
        });
        javalin.routes.patch(api + "/reservas/{id}/estado", ctx -> {
            AuthMiddleware.requireRole(ctx, services.jwtService(), Role.ADMINISTRADOR, Role.DOCENTE, Role.ESTUDIANTE);
            reservation.updateStatus(ctx);
        });

        javalin.routes.get(api + "/sesiones", ctx -> {
            AuthMiddleware.requireRole(ctx, services.jwtService(), Role.ADMINISTRADOR);
            session.listAll(ctx);
        });

        javalin.routes.post(api + "/clases/{id}/iniciar", ctx -> {
            AuthMiddleware.requireRole(ctx, services.jwtService(), Role.DOCENTE);
            session.start(ctx);
        });
        javalin.routes.post(api + "/clases/{id}/finalizar", ctx -> {
            AuthMiddleware.requireRole(ctx, services.jwtService(), Role.DOCENTE);
            session.finish(ctx);
        });

        javalin.routes.get(api + "/sesiones/me", ctx -> {
            AuthMiddleware.requireRole(ctx, services.jwtService(), Role.DOCENTE, Role.ESTUDIANTE);
            session.listMine(ctx);
        });
        javalin.routes.post(api + "/sesiones/{id}/iniciar", ctx -> {
            AuthMiddleware.requireRole(ctx, services.jwtService(), Role.DOCENTE);
            session.start(ctx);
        });
        javalin.routes.post(api + "/sesiones/{id}/finalizar", ctx -> {
            AuthMiddleware.requireRole(ctx, services.jwtService(), Role.DOCENTE);
            session.finish(ctx);
        });

        javalin.routes.get(api + "/calificaciones", ctx -> {
            AuthMiddleware.requireRole(ctx, services.jwtService(), Role.ADMINISTRADOR);
            grade.listAll(ctx);
        });
        javalin.routes.get(api + "/calificaciones/me", ctx -> {
            AuthMiddleware.requireRole(ctx, services.jwtService(), Role.ESTUDIANTE);
            grade.listMine(ctx);
        });
        javalin.routes.post(api + "/calificaciones", ctx -> {
            AuthMiddleware.requireRole(ctx, services.jwtService(), Role.ESTUDIANTE);
            grade.create(ctx);
        });

        javalin.routes.get(api + "/reportes/operativos", ctx -> {
            AuthMiddleware.requireRole(ctx, services.jwtService(), Role.ADMINISTRADOR);
            report.operativos(ctx);
        });
        javalin.routes.get(api + "/reportes/resumen", ctx -> {
            AuthMiddleware.requireRole(ctx, services.jwtService(), Role.ADMINISTRADOR);
            report.summary(ctx);
        });
        javalin.routes.get(api + "/reportes/demanda-materia", ctx -> {
            AuthMiddleware.requireRole(ctx, services.jwtService(), Role.ADMINISTRADOR);
            report.demandaMateria(ctx);
        });
        javalin.routes.get(api + "/reportes/demanda-nivel", ctx -> {
            AuthMiddleware.requireRole(ctx, services.jwtService(), Role.ADMINISTRADOR);
            report.demandaNivel(ctx);
        });
        javalin.routes.get(api + "/reportes/horarios-solicitados", ctx -> {
            AuthMiddleware.requireRole(ctx, services.jwtService(), Role.ADMINISTRADOR);
            report.horariosSolicitados(ctx);
        });
        javalin.routes.get(api + "/reportes/sesiones-docente", ctx -> {
            AuthMiddleware.requireRole(ctx, services.jwtService(), Role.ADMINISTRADOR);
            report.sesionesDocente(ctx);
        });
        javalin.routes.get(api + "/reportes/docentes-calificados", ctx -> {
            AuthMiddleware.requireRole(ctx, services.jwtService(), Role.ADMINISTRADOR);
            report.docentesCalificados(ctx);
        });
        javalin.routes.get(api + "/reportes/paquetes-seleccionados", ctx -> {
            AuthMiddleware.requireRole(ctx, services.jwtService(), Role.ADMINISTRADOR);
            report.paquetesSeleccionados(ctx);
        });
        javalin.routes.get(api + "/reportes/comprobantes-estado", ctx -> {
            AuthMiddleware.requireRole(ctx, services.jwtService(), Role.ADMINISTRADOR);
            report.comprobantesEstado(ctx);
        });
        javalin.routes.get(api + "/reportes/reservas-estado", ctx -> {
            AuthMiddleware.requireRole(ctx, services.jwtService(), Role.ADMINISTRADOR);
            report.reservasEstado(ctx);
        });
        javalin.routes.get(api + "/reportes/clases-estado", ctx -> {
            AuthMiddleware.requireRole(ctx, services.jwtService(), Role.ADMINISTRADOR);
            report.reservasEstado(ctx);
        });
        javalin.routes.get(api + "/reportes/sesiones-periodo", ctx -> {
            AuthMiddleware.requireRole(ctx, services.jwtService(), Role.ADMINISTRADOR);
            report.sesionesPeriodo(ctx);
        });

        javalin.routes.get(api + "/docentes/me/clase-actual", ctx -> {
            AuthMiddleware.requireRole(ctx, services.jwtService(), Role.DOCENTE);
            session.currentClass(ctx);
        });

        javalin.routes.post(api + "/sesiones/reserva/{reservationId}/iniciar", ctx -> {
            AuthMiddleware.requireRole(ctx, services.jwtService(), Role.DOCENTE);
            session.startByReserva(ctx);
        });

        javalin.routes.post(api + "/sesiones/reserva/{reservationId}/finalizar", ctx -> {
            AuthMiddleware.requireRole(ctx, services.jwtService(), Role.DOCENTE);
            session.finishByReserva(ctx);
        });

        javalin.routes.get(api + "/estudiantes/me/comprobantes", ctx -> {
            AuthMiddleware.requireRole(ctx, services.jwtService(), Role.ESTUDIANTE);
            pkg.listMyReceipts(ctx);
        });

        javalin.routes.post(api + "/estudiantes/me/comprobantes", ctx -> {
            AuthMiddleware.requireRole(ctx, services.jwtService(), Role.ESTUDIANTE);
            receipt.upload(ctx);
        });

        javalin.routes.post(api + "/estudiantes/me/compras", ctx -> {
            AuthMiddleware.requireRole(ctx, services.jwtService(), Role.ESTUDIANTE);
            pkg.selectPackageByBody(ctx);
        });

        StudentPortalController portal = new StudentPortalController(services.studentDashboardService(), services.studentHistoryService());

        javalin.routes.get(api + "/estudiantes/me/dashboard", ctx -> {
            AuthMiddleware.requireRole(ctx, services.jwtService(), Role.ESTUDIANTE);
            portal.dashboard(ctx);
        });
        javalin.routes.get(api + "/usuarios/me/historial", ctx -> {
            AuthMiddleware.requireRole(ctx, services.jwtService(), Role.ESTUDIANTE, Role.DOCENTE);
            portal.history(ctx);
        });

        TeacherPortalController teacherPortal = new TeacherPortalController(services.teacherDashboardService());

        javalin.routes.get(api + "/docentes/me/dashboard", ctx -> {
            AuthMiddleware.requireRole(ctx, services.jwtService(), Role.DOCENTE);
            teacherPortal.dashboard(ctx);
        });

        javalin.routes.exception(ApiException.class, ErrorHandler::handleApiException);
        javalin.routes.exception(Exception.class, ErrorHandler::handleUnexpected);
        javalin.routes.error(404, ErrorHandler::handleNotFound);
    }
}
