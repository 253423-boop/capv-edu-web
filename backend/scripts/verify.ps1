$ErrorActionPreference = "Stop"

Write-Host "1/4 Verificando Java"
java -version
if ($LASTEXITCODE -ne 0) { throw "Java no está disponible." }

Write-Host "2/4 Verificando Maven"
mvn -version
if ($LASTEXITCODE -ne 0) { throw "Maven no está disponible." }

Write-Host "3/4 Ejecutando pruebas"
mvn clean test
if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }

Write-Host "4/4 Generando JAR ejecutable"
mvn clean package -DskipTests
if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }

Write-Host "Correcto: target/capv-edu-backend.jar"
