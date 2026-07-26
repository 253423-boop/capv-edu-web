param(
  [string]$Jar = "target/capv-edu-backend.jar"
)

$ErrorActionPreference = "Stop"

if (-not (Test-Path ".env")) {
  Write-Host "No existe .env. Copiando .env.example..."
  Copy-Item ".env.example" ".env"
  Write-Warning "Edita JWT_SECRET, DB_USER y DB_PASSWORD antes de usar datos reales."
}

if (-not (Test-Path $Jar)) {
  Write-Host "El JAR no existe. Ejecutando mvn clean package..."
  mvn clean package
  if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }
}

java -jar $Jar
