#!/bin/bash
set -euo pipefail

echo "Starting Alpine MySQL/MariaDB container..."
export DOCKER_BUILDKIT=0
export COMPOSE_DOCKER_CLI_BUILD=0

if docker compose version >/dev/null 2>&1; then
    docker compose up -d
else
    docker-compose up -d
fi

echo "Database is running on localhost:3306 (database: perpustakaan, user: root, password: <empty>)"
