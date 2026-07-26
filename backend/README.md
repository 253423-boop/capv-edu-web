# CAPV EDU Backend

API REST de **CAPV EDU Web** construida con Java, Javalin y Maven. Esta carpeta es la segunda entrega del repositorio Spec-Driven Development.

## Qué incluye

- Prefijo API: `/api/v1`.
- Roles: `ADMINISTRADOR`, `DOCENTE`, `ESTUDIANTE`.
- Health check, autenticación, perfil autenticado, catálogos académicos, dashboard, gestión de estudiantes y docentes operativos.
- 63 contratos de dominio registrados para estudiantes, docentes, catálogos, paquetes, comprobantes, disponibilidad, reservas, sesiones, calificaciones y reportes.
- JWT, BCrypt, manejo uniforme de errores, request ID y CORS.
- HikariCP preparado para MySQL.
- Adaptadores de comprobantes para disco local y Amazon S3.
- OpenAPI, matrices, decisiones, pruebas y 13 módulos de especificación.

## Estado inicial

El starter puede ejecutarse antes de crear la base de datos. Cuando `DB_PASSWORD` está vacío, el health check informa `database: no_configurada` y autenticación usa un repositorio en memoria con usuarios demo opcionales. Los endpoints de negocio todavía no conectados a repositorios devuelven:

```json
{
  "success": false,
  "code": "ENDPOINT_EN_IMPLEMENTACION",
  "message": "El contrato está definido y la implementación corresponde al módulo IMxx."
}
```

No se trata de una API de producción terminada; es una base ejecutable y trazable para que el agente implemente cada módulo sin inventar requisitos.

## Requisitos

- JDK 17 o superior.
- Apache Maven 3.9 o superior.
- MySQL 8.x cuando se integre `data_base/`.

## Inicio rápido

```powershell
Copy-Item .env.example .env
# Edita JWT_SECRET con al menos 32 caracteres.
mvn clean test
mvn clean package
java -jar target/capv-edu-backend.jar
```

Verifica:

```powershell
Invoke-RestMethod http://localhost:8080/api/v1/health
```

## Despliegue EC2 por SCP

Para Amazon Linux con ejecucion directa por SSH/SCP usa:

- `.env.ec2.example`: plantilla de variables para copiar como `.env` en `/home/ec2-user`.
- `scripts/run-ec2.sh`: valida que exista `.env`, que `JWT_SECRET` no sea placeholder y arranca el JAR.

En EC2, genera el secreto con:

```bash
openssl rand -hex 64
```

Sube los archivos junto al JAR y edita `.env` en la instancia. No subas ni compartas `.env`.

Si arrancas manualmente sin `scripts/run-ec2.sh`, usa:

```bash
ENV_FILE=/home/ec2-user/.env java -jar /home/ec2-user/capv-edu-backend.jar
```

Así el backend lee el `.env` correcto aunque ejecutes el comando desde otro directorio.

## Credenciales demo

Disponibles únicamente con `APP_DEMO_AUTH_ENABLED=true` y `DB_PASSWORD` vacío.

| Rol | Correo | Contraseña |
|---|---|---|
| Administrador | `admin@capvedu.local` | `DemoAdmin123!` |
| Docente | `docente@capvedu.local` | `DemoDocente123!` |
| Estudiante | `estudiante@capvedu.local` | `DemoEstudiante123!` |

Las contraseñas se convierten a BCrypt al iniciar; no se almacenan en texto plano. Con MySQL configurado, autenticación usa las tablas `usuarios`, `roles`, `refresh_tokens` y `password_reset_tokens`.

## Estructura

```text
backend/
├── pom.xml
├── README.md
├── TUTORIAL-LOCAL.md
├── TUTORIAL-AWS.md
├── docs/
├── specs/
├── scripts/
├── src/main/java/com/capvedu/
├── src/main/resources/
├── src/test/java/com/capvedu/
└── uploads/
```

## Flujo de integración

1. Implementar la entrega `data_base/`.
2. Ejecutar migraciones y seeds.
3. Sustituir `DemoAuthService` por repositorios JDBC.
4. Implementar los endpoints siguiendo `specs/IMxx/tasks.md`.
5. Configurar el frontend con `DATA_SOURCE = "api"` y `API_BASE_URL=http://localhost:8080/api/v1`.
6. Ejecutar pruebas de IM10 e IM12.

Consulta primero `docs/IMPLEMENTATION-ORDER.md`.
