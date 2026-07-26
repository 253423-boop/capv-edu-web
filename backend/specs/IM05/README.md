# IM05 — Paquetes, transferencias y comprobantes

## Objetivo

Gestionar oferta, selección, compra pendiente, archivo y revisión de pagos.

## Entidades

paquetes, datos_transferencia, compras, comprobantes, saldos_sesion.

## API

`/paquetes`, `/datos-transferencia`, `/comprobantes`.

## Reglas centrales

snapshot de compra, JPG/PNG <=5 MB, aprobación atómica y recarga tras rechazo.

## Dependencias

IM04 y migraciones comerciales.

## Salida verificable

El módulo debe dejar el proyecto ejecutable, con documentación actualizada y `mvn clean test` exitoso.
