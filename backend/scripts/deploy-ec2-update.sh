#!/usr/bin/env bash
set -euo pipefail

APP_DIR="${APP_DIR:-/home/ec2-user}"
JAR_FILE="${JAR_FILE:-capv-edu-backend.jar}"

cd "$APP_DIR"
mv "$JAR_FILE" "$JAR_FILE.previous"
mv "$JAR_FILE.new" "$JAR_FILE"

pid="$(pgrep -f "^java -jar $JAR_FILE$" || true)"
if [[ -n "$pid" ]]; then
  kill "$pid"
fi

mkdir -p logs
nohup env ENV_FILE="$APP_DIR/.env" java -jar "$JAR_FILE" > logs/backend.log 2>&1 < /dev/null &
sleep 3
