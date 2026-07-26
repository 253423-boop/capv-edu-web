package com.capvedu.service;

import com.capvedu.dto.CreatePackageRequest;
import com.capvedu.dto.PackageResponse;
import com.capvedu.dto.PurchaseResponse;
import com.capvedu.dto.ReceiptResponse;
import com.capvedu.dto.UpdatePackageRequest;
import com.capvedu.exception.ApiException;
import com.capvedu.repository.DuplicateNameException;
import com.capvedu.repository.PackageRepository;
import com.capvedu.repository.ReceiptRepository;
import io.javalin.http.HttpStatus;

import java.util.List;
import java.util.Map;

public final class PackageService {
    private final PackageRepository repository;
    private final ReceiptRepository receiptRepository;

    public PackageService(PackageRepository repository) {
        this(repository, null);
    }

    public PackageService(PackageRepository repository, ReceiptRepository receiptRepository) {
        this.repository = repository;
        this.receiptRepository = receiptRepository;
    }

    public List<PackageResponse> listPackages(boolean soloActivos) {
        return repository.listPackages(soloActivos);
    }

    public PackageResponse findPackageById(long id) {
        return repository.findPackageById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "RECURSO_NO_ENCONTRADO", "Paquete no encontrado."));
    }

    public PackageResponse createPackage(CreatePackageRequest request) {
        try {
            return repository.createPackage(
                    request.nombre(),
                    request.descripcion(),
                    request.precio(),
                    request.sesiones(),
                    request.duracionDias()
            );
        } catch (DuplicateNameException exception) {
            throw duplicateName();
        }
    }

    public PackageResponse updatePackage(long id, UpdatePackageRequest request) {
        if (repository.findPackageById(id).isEmpty()) {
            throw notFound();
        }
        try {
            PackageResponse result = repository.updatePackage(
                    id, request.nombre(), request.descripcion(),
                    request.precio(), request.sesiones(), request.duracionDias()
            );
            if (result == null) {
                throw notFound();
            }
            return result;
        } catch (DuplicateNameException exception) {
            throw duplicateName();
        }
    }

    public PackageResponse updatePackageStatus(long id, boolean activo) {
        PackageResponse result = repository.updatePackageStatus(id, activo);
        if (result == null) {
            throw notFound();
        }
        return result;
    }

    public void deletePackage(long id) {
        if (!repository.deletePackage(id)) {
            throw notFound();
        }
    }

    public PurchaseResponse selectPackage(long estudianteId, long paqueteId) {
        PackageResponse pkg = repository.findPackageById(paqueteId)
                .orElseThrow(() -> notFound());
        if (!pkg.activo()) {
            throw new ApiException(
                    HttpStatus.CONFLICT,
                    "PAQUETE_INACTIVO",
                    "El paquete no está disponible actualmente."
            );
        }
        if (repository.findCurrentPurchaseByStudent(estudianteId).isPresent()) {
            throw new ApiException(
                HttpStatus.CONFLICT,
                "COMPRA_PENDIENTE_EXISTENTE",
                "Ya tienes un paquete activo o una compra pendiente. Finalízalo antes de seleccionar otro paquete."
            );
        }
        try {
            return repository.createPurchase(estudianteId, paqueteId, pkg.precio(), pkg.sesiones());
        } catch (IllegalArgumentException exception) {
            throw new ApiException(
                    HttpStatus.CONFLICT,
                    "PAQUETE_NO_DISPONIBLE",
                    "El paquete no está disponible."
            );
        }
    }

    public List<PurchaseResponse> listPurchasesByStudent(long estudianteId) {
        return repository.listPurchasesByStudent(estudianteId);
    }

    public PurchaseResponse findCurrentPurchaseByStudent(long estudianteId) {
        return repository.findLatestPurchaseByStudent(estudianteId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "RECURSO_NO_ENCONTRADO", "No tienes una compra pendiente."));
    }

    public List<ReceiptResponse> listReceiptsByStudent(long estudianteId) {
        if (receiptRepository == null) return List.of();
        return repository.listPurchasesByStudent(estudianteId).stream()
                .flatMap(p -> receiptRepository.listByCompra(p.id()).stream())
                .toList();
    }

    private ApiException notFound() {
        return new ApiException(HttpStatus.NOT_FOUND, "RECURSO_NO_ENCONTRADO", "Paquete no encontrado.");
    }

    private ApiException duplicateName() {
        return new ApiException(
                HttpStatus.CONFLICT,
                "NOMBRE_DUPLICADO",
                "Ya existe un paquete activo con ese nombre.",
                Map.of("nombre", "duplicado")
        );
    }
}
