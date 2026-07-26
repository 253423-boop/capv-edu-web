# Tutorial local para Windows

## 1. Instalar Java 21

1. Descarga un JDK 21 para Windows x64.
2. Instálalo, por ejemplo en `C:\Program Files\Java\jdk-21`.
3. Abre **Configuración avanzada del sistema > Variables de entorno**.
4. Crea `JAVA_HOME` con la ruta del JDK.
5. Edita `Path` y agrega `%JAVA_HOME%\bin`.
6. Cierra y abre PowerShell.

Verifica:

```powershell
java -version
javac -version
```

Ambos deben indicar versión 21.

## 2. Instalar Apache Maven

1. Descarga el archivo binario ZIP de Maven 3.9.x.
2. Descomprímelo en `C:\Program Files\Apache\maven`.
3. Crea `MAVEN_HOME` apuntando a esa carpeta.
4. Agrega `%MAVEN_HOME%\bin` a `Path`.
5. Abre una nueva PowerShell.

```powershell
mvn -version
```

Debe mostrar Maven y el JDK 21.

## 3. Abrir el proyecto

```powershell
cd C:\ruta\capv-edu-web\backend
code .
```

## 4. Configurar `.env`

```powershell
Copy-Item .env.example .env
```

Abre `.env` y cambia al menos:

```env
JWT_SECRET=una-cadena-aleatoria-muy-larga-de-minimo-32-caracteres
APP_DEMO_AUTH_ENABLED=true
```

Para ejecutar sin MySQL durante la primera revisión, deja:

```env
DB_PASSWORD=
```

Para integrar MySQL:

```env
DB_URL=jdbc:mysql://localhost:3306/capv_edu?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC
DB_USER=capv_app
DB_PASSWORD=tu_contrasena_local
```

## 5. Descargar dependencias y probar

```powershell
mvn clean test
```

La primera ejecución tarda porque Maven descarga dependencias.

## 6. Generar el JAR

```powershell
mvn clean package
```

Debe aparecer:

```text
target\capv-edu-backend.jar
```

## 7. Ejecutar

```powershell
java -jar target\capv-edu-backend.jar
```

No cierres esa terminal.

## 8. Verificar salud

En otra PowerShell:

```powershell
Invoke-RestMethod http://localhost:8080/api/v1/health | ConvertTo-Json -Depth 10
```

## 9. Probar login

```powershell
.\scripts\demo-login.ps1
```

Copia `data.accessToken` y úsalo así:

```powershell
$headers = @{ Authorization = "Bearer TU_TOKEN" }
Invoke-RestMethod http://localhost:8080/api/v1/niveles -Headers $headers
```

Mientras IM03 no esté implementado, la ruta responderá 501 con el módulo responsable.

## 10. Conectar el frontend

En la configuración del frontend:

```js
DATA_SOURCE = "api";
API_BASE_URL = "http://localhost:8080/api/v1";
```

El origen usado por Live Server debe aparecer en `APP_FRONTEND_ORIGINS`.

## Problemas frecuentes

### `java` no se reconoce

Revisa `JAVA_HOME`, `Path` y abre una terminal nueva.

### `mvn` no se reconoce

Revisa `MAVEN_HOME` y `%MAVEN_HOME%\bin`.

### `UnsupportedClassVersionError`

Maven o Java están usando un JDK anterior. Ejecuta `mvn -version`.

### Puerto 8080 ocupado

```powershell
netstat -ano | findstr :8080
taskkill /PID NUMERO /F
```

O cambia `APP_PORT`.

### No conecta a MySQL

Comprueba servicio, puerto 3306, nombre de base, usuario, contraseña y permisos. Usa `GET /health` para ver el estado.

### CORS

Añade exactamente el origen del frontend a `APP_FRONTEND_ORIGINS`, sin diagonal final.

### `JWT_SECRET debe contener al menos 32 caracteres`

Edita `.env` y coloca una cadena más larga.
