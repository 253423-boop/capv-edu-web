# IM08 — Portal completo del estudiante

## Objetivo

Asegurar que todos los flujos y estados del portal estudiante tengan contratos y permisos.

## Entidades

compras, comprobantes, saldos, reservas, sesiones, calificaciones y auditoría.

## API

rutas `/estudiantes/me/*`, `/reservas/me`, `/sesiones/me`, `/calificaciones/me`.

## Reglas centrales

solo datos propios, estados vacíos válidos y respuestas listas para el frontend.

## Dependencias

IM05, IM06 e IM07.

## Salida verificable

El módulo debe dejar el proyecto ejecutable, con documentación actualizada y `mvn clean test` exitoso.
