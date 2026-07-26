package com.capvedu.controller;

import com.capvedu.dto.ApiResponse;
import com.capvedu.dto.CreateLevelRequest;
import com.capvedu.dto.CreateSubjectRequest;
import com.capvedu.dto.ReplaceSubjectLevelsRequest;
import com.capvedu.exception.ApiException;
import com.capvedu.exception.ErrorHandler;
import com.capvedu.service.AcademicService;
import com.capvedu.util.RequestValidator;
import io.javalin.http.Context;
import io.javalin.http.HttpStatus;

import java.util.List;
import java.util.Map;

public final class AcademicController {
    private final AcademicService service;

    public AcademicController(AcademicService service) {
        this.service = service;
    }

    public void listLevels(Context context) {
        context.json(ApiResponse.ok("NIVELES_LISTADOS", "Niveles obtenidos.", service.listLevels(), ErrorHandler.requestId(context)));
    }

    public void createLevel(Context context) {
        CreateLevelRequest request = context.bodyAsClass(CreateLevelRequest.class);
        new RequestValidator()
                .required("nombre", request.nombre())
                .minLength("nombre", request.nombre(), 2)
                .validate();
        context.status(HttpStatus.CREATED);
        context.json(ApiResponse.ok(
                "NIVEL_CREADO",
                "Nivel creado correctamente.",
                service.createLevel(request.nombre(), request.descripcion()),
                ErrorHandler.requestId(context)
        ));
    }

    public void deleteLevel(Context context) {
        service.deleteLevel(pathId(context));
        context.status(HttpStatus.NO_CONTENT);
    }

    public void listSubjects(Context context) {
        context.json(ApiResponse.ok("MATERIAS_LISTADAS", "Materias obtenidas.", service.listSubjects(), ErrorHandler.requestId(context)));
    }

    public void createSubject(Context context) {
        CreateSubjectRequest request = context.bodyAsClass(CreateSubjectRequest.class);
        validateSubject(request.nombre(), request.nivelIds());
        context.status(HttpStatus.CREATED);
        context.json(ApiResponse.ok(
                "MATERIA_CREADA",
                "Materia creada correctamente.",
                service.createSubject(request.nombre(), request.descripcion(), request.nivelIds()),
                ErrorHandler.requestId(context)
        ));
    }

    public void replaceSubjectLevels(Context context) {
        ReplaceSubjectLevelsRequest request = context.bodyAsClass(ReplaceSubjectLevelsRequest.class);
        validateLevels(request.nivelIds());
        context.json(ApiResponse.ok(
                "MATERIA_NIVELES_ACTUALIZADOS",
                "Niveles de la materia actualizados.",
                service.replaceSubjectLevels(pathId(context), request.nivelIds()),
                ErrorHandler.requestId(context)
        ));
    }

    public void deleteSubject(Context context) {
        service.deleteSubject(pathId(context));
        context.status(HttpStatus.NO_CONTENT);
    }

    public void dashboard(Context context) {
        context.json(ApiResponse.ok("DASHBOARD_OBTENIDO", "Métricas obtenidas.", service.dashboard(), ErrorHandler.requestId(context)));
    }

    private void validateSubject(String name, List<Long> levelIds) {
        new RequestValidator()
                .required("nombre", name)
                .minLength("nombre", name, 2)
                .validate();
        validateLevels(levelIds);
    }

    private void validateLevels(List<Long> levelIds) {
        if (levelIds == null || levelIds.isEmpty()) {
            throw new ApiException(
                    HttpStatus.UNPROCESSABLE_CONTENT,
                    "VALIDACION_FALLIDA",
                    "Revisa los campos enviados.",
                    Map.of("nivelIds", "Debe seleccionar al menos un nivel")
            );
        }
    }

    private long pathId(Context context) {
        try {
            return Long.parseLong(context.pathParam("id"));
        } catch (NumberFormatException exception) {
            throw new ApiException(
                    HttpStatus.UNPROCESSABLE_CONTENT,
                    "VALIDACION_FALLIDA",
                    "Identificador inválido.",
                    Map.of("id", "Debe ser numérico")
            );
        }
    }
}
