# IM06 — Disponibilidad, reservas y sesiones

## Objetivo

Publicar bloques futuros, evitar traslapes y gestionar reservas con concurrencia segura.

## Entidades

disponibilidades, reservas, sesiones, saldos_sesion.

## API

`/disponibilidades`, `/reservas` y `/sesiones`.

## Reglas centrales

sin traslapes, bloque único, paquete activo, saldo disponible y máquina de estados.

## Dependencias

IM03, IM04 e IM05.

## Salida verificable

El módulo debe dejar el proyecto ejecutable, con documentación actualizada y `mvn clean test` exitoso.
