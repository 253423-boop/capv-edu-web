# Tutorial local de la base de datos — CAPV EDU Web

Este tutorial instala y prepara **MySQL 8.x** en Windows, crea el esquema de CAPV EDU y carga datos demostrativos compatibles con el frontend y el backend del proyecto.

## 1. Archivos incluidos

Ejecuta los archivos en este orden:

1. `01_estructura.sql`: crea la base `capv_edu`, tablas, claves foráneas, índices, restricciones, triggers y vistas de reportes.
2. `02_datos_demo.sql`: vacía las tablas y carga usuarios, catálogos, paquetes, comprobantes, horarios, reservas, sesiones y calificaciones demostrativas.

> `02_datos_demo.sql` es destructivo para los datos. Úsalo únicamente en desarrollo o pruebas.

## 2. Requisitos

Instala:

- MySQL Server 8.x.
- MySQL Workbench.
- Opcionalmente, Visual Studio Code para leer los archivos.

Durante la instalación de MySQL Server:

1. Selecciona una configuración de desarrollo.
2. Conserva el puerto `3306`, salvo que ya esté ocupado.
3. Define una contraseña segura para el usuario administrativo `root`.
4. Configura MySQL como servicio de Windows.
5. Instala MySQL Workbench cuando el instalador lo ofrezca.

No escribas la contraseña administrativa dentro del repositorio.

## 3. Verificar MySQL en Windows

Abre **PowerShell** y ejecuta:

```powershell
mysql --version
Get-Service *MySQL*
```

Si el comando `mysql` no existe, abre **MySQL Command Line Client** o agrega al `PATH` la carpeta `bin` de MySQL, por ejemplo:

```text
C:\Program Files\MySQL\MySQL Server 8.0\bin
```

Para iniciar el servicio cuando esté detenido:

```powershell
Start-Service MySQL80
```

El nombre puede variar. Confírmalo con `Get-Service *MySQL*`.

## 4. Crear la conexión en MySQL Workbench

1. Abre MySQL Workbench.
2. En la pantalla principal, pulsa `+` junto a **MySQL Connections**.
3. Usa estos valores:
   - Connection Name: `CAPV EDU Local`.
   - Hostname: `127.0.0.1`.
   - Port: `3306`.
   - Username: `root`.
4. Pulsa **Test Connection**.
5. Escribe la contraseña administrativa cuando Workbench la solicite.
6. Guarda y abre la conexión.

## 5. Crear la estructura

1. En Workbench, abre **File > Open SQL Script**.
2. Selecciona `01_estructura.sql`.
3. Lee la advertencia del encabezado: el script reconstruye `capv_edu`.
4. Ejecuta todo con el botón del rayo o con `Ctrl + Shift + Enter`.
5. En el panel **Schemas**, pulsa el icono de actualizar.
6. Confirma que aparece `capv_edu`.

Verificación:

```sql
USE capv_edu;
SHOW TABLES;
SELECT * FROM vw_dashboard_administrador;
```

La vista del dashboard regresará ceros hasta cargar los datos demo.

## 6. Cargar los datos demostrativos

1. Abre `02_datos_demo.sql`.
2. Ejecuta todo el archivo.
3. Revisa las consultas de verificación que aparecen al final.

Credenciales demostrativas:

| Rol | Correo | Contraseña |
|---|---|---|
| Administrador | `admin@capvedu.local` | `DemoAdmin123!` |
| Docente principal | `docente@capvedu.local` | `DemoDocente123!` |
| Docente adicional | `carla@capvedu.local` | `DemoCarla123!` |
| Estudiante | `estudiante@capvedu.local` | `DemoEstudiante123!` |

Las contraseñas se almacenan como hashes BCrypt con costo 12. No son contraseñas reales.

## 7. Ejecución alternativa desde PowerShell

Ubícate en la carpeta `data_base`:

```powershell
cd "C:\ruta\del\proyecto\capv-edu-web\data_base"
```

Ejecuta:

```powershell
cmd /c "mysql -u root -p < 01_estructura.sql"
cmd /c "mysql -u root -p capv_edu < 02_datos_demo.sql"
```

Windows solicitará la contraseña. No la escribas directamente en el comando porque quedaría en el historial.

## 8. Crear el usuario de aplicación

Conéctate como `root` y cambia la contraseña de ejemplo antes de ejecutar:

```sql
CREATE USER IF NOT EXISTS 'capv_app'@'%'
IDENTIFIED BY 'CAMBIA_ESTA_CONTRASENA_LARGA_Y_UNICA';

GRANT SELECT, INSERT, UPDATE, DELETE, EXECUTE
ON capv_edu.*
TO 'capv_app'@'%';

FLUSH PRIVILEGES;
SHOW GRANTS FOR 'capv_app'@'%';
```

Este usuario no recibe permisos para crear, alterar o eliminar tablas. Ejecuta cambios de estructura con una cuenta administrativa separada.

Para cambiar una contraseña expuesta accidentalmente:

```sql
ALTER USER 'capv_app'@'%'
IDENTIFIED BY 'OTRA_CONTRASENA_LARGA_Y_UNICA';
```

## 9. Configurar el backend

En el archivo `.env` local del backend usa:

```dotenv
DB_URL=jdbc:mysql://localhost:3306/capv_edu?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC
DB_USER=capv_app
DB_PASSWORD=CAMBIA_ESTA_CONTRASENA_LARGA_Y_UNICA
DB_POOL_MAX=10
DB_POOL_MIN=2
DB_CONNECTION_TIMEOUT_MS=10000
```

Reinicia el backend después de modificar variables. La API verifica la conexión mediante:

```text
GET http://localhost:8080/api/v1/health/ready
```

## 10. Zona horaria

CAPV EDU guarda fechas en UTC. El script ejecuta:

```sql
SET time_zone = '+00:00';
```

El backend también debe usar `serverTimezone=UTC`. La interfaz convierte las fechas a la zona local del usuario.

Comprueba la sesión actual:

```sql
SELECT @@session.time_zone, UTC_TIMESTAMP(6), NOW(6);
```

## 11. Consultas de verificación

```sql
USE capv_edu;

SELECT COUNT(*) AS tablas
FROM information_schema.tables
WHERE table_schema = 'capv_edu' AND table_type = 'BASE TABLE';

SELECT COUNT(*) AS vistas
FROM information_schema.views
WHERE table_schema = 'capv_edu';

SELECT * FROM vw_dashboard_administrador;
SELECT * FROM vw_estudiantes_saldo_total;
SELECT * FROM vw_docentes_resumen;
SELECT * FROM vw_demanda_por_materia;
SELECT * FROM vw_demanda_por_nivel;
SELECT * FROM vw_paquetes_mas_seleccionados;
```

También prueba las restricciones:

```sql
-- Debe fallar porque la puntuación permitida es de 1 a 5.
INSERT INTO calificaciones
  (sesion_id, estudiante_id, docente_id, puntuacion)
VALUES
  (2, 1, 1, 6);
```

Si ejecutaste esa prueba, el error es esperado y no altera los datos.

## 12. Reiniciar los datos demo

Para volver al escenario inicial, ejecuta otra vez:

```text
02_datos_demo.sql
```

No necesitas volver a ejecutar `01_estructura.sql` salvo que quieras reconstruir completamente el esquema.

## 13. Respaldo con MySQL Workbench

1. Abre la conexión local.
2. Ve a **Server > Data Export**.
3. Selecciona `capv_edu`.
4. Elige **Export to Self-Contained File**.
5. Marca la exportación de estructura y datos.
6. Inicia la exportación.

Restauración:

1. Ve a **Server > Data Import**.
2. Selecciona **Import from Self-Contained File**.
3. Elige el archivo `.sql`.
4. Selecciona o crea el esquema destino.
5. Inicia la importación.

## 14. Respaldo desde PowerShell

Crear respaldo:

```powershell
mysqldump -u root -p --single-transaction --routines --triggers --events capv_edu > capv_edu_backup.sql
```

Restaurar:

```powershell
cmd /c "mysql -u root -p capv_edu < capv_edu_backup.sql"
```

Guarda los respaldos fuera del repositorio y evita subirlos a Git si contienen información personal.

## 15. Errores comunes

### `Access denied for user`

- Verifica usuario, contraseña y host.
- Ejecuta `SHOW GRANTS FOR 'capv_app'@'%';`.
- Confirma que el backend usa la contraseña actual.

### `Can't connect to MySQL server` o error 2003

- Confirma que el servicio está iniciado.
- Verifica el puerto `3306`.
- Revisa que otro programa no esté usando el puerto.

```powershell
netstat -ano | findstr :3306
```

### `Unknown database 'capv_edu'`

Ejecuta primero `01_estructura.sql`.

### Error de clave foránea

- Ejecuta los scripts completos y en orden.
- No borres manualmente registros que tengan historial relacionado.
- Usa baja lógica desde la aplicación.

### Error por horario traslapado

El trigger impide que un docente publique bloques superpuestos. Cambia la fecha u hora del nuevo bloque.

### Error al eliminar una disponibilidad

Una disponibilidad con reserva activa no puede eliminarse. Primero debe resolverse la reserva mediante el flujo de la aplicación.

### `Duplicate entry`

Existe un valor que debe ser único, como correo, nombre activo, relación académica o bloque ocupado. Consulta el registro existente antes de insertar otro.

## 16. Referencias oficiales

- MySQL Workbench: exportación e importación de datos.
- MySQL 8.0: respaldo y recuperación.

Consulta la documentación oficial de MySQL cuando la interfaz de Workbench cambie entre versiones.
