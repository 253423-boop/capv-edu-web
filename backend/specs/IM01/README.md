# IM01 — Estructura base y plataforma HTTP

## Objetivo

Levantar una API ejecutable con configuración, health, respuestas uniformes, logs y manejo de errores.

## Entidades

configuración, auditoría técnica y conexión MySQL.

## API

GET `/health`, `/health/live`, `/health/ready`.

## Reglas centrales

request ID, CORS limitado, sin secretos en repositorio y errores sin trazas internas.

## Dependencias

IM00.

## Salida verificable

El módulo debe dejar el proyecto ejecutable, con documentación actualizada y `mvn clean test` exitoso.
