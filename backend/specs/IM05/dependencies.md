# Dependencias — IM05

## Previas

IM04 y migraciones comerciales.

## Técnicas

- Java 21.
- Javalin 7.
- Jackson.
- HikariCP y MySQL Connector/J.
- JWT y BCrypt cuando el módulo sea privado.
- JUnit y AssertJ.

## Salida consumida por

Los módulos posteriores según `docs/IMPLEMENTATION-ORDER.md`, el frontend mediante `ApiRepository` y la futura base de datos mediante el contrato de tablas.
