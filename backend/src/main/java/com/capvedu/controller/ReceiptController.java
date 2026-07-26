package com.capvedu.controller;

import com.capvedu.dto.ApiResponse;
import com.capvedu.dto.ReceiptFileContent;
import com.capvedu.dto.ReceiptReviewRequest;
import com.capvedu.exception.ErrorHandler;
import com.capvedu.model.UserPrincipal;
import com.capvedu.service.ReceiptService;
import io.javalin.http.Context;
import io.javalin.http.HttpStatus;
import io.javalin.http.UploadedFile;

import java.util.Map;

public final class ReceiptController {
    private final ReceiptService service;

    public ReceiptController(ReceiptService service) {
        this.service = service;
    }

    public void upload(Context context) {
        UserPrincipal principal = context.attribute("principal");
        UploadedFile upload = context.uploadedFile("archivo");
        if (upload == null) {
            throw new com.capvedu.exception.ApiException(
                    HttpStatus.UNPROCESSABLE_CONTENT,
                    "VALIDACION_FALLIDA",
                    "Revisa los campos enviados.",
                    Map.of("archivo", "Campo obligatorio")
            );
        }
        var receipt = service.uploadReceipt(
                principal.userId(),
                upload.filename(),
                upload.contentType(),
                upload.size(),
                upload.content()
        );
        context.status(HttpStatus.CREATED);
        context.json(ApiResponse.ok(
                "COMPROBANTE_CARGADO",
                "Comprobante cargado correctamente.",
                receipt,
                ErrorHandler.requestId(context)
        ));
    }

    public void findById(Context context) {
        long id = pathId(context);
        UserPrincipal principal = context.attribute("principal");
        context.json(ApiResponse.ok(
                "COMPROBANTE_OBTENIDO",
                "Comprobante obtenido.",
                service.findReceiptById(id, principal),
                ErrorHandler.requestId(context)
        ));
    }

    public void viewFile(Context context) {
        long id = pathId(context);
        UserPrincipal principal = context.attribute("principal");
        ReceiptFileContent file = service.openReceiptFile(id, principal);
        context.contentType(file.mimeType());
        context.header("Cache-Control", "private, no-store");
        context.header("Content-Disposition", "inline; filename=\"comprobante-" + id + extension(file.mimeType()) + "\"");
        context.header("Content-Length", Long.toString(file.content().length));
        context.result(file.content());
    }

    public void listPending(Context context) {
        context.json(ApiResponse.ok(
                "COMPROBANTES_LISTADOS",
                "Comprobantes pendientes obtenidos.",
                service.listPending(),
                ErrorHandler.requestId(context)
        ));
    }

    public void listAll(Context context) {
        context.json(ApiResponse.ok(
                "COMPROBANTES_LISTADOS",
                "Comprobantes obtenidos.",
                service.listAll(),
                ErrorHandler.requestId(context)
        ));
    }

    public void review(Context context) {
        long id = pathId(context);
        ReceiptReviewRequest request = context.bodyAsClass(ReceiptReviewRequest.class);
        context.json(ApiResponse.ok(
                "COMPROBANTE_REVISADO",
                "Comprobante revisado correctamente.",
                service.reviewReceipt(id, request.estado(), request.motivo()),
                ErrorHandler.requestId(context)
        ));
    }

    private long pathId(Context context) {
        try {
            return Long.parseLong(context.pathParam("id"));
        } catch (NumberFormatException exception) {
            throw new com.capvedu.exception.ApiException(
                    HttpStatus.UNPROCESSABLE_CONTENT,
                    "VALIDACION_FALLIDA",
                    "Identificador inválido.",
                    Map.of("id", "Debe ser numérico")
            );
        }
    }

    private String extension(String mimeType) {
        return "image/png".equals(mimeType) ? ".png" : ".jpg";
    }
}
