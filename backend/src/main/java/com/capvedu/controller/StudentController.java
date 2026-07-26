package com.capvedu.controller;

import com.capvedu.dto.ApiResponse;
import com.capvedu.dto.StudentListResponse;
import com.capvedu.dto.UpdateStudentRequest;
import com.capvedu.exception.ApiException;
import com.capvedu.exception.ErrorHandler;
import com.capvedu.service.StudentService;
import com.capvedu.util.RequestValidator;
import io.javalin.http.Context;
import io.javalin.http.HttpStatus;

import java.util.Map;

public final class StudentController {
    private final StudentService service;

    public StudentController(StudentService service) {
        this.service = service;
    }

    public void listStudents(Context context) {
        String nombre = context.queryParam("nombre");
        String correo = context.queryParam("correo");
        String estado = context.queryParam("estado");
        int page = pageParam(context, "page", 1);
        int pageSize = pageParam(context, "pageSize", 10);
        context.json(ApiResponse.ok(
                "ESTUDIANTES_LISTADOS",
                "Estudiantes obtenidos.",
                service.listStudents(nombre, correo, estado, page, pageSize),
                ErrorHandler.requestId(context)
        ));
    }

    public void findStudentById(Context context) {
        long id = pathId(context);
        StudentListResponse student = service.findStudentById(id);
        if (student == null) {
            throw new ApiException(HttpStatus.NOT_FOUND, "RECURSO_NO_ENCONTRADO", "Estudiante no encontrado.");
        }
        context.json(ApiResponse.ok(
                "ESTUDIANTE_OBTENIDO",
                "Estudiante obtenido.",
                student,
                ErrorHandler.requestId(context)
        ));
    }

    public void updateStudent(Context context) {
        long id = pathId(context);
        UpdateStudentRequest request = context.bodyAsClass(UpdateStudentRequest.class);
        if (request.nombreCompleto() != null && !request.nombreCompleto().isBlank()) {
            new RequestValidator()
                    .minLength("nombreCompleto", request.nombreCompleto(), 3)
                    .validate();
        }
        context.json(ApiResponse.ok(
                "ESTUDIANTE_ACTUALIZADO",
                "Estudiante actualizado correctamente.",
                service.updateStudent(id, request),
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
