package com.capvedu.controller;

import com.capvedu.dto.ApiResponse;
import com.capvedu.dto.CreateTeacherRequest;
import com.capvedu.dto.UpdateTeacherRequest;
import com.capvedu.exception.ApiException;
import com.capvedu.exception.ErrorHandler;
import com.capvedu.service.TeacherService;
import com.capvedu.util.RequestValidator;
import io.javalin.http.Context;
import io.javalin.http.HttpStatus;

import java.util.Map;

public final class TeacherController {
    private final TeacherService service;

    public TeacherController(TeacherService service) {
        this.service = service;
    }

    public void createTeacher(Context context) {
        CreateTeacherRequest request = context.bodyAsClass(CreateTeacherRequest.class);
        new RequestValidator()
                .required("nombreCompleto", request.nombreCompleto())
                .minLength("nombreCompleto", request.nombreCompleto(), 3)
                .required("correo", request.correo())
                .email("correo", request.correo())
                .required("contrasena", request.contrasena())
                .minLength("contrasena", request.contrasena(), 8)
                .validate();
        service.validateAssignments(request.asignaciones());
        context.status(HttpStatus.CREATED);
        context.json(ApiResponse.ok(
                "DOCENTE_CREADO",
                "Docente creado correctamente.",
                service.createTeacher(request),
                ErrorHandler.requestId(context)
        ));
    }

    public void listTeachers(Context context) {
        String nombre = context.queryParam("nombre");
        int page = pageParam(context, "page", 1);
        int pageSize = pageParam(context, "pageSize", 10);
        context.json(ApiResponse.ok(
                "DOCENTES_LISTADOS",
                "Docentes obtenidos.",
                service.listTeachers(nombre, page, pageSize),
                ErrorHandler.requestId(context)
        ));
    }

    public void findTeacherById(Context context) {
        long id = pathId(context);
        context.json(ApiResponse.ok(
                "DOCENTE_OBTENIDO",
                "Docente obtenido.",
                service.findTeacherById(id),
                ErrorHandler.requestId(context)
        ));
    }

    public void updateTeacher(Context context) {
        long id = pathId(context);
        UpdateTeacherRequest request = context.bodyAsClass(UpdateTeacherRequest.class);
        if (request.nombreCompleto() != null && !request.nombreCompleto().isBlank()) {
            new RequestValidator()
                    .minLength("nombreCompleto", request.nombreCompleto(), 3)
                    .validate();
        }
        context.json(ApiResponse.ok(
                "DOCENTE_ACTUALIZADO",
                "Docente actualizado correctamente.",
                service.updateTeacher(id, request),
                ErrorHandler.requestId(context)
        ));
    }

    private int pageParam(Context context, String param, int defaultValue) {
        String value = context.queryParam(param);
        if (value == null || value.isBlank()) {
            return defaultValue;
        }
        try {
            return Integer.parseInt(value.trim());
        } catch (NumberFormatException exception) {
            return defaultValue;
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
