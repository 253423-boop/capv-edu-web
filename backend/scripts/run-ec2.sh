#!/usr/bin/env bash
set -euo pipefail

APP_DIR="${APP_DIR:-/home/ec2-user}"
JAR_FILE="${JAR_FILE:-capv-edu-backend.jar}"
ENV_FILE="${ENV_FILE:-.env}"

cd "$APP_DIR"

if [[ "$ENV_FILE" = /* ]]; then
  ENV_PATH="$ENV_FILE"
else
  ENV_PATH="$APP_DIR/$ENV_FILE"
fi

if [[ ! -f "$JAR_FILE" ]]; then
  echo "No existe $APP_DIR/$JAR_FILE"
  exit 1
fi

if [[ ! -f "$ENV_PATH" ]]; then
  if [[ -f ".env.ec2.example" ]]; then
    cp ".env.ec2.example" "$ENV_PATH"
    chmod 600 "$ENV_PATH"
    echo "Se creo $ENV_PATH desde .env.ec2.example. Editalo antes de iniciar."
    exit 1
  fi
  echo "No existe $ENV_PATH. Crea el archivo con JWT_SECRET y variables DB."
  exit 1
fi

if grep -q "CAMBIA_" "$ENV_PATH"; then
  echo "$ENV_PATH contiene valores placeholder CAMBIA_*. Editalos antes de iniciar."
  exit 1
fi

if ! grep -q "^JWT_SECRET=.\{32,\}" "$ENV_PATH"; then
  echo "$ENV_PATH no contiene JWT_SECRET valido de al menos 32 caracteres."
  exit 1
fi

mkdir -p uploads logs
export ENV_FILE="$ENV_PATH"
exec java -jar "$JAR_FILE"
