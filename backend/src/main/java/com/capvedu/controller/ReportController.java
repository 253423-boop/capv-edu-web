package com.capvedu.controller;

import com.capvedu.dto.ApiResponse;
import com.capvedu.exception.ErrorHandler;
import com.capvedu.service.ReportService;
import io.javalin.http.Context;

import java.time.Instant;
import java.time.format.DateTimeParseException;

public final class ReportController {
    private final ReportService service;

    public ReportController(ReportService service) {
        this.service = service;
    }

    public void operativos(Context context) {
        context.json(ApiResponse.ok(
                "REPORTE_OPERATIVOS",
                "Reporte operativo obtenido.",
                service.operativos(),
                ErrorHandler.requestId(context)
        ));
    }

    public void summary(Context context) {
        Instant desde = paramInstant(context.queryParam("desde"));
        Instant hasta = paramInstant(context.queryParam("hasta"));
        context.json(ApiResponse.ok(
                "REPORTE_RESUMEN",
                "Resumen de reportes obtenido.",
                service.summary(desde, hasta),
                ErrorHandler.requestId(context)
        ));
    }

    public void demandaMateria(Context context) {
        Instant desde = paramInstant(context.queryParam("desde"));
        Instant hasta = paramInstant(context.queryParam("hasta"));
        context.json(ApiResponse.ok(
                "REPORTE_DEMANDA_MATERIA",
                "Demanda por materia obtenida.",
                service.demandaMateria(desde, hasta),
                ErrorHandler.requestId(context)
        ));
    }

    public void demandaNivel(Context context) {
        Instant desde = paramInstant(context.queryParam("desde"));
        Instant hasta = paramInstant(context.queryParam("hasta"));
        context.json(ApiResponse.ok(
                "REPORTE_DEMANDA_NIVEL",
                "Demanda por nivel obtenida.",
                service.demandaNivel(desde, hasta),
                ErrorHandler.requestId(context)
        ));
    }

    public void horariosSolicitados(Context context) {
        Instant desde = paramInstant(context.queryParam("desde"));
        Instant hasta = paramInstant(context.queryParam("hasta"));
        context.json(ApiResponse.ok(
                "REPORTE_HORARIOS_SOLICITADOS",
                "Horarios más solicitados obtenidos.",
                service.horariosSolicitados(desde, hasta),
                ErrorHandler.requestId(context)
        ));
    }

    public void sesionesDocente(Context context) {
        Instant desde = paramInstant(context.queryParam("desde"));
        Instant hasta = paramInstant(context.queryParam("hasta"));
        context.json(ApiResponse.ok(
                "REPORTE_SESIONES_DOCENTE",
                "Sesiones por docente obtenidas.",
                service.sesionesPorDocente(desde, hasta),
                ErrorHandler.requestId(context)
        ));
    }

    public void docentesCalificados(Context context) {
        Instant desde = paramInstant(context.queryParam("desde"));
        Instant hasta = paramInstant(context.queryParam("hasta"));
        int limite = 10;
        String limiteParam = context.queryParam("limite");
        if (limiteParam != null && !limiteParam.isBlank()) {
            try {
                limite = Integer.parseInt(limiteParam);
            } catch (NumberFormatException ignored) {}
        }
        context.json(ApiResponse.ok(
                "REPORTE_DOCENTES_CALIFICADOS",
                "Docentes mejor calificados obtenidos.",
                service.docentesMejorCalificados(limite, desde, hasta),
                ErrorHandler.requestId(context)
        ));
    }

    public void paquetesSeleccionados(Context context) {
        Instant desde = paramInstant(context.queryParam("desde"));
        Instant hasta = paramInstant(context.queryParam("hasta"));
        context.json(ApiResponse.ok(
                "REPORTE_PAQUETES_SELECCIONADOS",
                "Paquetes más seleccionados obtenidos.",
                service.paquetesMasSeleccionados(desde, hasta),
                ErrorHandler.requestId(context)
        ));
    }

    public void comprobantesEstado(Context context) {
        context.json(ApiResponse.ok(
                "REPORTE_COMPROBANTES_ESTADO",
                "Comprobantes por estado obtenidos.",
                service.comprobantesPorEstado(),
                ErrorHandler.requestId(context)
        ));
    }

    public void reservasEstado(Context context) {
        Instant desde = paramInstant(context.queryParam("desde"));
        Instant hasta = paramInstant(context.queryParam("hasta"));
        context.json(ApiResponse.ok(
                "REPORTE_RESERVAS_ESTADO",
                "Reservas por estado obtenidas.",
                service.reservasPorEstado(desde, hasta),
                ErrorHandler.requestId(context)
        ));
    }

    public void sesionesPeriodo(Context context) {
        Instant desde = paramInstant(context.queryParam("desde"));
        Instant hasta = paramInstant(context.queryParam("hasta"));
        context.json(ApiResponse.ok(
                "REPORTE_SESIONES_PERIODO",
                "Sesiones por periodo obtenidas.",
                service.sesionesPorPeriodo(desde, hasta),
                ErrorHandler.requestId(context)
        ));
    }

    private Instant paramInstant(String value) {
        if (value == null || value.isBlank()) return null;
        try {
            return Instant.parse(value);
        } catch (DateTimeParseException e) {
            return null;
        }
    }
}
