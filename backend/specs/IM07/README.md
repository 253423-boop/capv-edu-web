# IM07 — Control de clase, calificaciones y reportes

## Objetivo

Iniciar/finalizar sesiones, descontar crédito, calificar y generar reportes reales.

## Entidades

sesiones, reservas, saldos_sesion, calificaciones y vistas de reporte.

## API

`/sesiones/reserva/*`, `/calificaciones` y `/reportes/*`.

## Reglas centrales

inicio solo aceptada, fin solo en curso, descuento al completar y una calificación 1–5.

## Dependencias

IM06.

## Salida verificable

El módulo debe dejar el proyecto ejecutable, con documentación actualizada y `mvn clean test` exitoso.
