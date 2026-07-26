package com.capvedu.service;

import com.capvedu.dto.ReceiptFileContent;
import com.capvedu.dto.ReceiptResponse;
import com.capvedu.dto.SessionBalanceResponse;
import com.capvedu.exception.ApiException;
import com.capvedu.model.Role;
import com.capvedu.model.UserPrincipal;
import com.capvedu.repository.PackageRepository;
import com.capvedu.repository.ReceiptRepository;
import com.capvedu.storage.FileStorage;
import com.capvedu.storage.StoredFile;
import com.capvedu.util.FileValidation;
import io.javalin.http.HttpStatus;

import java.io.IOException;
import java.io.InputStream;
import java.util.List;
import java.util.Map;

public final class ReceiptService {
    private final ReceiptRepository receiptRepository;
    private final PackageRepository packageRepository;
    private final FileStorage fileStorage;
    private final long maxReceiptBytes;

    public ReceiptService(
            ReceiptRepository receiptRepository,
            PackageRepository packageRepository,
            FileStorage fileStorage,
            long maxReceiptBytes
    ) {
        this.receiptRepository = receiptRepository;
        this.packageRepository = packageRepository;
        this.fileStorage = fileStorage;
        this.maxReceiptBytes = maxReceiptBytes;
    }

    public ReceiptResponse uploadReceipt(long estudianteId, String filename, String contentType, long size, InputStream input) {
        FileValidation.validateReceipt(filename, contentType, size, maxReceiptBytes);

        var purchase = packageRepository.findLatestPurchaseByStudent(estudianteId)
                .orElseThrow(() -> new ApiException(
                        HttpStatus.NOT_FOUND,
                        "RECURSO_NO_ENCONTRADO",
                        "No tienes una compra pendiente para adjuntar comprobante."
                ));
        if (!"pendiente".equals(purchase.estado()) && !"rechazada".equals(purchase.estado())) {
            throw new ApiException(
                    HttpStatus.CONFLICT,
                    "COMPROBANTE_NO_DISPONIBLE",
                    "La compra más reciente no admite un nuevo comprobante."
            );
        }
        if (receiptRepository.listByCompra(purchase.id()).stream()
                .anyMatch(receipt -> "pendiente".equals(receipt.estado()) || "aprobado".equals(receipt.estado()))) {
            throw new ApiException(
                    HttpStatus.CONFLICT,
                    "COMPROBANTE_PENDIENTE_EXISTENTE",
                    "Ya tienes un comprobante en revisión o aprobado para esta compra."
            );
        }

        String ownerKey = "estudiante/" + estudianteId;
        StoredFile stored = fileStorage.save(ownerKey, filename, contentType, size, input);
        ReceiptResponse receipt = receiptRepository.create(
                purchase.id(), stored.storageKey(), stored.originalName(), stored.contentType(), stored.size()
        );
        packageRepository.updatePurchaseStatus(purchase.id(), "en_revision");
        return receipt;
    }

    public ReceiptResponse findReceiptById(long id, UserPrincipal principal) {
        return findAuthorizedReceipt(id, principal);
    }

    public ReceiptFileContent openReceiptFile(long id, UserPrincipal principal) {
        ReceiptResponse receipt = findAuthorizedReceipt(id, principal);
        String storageKey = receiptRepository.findStorageKeyById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "RECURSO_NO_ENCONTRADO", "Comprobante no encontrado."));
        try (InputStream input = fileStorage.open(storageKey)) {
            return new ReceiptFileContent(receipt.mimeType(), input.readAllBytes());
        } catch (IOException exception) {
            throw new IllegalStateException("No fue posible leer el comprobante.", exception);
        }
    }

    public List<ReceiptResponse> listPending() {
        return receiptRepository.listPending();
    }

    public List<ReceiptResponse> listAll() {
        return receiptRepository.listAll();
    }

    public List<ReceiptResponse> listByCompra(long compraId) {
        return receiptRepository.listByCompra(compraId);
    }

    public ReceiptResponse reviewReceipt(long id, String nuevoEstado, String motivo) {
        if (!"aprobado".equals(nuevoEstado) && !"rechazado".equals(nuevoEstado)) {
            throw new ApiException(
                    HttpStatus.UNPROCESSABLE_CONTENT,
                    "VALIDACION_FALLIDA",
                    "Revisa los campos enviados.",
                    Map.of("estado", "Debe ser 'aprobado' o 'rechazado'")
            );
        }
        String motivoRechazo = "rechazado".equals(nuevoEstado) && motivo != null && !motivo.isBlank()
                ? motivo.trim()
                : null;
        ReceiptResponse receipt = receiptRepository.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "RECURSO_NO_ENCONTRADO", "Comprobante no encontrado."));
        if (!"pendiente".equals(receipt.estado())) {
            throw new ApiException(
                    HttpStatus.CONFLICT,
                    "COMPROBANTE_YA_REVISADO",
                    "El comprobante ya fue revisado."
            );
        }
        var purchase = packageRepository.findPurchaseById(receipt.compraId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "RECURSO_NO_ENCONTRADO", "Compra no encontrada."));

        if ("aprobado".equals(nuevoEstado)) {
            packageRepository.setPurchaseSessionBalance(purchase.id(), purchase.estudianteId(), purchase.sesionesSnapshot());
            packageRepository.updatePurchaseStatus(purchase.id(), "activa");
        } else {
            packageRepository.updatePurchaseStatus(purchase.id(), "rechazada");
        }
        return receiptRepository.updateStatus(id, nuevoEstado, motivoRechazo);
    }

    public SessionBalanceResponse getSessionBalance(long estudianteId) {
        int saldo = packageRepository.getStudentSessionBalance(estudianteId);
        return new SessionBalanceResponse(estudianteId, saldo);
    }

    public List<ReceiptResponse> listReceiptsByStudent(long estudianteId) {
        return packageRepository.listPurchasesByStudent(estudianteId).stream()
                .flatMap(p -> receiptRepository.listByCompra(p.id()).stream())
                .toList();
    }

    private ReceiptResponse findAuthorizedReceipt(long id, UserPrincipal principal) {
        ReceiptResponse receipt = receiptRepository.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "RECURSO_NO_ENCONTRADO", "Comprobante no encontrado."));
        if (principal.role() == Role.ADMINISTRADOR) {
            return receipt;
        }
        boolean ownsReceipt = packageRepository.listPurchasesByStudent(principal.userId()).stream()
                .anyMatch(purchase -> purchase.id() == receipt.compraId());
        if (!ownsReceipt) {
            throw new ApiException(HttpStatus.NOT_FOUND, "RECURSO_NO_ENCONTRADO", "Comprobante no encontrado.");
        }
        return receipt;
    }
}
