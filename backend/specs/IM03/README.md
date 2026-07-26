# IM03 — Dashboard y catálogos administrativos

## Objetivo

Implementar niveles, materias, relaciones y métricas del dashboard.

## Entidades

niveles, materias, materia_nivel.

## API

`/niveles`, `/materias` y `/reportes/dashboard`.

## Reglas centrales

nombres únicos normalizados, relación N:M y métricas calculadas.

## Dependencias

IM02 y migraciones académicas.

## Salida verificable

El módulo debe dejar el proyecto ejecutable, con documentación actualizada y `mvn clean test` exitoso.
