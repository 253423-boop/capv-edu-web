# Tutorial AWS de la base de datos — CAPV EDU Web

Este tutorial despliega la base de datos en **Amazon RDS for MySQL** y la conecta con el backend Java alojado en **AWS Elastic Beanstalk**.

## 1. Arquitectura recomendada

- RDS for MySQL en subredes privadas.
- Elastic Beanstalk y RDS dentro de la misma VPC.
- Security Group de RDS con entrada MySQL `3306` únicamente desde el Security Group del backend.
- Credenciales en AWS Secrets Manager o Systems Manager Parameter Store.
- Backups automáticos y snapshots manuales.
- Acceso administrativo temporal y restringido.

No publiques RDS en Internet para producción.

## 2. Preparación

Necesitas:

- Una cuenta de AWS con permisos para RDS, EC2/VPC, Elastic Beanstalk y Secrets Manager.
- La región donde desplegarás el backend.
- Los archivos `01_estructura.sql` y `02_datos_demo.sql`.
- MySQL Workbench o el cliente `mysql`.

Antes de crear recursos, define nombres consistentes:

```text
Base lógica: capv_edu
Instancia RDS: capv-edu-db
Security Group RDS: capv-edu-rds-sg
Usuario de aplicación: capv_app
Puerto: 3306
```

## 3. Crear la instancia RDS

1. Abre la consola de AWS.
2. Entra a **Amazon RDS > Databases > Create database**.
3. Selecciona **Standard create**.
4. Elige **MySQL** y una versión 8.x compatible con tu región.
5. Selecciona una plantilla:
   - **Free tier** o **Dev/Test** para prácticas, cuando esté disponible.
   - **Production** para un entorno real.
6. Define el identificador `capv-edu-db`.
7. Configura el usuario maestro administrativo.
8. Genera o guarda la contraseña con Secrets Manager; no la escribas en archivos del proyecto.
9. En conectividad:
   - Selecciona la misma VPC del entorno Elastic Beanstalk.
   - Usa un DB subnet group con subredes privadas.
   - Selecciona **Public access: No** para producción.
   - Asocia `capv-edu-rds-sg`.
10. En configuración adicional:
    - Initial database name: `capv_edu`.
    - Backup retention: define un periodo acorde al entorno.
    - Activa cifrado para datos en reposo.
    - Activa protección contra eliminación en producción.
11. Crea la instancia y espera el estado **Available**.

Copia estos datos sin copiar la contraseña:

```text
Endpoint: capv-edu-db.xxxxxxxxxxxx.region.rds.amazonaws.com
Port: 3306
Database: capv_edu
```

## 4. Configurar los Security Groups

Identifica el Security Group usado por las instancias del entorno Elastic Beanstalk.

En `capv-edu-rds-sg`, agrega una regla de entrada:

| Tipo | Protocolo | Puerto | Origen |
|---|---|---:|---|
| MySQL/Aurora | TCP | 3306 | Security Group del backend |

No uses `0.0.0.0/0` como origen.

La regla por Security Group permite que nuevas instancias del backend se conecten sin registrar sus direcciones IP individualmente.

## 5. Acceso administrativo temporal

### Opción recomendada: túnel mediante una instancia administrada

Usa una instancia EC2 de administración o AWS Systems Manager dentro de la VPC. Desde ahí ejecuta el cliente MySQL contra el endpoint privado de RDS.

Ejemplo desde una terminal con acceso a la VPC:

```bash
mysql -h ENDPOINT_RDS -P 3306 -u USUARIO_MAESTRO -p
```

### Opción de laboratorio: acceso público temporal

Solo para una práctica controlada:

1. Modifica RDS y activa temporalmente **Public access**.
2. En el Security Group de RDS, permite `3306` únicamente desde **My IP**.
3. Conéctate desde Workbench usando el endpoint de RDS.
4. Ejecuta las migraciones.
5. Elimina inmediatamente la regla de tu IP.
6. Vuelve a configurar **Public access: No**.

Nunca abras MySQL a todo Internet.

## 6. Ejecutar la estructura

Con MySQL Workbench:

1. Crea una conexión al endpoint de RDS.
2. Usa el usuario maestro solo para la preparación inicial.
3. Abre `01_estructura.sql`.
4. Confirma que el esquema destino es `capv_edu`.
5. Ejecuta el archivo completo.
6. Actualiza el panel **Schemas**.

Desde un cliente dentro de la VPC:

```bash
mysql -h ENDPOINT_RDS -P 3306 -u USUARIO_MAESTRO -p < 01_estructura.sql
```

## 7. Cargar datos demo

Solo en un entorno de desarrollo o pruebas:

```bash
mysql -h ENDPOINT_RDS -P 3306 -u USUARIO_MAESTRO -p capv_edu < 02_datos_demo.sql
```

No ejecutes `02_datos_demo.sql` en producción porque vacía las tablas.

## 8. Crear el usuario de aplicación

Conéctate con el usuario maestro y ejecuta, sustituyendo la contraseña:

```sql
CREATE USER IF NOT EXISTS 'capv_app'@'%'
IDENTIFIED BY 'CONTRASENA_GENERADA_Y_GUARDADA_EN_SECRETS_MANAGER';

GRANT SELECT, INSERT, UPDATE, DELETE, EXECUTE
ON capv_edu.*
TO 'capv_app'@'%';

FLUSH PRIVILEGES;
SHOW GRANTS FOR 'capv_app'@'%';
```

El host `%` permite conexiones desde las instancias privadas del backend. La restricción de red real la impone el Security Group de RDS.

No uses el usuario maestro desde la aplicación.

## 9. Guardar secretos

En AWS Secrets Manager crea un secreto con valores equivalentes a:

```json
{
  "username": "capv_app",
  "password": "VALOR_SEGURO",
  "host": "ENDPOINT_RDS",
  "port": 3306,
  "dbname": "capv_edu"
}
```

No guardes ese JSON real en Git.

El rol IAM del backend debe recibir únicamente permiso de lectura sobre el secreto específico que utiliza.

## 10. Variables del backend

Configura en Elastic Beanstalk:

```dotenv
DB_URL=jdbc:mysql://ENDPOINT_RDS:3306/capv_edu?useSSL=true&serverTimezone=UTC
DB_USER=capv_app
DB_PASSWORD=VALOR_OBTENIDO_DE_FORMA_SEGURA
DB_POOL_MAX=10
DB_POOL_MIN=2
DB_CONNECTION_TIMEOUT_MS=10000
```

Para un entorno más avanzado, adapta el backend para leer el secreto en tiempo de ejecución en lugar de copiar la contraseña como variable de entorno.

## 11. Verificar la conexión

Desde el backend desplegado consulta:

```text
GET /api/v1/health/ready
```

También puedes ejecutar desde una terminal con acceso a la VPC:

```bash
mysql -h ENDPOINT_RDS -P 3306 -u capv_app -p -e "SELECT 1; SELECT * FROM capv_edu.vw_dashboard_administrador;"
```

## 12. Verificar la seguridad

Comprueba:

- RDS no es público en producción.
- El Security Group de RDS solo acepta `3306` desde el Security Group del backend.
- El backend no usa el usuario maestro.
- No hay contraseñas en el repositorio.
- Los snapshots no son públicos.
- El cifrado está habilitado.
- Los logs de la aplicación no imprimen contraseñas, hashes o tokens.

## 13. Backups automáticos

En la configuración de RDS:

1. Define el periodo de retención de backups.
2. Selecciona una ventana de backup de baja actividad.
3. Conserva el registro de cambios necesario para restauración a un punto en el tiempo.
4. Revisa periódicamente que los backups se estén creando.

Los backups automáticos permiten restaurar dentro del periodo de retención configurado.

## 14. Crear un snapshot manual

1. Abre **RDS > Databases**.
2. Selecciona `capv-edu-db`.
3. Abre **Actions > Take snapshot**.
4. Usa un nombre como:

```text
capv-edu-antes-version-2026-07-11
```

5. Espera el estado **Available**.

Crea un snapshot antes de cambios importantes de estructura.

## 15. Restaurar un snapshot

1. Abre **RDS > Snapshots**.
2. Selecciona el snapshot.
3. Pulsa **Actions > Restore snapshot**.
4. Define un nuevo identificador de instancia.
5. Asigna VPC, subredes y Security Groups correctos.
6. Espera a que la nueva instancia esté disponible.
7. Copia el nuevo endpoint.
8. Actualiza `DB_URL` del backend.
9. Prueba `/api/v1/health/ready` antes de retirar la instancia anterior.

La restauración crea una nueva instancia; no reemplaza silenciosamente la original.

## 16. Actualizar la estructura en futuras versiones

Este paquete usa un único archivo de estructura porque la entrega solicitada contiene solo cuatro archivos. Para una evolución productiva:

1. No vuelvas a ejecutar el script destructivo completo.
2. Crea archivos incrementales versionados, por ejemplo `V002__agregar_indice.sql`.
3. Prueba cada cambio en un entorno de pruebas.
4. Crea un snapshot antes de aplicarlo en producción.
5. Ejecuta el cambio con una cuenta de migración, no con `capv_app`.
6. Verifica endpoints y reportes después de la actualización.

## 17. Errores comunes

### Tiempo de espera al conectar

- Revisa que Elastic Beanstalk y RDS estén en la misma VPC o tengan enrutamiento válido.
- Confirma la regla de entrada `3306` desde el Security Group correcto.
- Verifica endpoint y puerto.

### `Access denied for user`

- Revisa el secreto y las variables del backend.
- Confirma `SHOW GRANTS FOR 'capv_app'@'%';`.
- Rota la contraseña si pudo quedar expuesta.

### Conecta desde Workbench pero no desde el backend

- Probablemente Workbench usa una regla temporal por IP, pero el Security Group del backend no está autorizado.
- Agrega como origen el Security Group de Elastic Beanstalk, no una IP de instancia.

### El backend conecta pero `/health/ready` falla

- Verifica que `capv_edu` exista.
- Ejecuta `01_estructura.sql`.
- Confirma que `capv_app` tenga permisos sobre el esquema.

### Error al ejecutar triggers

- Ejecuta la estructura con el usuario maestro o una cuenta con permiso `TRIGGER`.
- No intentes crear triggers con el usuario limitado de la aplicación.

## 18. Eliminación segura de un entorno de práctica

1. Crea un snapshot final si necesitas conservar la información.
2. Desconecta el backend.
3. Elimina la instancia RDS.
4. Revisa si AWS conservará un snapshot final.
5. Elimina secretos que ya no se utilicen.
6. Revisa Security Groups y reglas temporales.

## 19. Referencias oficiales

- Amazon RDS for MySQL: creación, conexión y seguridad en VPC.
- Amazon RDS: backups automáticos, snapshots y restauración.
- MySQL Workbench: importación y exportación de SQL.

Las etiquetas exactas de la consola pueden cambiar; conserva los principios de red privada, privilegios mínimos y secretos fuera del código.
