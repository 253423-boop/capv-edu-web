# IM09 — Portal completo del docente

## Objetivo

Asegurar disponibilidad, reservas, control de clase, sesiones y calificaciones propias.

## Entidades

docentes, disponibilidades, reservas, sesiones y calificaciones.

## API

rutas `/docentes/me/*`, `/reservas/me`, `/sesiones/me`, `/calificaciones/me`.

## Reglas centrales

solo bloques y clases propias; aceptación/rechazo restringido al docente asignado.

## Dependencias

IM06 e IM07.

## Salida verificable

El módulo debe dejar el proyecto ejecutable, con documentación actualizada y `mvn clean test` exitoso.
