# Despliegue en AWS

Arquitectura objetivo:

- Backend: Elastic Beanstalk con JAR ejecutable.
- Base de datos: Amazon RDS for MySQL.
- Comprobantes: Amazon S3 privado.
- Secretos: AWS Secrets Manager o Systems Manager Parameter Store.
- Logs: CloudWatch.
- HTTPS: ACM y un Application Load Balancer.
- Dominio opcional: Route 53.

## 1. Preparar el JAR

```powershell
mvn clean test
mvn clean package
```

Comprueba `target\capv-edu-backend.jar`.

## 1A. Despliegue simple en EC2 con SCP

Si no usas Elastic Beanstalk y vas a ejecutar el JAR directamente en Amazon Linux:

1. Empaqueta localmente:

```powershell
mvn clean package
```

2. Sube el JAR, la plantilla de entorno y el script:

```powershell
scp -i "C:\Users\zejhs\OneDrive\Documentos\CAPVEDU_FINAL\backend\target\llavecapvedu.pem" "target\capv-edu-backend.jar" ec2-user@00.00.00.00:/home/ec2-user/
scp -i "C:\Users\zejhs\OneDrive\Documentos\CAPVEDU_FINAL\backend\target\llavecapvedu.pem" ".env.ec2.example" ec2-user@00.00.00.00:/home/ec2-user/
scp -i "C:\Users\zejhs\OneDrive\Documentos\CAPVEDU_FINAL\backend\target\llavecapvedu.pem" "scripts\run-ec2.sh" ec2-user@00.00.00.00:/home/ec2-user/
```

3. Entra a EC2 y prepara `.env`:

```bash
ssh -i "llavecapvedu.pem" ec2-user@00.00.00.00
cd /home/ec2-user
cp .env.ec2.example .env
chmod 600 .env
nano .env
```

4. Cambia como minimo:

```text
JWT_SECRET=<salida de openssl rand -hex 64>
DB_URL=jdbc:mysql://HOST:3306/capv_edu?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC
DB_USER=<usuario_mysql>
DB_PASSWORD=<password_mysql>
APP_FRONTEND_ORIGINS=<url_del_frontend>
```

Puedes generar `JWT_SECRET` en EC2 con:

```bash
openssl rand -hex 64
```

5. Arranca:

```bash
chmod +x run-ec2.sh
./run-ec2.sh
```

El script falla intencionalmente si falta `.env`, si `JWT_SECRET` no existe o si quedan placeholders `CAMBIA_*`.

Si decides ejecutar sin el script, pasa la ruta absoluta del `.env` para no depender del directorio actual:

```bash
ENV_FILE=/home/ec2-user/.env java -jar /home/ec2-user/capv-edu-backend.jar
```

## 2. Crear RDS

1. Crea MySQL 8.x en subredes privadas.
2. Desactiva acceso público.
3. Permite el puerto 3306 únicamente desde el security group de Elastic Beanstalk.
4. Ejecuta las migraciones de la futura carpeta `data_base/`.
5. Crea un usuario de aplicación con permisos mínimos.

## 3. Crear bucket de comprobantes

1. Crea un bucket separado del frontend.
2. Mantén bloqueado todo acceso público.
3. Activa cifrado predeterminado.
4. Configura ciclo de vida y versionado según la política académica.
5. No uses URLs públicas permanentes.

## 4. Crear secretos

Guarda:

- URL, usuario y contraseña de RDS.
- `JWT_SECRET`.
- Nombre del bucket y prefijo.

No los incluyas en el ZIP ni en Git.

## 5. Rol IAM

El perfil de instancia de Elastic Beanstalk necesita:

- leer los secretos concretos;
- escribir/leer/eliminar objetos solo dentro del prefijo de comprobantes;
- enviar logs a CloudWatch.

No concedas `s3:*` ni `secretsmanager:*` global.

## 6. Elastic Beanstalk

1. Crea una aplicación Java.
2. Selecciona una plataforma Java compatible con JDK 21.
3. Crea un entorno balanceado para producción o single instance para pruebas.
4. Sube el JAR.
5. Configura variables de entorno:

```text
APP_ENV=aws
APP_PORT=5000
APP_BASE_PATH=/api/v1
APP_DEMO_AUTH_ENABLED=false
FILE_STORAGE=s3
AWS_REGION=...
AWS_S3_RECEIPTS_BUCKET=...
DB_URL=jdbc:mysql://HOST_RDS:3306/capv_edu?useSSL=true&serverTimezone=UTC
```

Elastic Beanstalk suele enrutar tráfico a un puerto de aplicación configurado; valida el puerto de la plataforma elegida.

## 7. Salud y logs

Configura la ruta:

```text
/api/v1/health
```

Envía stdout/stderr a CloudWatch y crea alarmas por:

- respuestas 5xx;
- entorno degradado;
- conexiones RDS agotadas;
- latencia;
- uso de CPU y memoria.

## 8. HTTPS

1. Solicita un certificado en ACM.
2. Valídalo por DNS.
3. Asócialo al listener HTTPS del load balancer.
4. Redirige HTTP a HTTPS.
5. Configura el dominio de API en Route 53.

## 9. CORS

En `APP_FRONTEND_ORIGINS` agrega únicamente el dominio CloudFront del frontend y el dominio final.

## 10. Verificación posterior

```powershell
Invoke-RestMethod https://api.tudominio.mx/api/v1/health
```

Después prueba autenticación, autorización, conexión RDS y carga de un archivo de prueba. Elimina cualquier credencial demostrativa antes de producción.
