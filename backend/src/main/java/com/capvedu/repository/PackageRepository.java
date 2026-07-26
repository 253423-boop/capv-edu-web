package com.capvedu.repository;

import com.capvedu.dto.PackageResponse;
import com.capvedu.dto.PurchaseResponse;

import java.util.List;
import java.util.Optional;

public interface PackageRepository {
    List<PackageResponse> listPackages(boolean soloActivos);

    Optional<PackageResponse> findPackageById(long id);

    PackageResponse createPackage(String nombre, String descripcion, double precio, int sesiones, int duracionDias);

    PackageResponse updatePackage(long id, String nombre, String descripcion, Double precio, Integer sesiones, Integer duracionDias);

    PackageResponse updatePackageStatus(long id, boolean activo);

    boolean deletePackage(long id);

    PurchaseResponse createPurchase(long estudianteId, long paqueteId, double precioSnapshot, int sesionesSnapshot);

    List<PurchaseResponse> listPurchasesByStudent(long estudianteId);

    Optional<PurchaseResponse> findPurchaseById(long id);

    Optional<PurchaseResponse> findCurrentPurchaseByStudent(long estudianteId);

    Optional<PurchaseResponse> findLatestPurchaseByStudent(long estudianteId);

    PurchaseResponse updatePurchaseStatus(long id, String estado);

    int getStudentSessionBalance(long estudianteId);

    int getAvailableSessionsForPurchase(long compraId);

    void setStudentSessionBalance(long estudianteId, int saldo);

    void addStudentSessionBalance(long estudianteId, int sesiones);

    void setPurchaseSessionBalance(long compraId, long estudianteId, int saldo);
}
