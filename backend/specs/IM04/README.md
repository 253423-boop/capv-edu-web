# IM04 — Gestión de estudiantes y docentes

## Objetivo

Administrar perfiles, asignaciones académicas, activación, desactivación y baja lógica.

## Entidades

usuarios, estudiantes, docentes, docente_materia_nivel.

## API

`/estudiantes`, `/docentes` y `/usuarios/{id}/estado`.

## Reglas centrales

solo administrador crea docentes; baja lógica preserva historial.

## Dependencias

IM02 e IM03.

## Salida verificable

El módulo debe dejar el proyecto ejecutable, con documentación actualizada y `mvn clean test` exitoso.
