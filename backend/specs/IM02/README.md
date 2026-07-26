# IM02 — Autenticación y autorización

## Objetivo

Implementar registro de estudiantes, login, refresh, recuperación, logout y control por rol.

## Entidades

usuarios, roles, refresh_tokens y password_reset_tokens.

## API

`/auth/*`, `/usuarios/me` y `/usuarios/{id}/estado`.

## Reglas centrales

correo único, contraseña mínima 8, BCrypt, cuenta activa y registro público solo estudiante.

## Dependencias

IM01 y migraciones de seguridad.

## Salida verificable

El módulo debe dejar el proyecto ejecutable, con documentación actualizada y `mvn clean test` exitoso.
