package com.capvedu.repository;

import com.capvedu.dto.PackageResponse;
import com.capvedu.dto.PurchaseResponse;

import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

public final class InMemoryPackageRepository implements PackageRepository {
    private final AtomicLong packageSequence = new AtomicLong(0);
    private final AtomicLong purchaseSequence = new AtomicLong(0);
    private final Map<Long, PackageRecord> packages = new ConcurrentHashMap<>();
    private final Map<Long, PurchaseRecord> purchases = new ConcurrentHashMap<>();
    private final Map<Long, Integer> sessionBalances = new ConcurrentHashMap<>();

    public InMemoryPackageRepository(boolean seedDemoData) {
        if (seedDemoData) {
            createPackage("Basico", "1 sesion por semana", 299.0, 4, 30);
            createPackage("Estandar", "2 sesiones por semana", 499.0, 8, 30);
            createPackage("Premium", "3 sesiones por semana", 799.0, 12, 30);
            long purchaseId = purchaseSequence.incrementAndGet();
            PurchaseRecord seedPurchase = new PurchaseRecord(
                    purchaseId, 3L, 1L, "Basico", 299.0, 10, "activa", Instant.now()
            );
            purchases.put(purchaseId, seedPurchase);
            sessionBalances.put(3L, 10);
        }
    }

    @Override
    public List<PackageResponse> listPackages(boolean soloActivos) {
        return packages.values().stream()
                .filter(p -> !soloActivos || p.activo())
                .filter(p -> p.eliminadoEn() == null)
                .sorted(Comparator.comparing(PackageRecord::nombre))
                .map(this::toResponse)
                .toList();
    }

    @Override
    public Optional<PackageResponse> findPackageById(long id) {
        PackageRecord p = packages.get(id);
        if (p == null || p.eliminadoEn() != null) {
            return Optional.empty();
        }
        return Optional.of(toResponse(p));
    }

    @Override
    public synchronized PackageResponse createPackage(String nombre, String descripcion, double precio, int sesiones, int duracionDias) {
        validateUniqueName(nombre, -1);
        long id = packageSequence.incrementAndGet();
        PackageRecord record = new PackageRecord(id, nombre.trim(), clean(descripcion), precio, sesiones, duracionDias, true, null);
        packages.put(id, record);
        return toResponse(record);
    }

    @Override
    public synchronized PackageResponse updatePackage(long id, String nombre, String descripcion, Double precio, Integer sesiones, Integer duracionDias) {
        PackageRecord current = packages.get(id);
        if (current == null || current.eliminadoEn() != null) {
            return null;
        }
        if (nombre != null) {
            validateUniqueName(nombre, id);
        }
        PackageRecord updated = new PackageRecord(
                id,
                nombre != null ? nombre.trim() : current.nombre(),
                descripcion != null ? clean(descripcion) : current.descripcion(),
                precio != null ? precio : current.precio(),
                sesiones != null ? sesiones : current.sesiones(),
                duracionDias != null ? duracionDias : current.duracionDias(),
                current.activo(),
                current.eliminadoEn()
        );
        packages.put(id, updated);
        return toResponse(updated);
    }

    @Override
    public synchronized PackageResponse updatePackageStatus(long id, boolean activo) {
        PackageRecord current = packages.get(id);
        if (current == null || current.eliminadoEn() != null) {
            return null;
        }
        PackageRecord updated = new PackageRecord(
                id, current.nombre(), current.descripcion(), current.precio(),
                current.sesiones(), current.duracionDias(), activo, current.eliminadoEn()
        );
        packages.put(id, updated);
        return toResponse(updated);
    }

    @Override
    public synchronized boolean deletePackage(long id) {
        PackageRecord current = packages.get(id);
        if (current == null || current.eliminadoEn() != null) {
            return false;
        }
        packages.put(id, new PackageRecord(
                id, current.nombre(), current.descripcion(), current.precio(),
                current.sesiones(), current.duracionDias(), false, Instant.now()
        ));
        return true;
    }

    @Override
    public synchronized PurchaseResponse createPurchase(long estudianteId, long paqueteId, double precioSnapshot, int sesionesSnapshot) {
        PackageRecord pkg = packages.get(paqueteId);
        if (pkg == null || !pkg.activo() || pkg.eliminadoEn() != null) {
            throw new IllegalArgumentException("Paquete no disponible");
        }
        long id = purchaseSequence.incrementAndGet();
        PurchaseRecord record = new PurchaseRecord(id, estudianteId, paqueteId, pkg.nombre(), precioSnapshot, sesionesSnapshot, "pendiente", Instant.now());
        purchases.put(id, record);
        return toPurchaseResponse(record);
    }

    @Override
    public List<PurchaseResponse> listPurchasesByStudent(long estudianteId) {
        return purchases.values().stream()
                .filter(p -> p.estudianteId() == estudianteId)
                .sorted(Comparator.comparing(PurchaseRecord::creadoEn).reversed())
                .map(this::toPurchaseResponse)
                .toList();
    }

    @Override
    public Optional<PurchaseResponse> findPurchaseById(long id) {
        return Optional.ofNullable(purchases.get(id)).map(this::toPurchaseResponse);
    }

    @Override
    public Optional<PurchaseResponse> findCurrentPurchaseByStudent(long estudianteId) {
        return purchases.values().stream()
                .filter(p -> p.estudianteId() == estudianteId && (
                        "pendiente".equals(p.estado())
                                || "en_revision".equals(p.estado())
                                || "activa".equals(p.estado())
                ))
                .max(Comparator.comparing(PurchaseRecord::creadoEn))
                .map(this::toPurchaseResponse);
    }

    @Override
    public Optional<PurchaseResponse> findLatestPurchaseByStudent(long estudianteId) {
        return purchases.values().stream()
                .filter(p -> p.estudianteId() == estudianteId)
                .max(Comparator.comparing(PurchaseRecord::creadoEn))
                .map(this::toPurchaseResponse);
    }

    @Override
    public synchronized PurchaseResponse updatePurchaseStatus(long id, String estado) {
        PurchaseRecord current = purchases.get(id);
        if (current == null) {
            return null;
        }
        PurchaseRecord updated = new PurchaseRecord(
                current.id(), current.estudianteId(), current.paqueteId(), current.paqueteNombre(),
                current.precioSnapshot(), current.sesionesSnapshot(), estado, current.creadoEn()
        );
        purchases.put(id, updated);
        return toPurchaseResponse(updated);
    }

    @Override
    public int getStudentSessionBalance(long estudianteId) {
        return sessionBalances.getOrDefault(estudianteId, 0);
    }

    @Override
    public int getAvailableSessionsForPurchase(long compraId) {
        PurchaseRecord purchase = purchases.get(compraId);
        return purchase == null ? 0 : getStudentSessionBalance(purchase.estudianteId());
    }

    @Override
    public void setStudentSessionBalance(long estudianteId, int saldo) {
        sessionBalances.put(estudianteId, Math.max(0, saldo));
    }

    @Override
    public void addStudentSessionBalance(long estudianteId, int sesiones) {
        sessionBalances.merge(estudianteId, sesiones, Integer::sum);
    }

    @Override
    public void setPurchaseSessionBalance(long compraId, long estudianteId, int saldo) {
        sessionBalances.put(estudianteId, Math.max(0, saldo));
    }

    private void validateUniqueName(String name, long excludeId) {
        String normalized = name == null ? "" : name.trim().toLowerCase(Locale.ROOT);
        boolean exists = packages.values().stream()
                .filter(p -> p.eliminadoEn() == null)
                .filter(p -> p.id() != excludeId)
                .anyMatch(p -> p.nombre().toLowerCase(Locale.ROOT).equals(normalized));
        if (exists) {
            throw new DuplicateNameException(name);
        }
    }

    private PackageResponse toResponse(PackageRecord p) {
        return new PackageResponse(p.id(), p.nombre(), p.descripcion(), p.precio(), p.sesiones(), p.duracionDias(), p.activo());
    }

    private PurchaseResponse toPurchaseResponse(PurchaseRecord p) {
        String estado = "en_revision".equals(p.estado()) ? "pendiente" : p.estado();
        return new PurchaseResponse(p.id(), p.estudianteId(), p.paqueteId(), p.paqueteNombre(), p.precioSnapshot(), p.sesionesSnapshot(), estado, p.creadoEn());
    }

    private String clean(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private record PackageRecord(long id, String nombre, String descripcion, double precio, int sesiones, int duracionDias, boolean activo, Instant eliminadoEn) {}
    private record PurchaseRecord(long id, long estudianteId, long paqueteId, String paqueteNombre, double precioSnapshot, int sesionesSnapshot, String estado, Instant creadoEn) {}
}
