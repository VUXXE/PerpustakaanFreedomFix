#!/bin/bash
set -euo pipefail

if docker ps --filter "name=^/perpustakaan-db$" --filter "status=running" -q | grep -q .; then
    echo "Database container 'perpustakaan-db' is already running on localhost:3306."
    exit 0
fi

if docker ps -a --filter "name=^/perpustakaan-db$" -q | grep -q .; then
    echo "Starting existing 'perpustakaan-db' container..."
    docker start perpustakaan-db >/dev/null
    echo "Database is running on localhost:3306 (database: perpustakaan, user: root, password: <empty>)"
    exit 0
fi

echo "Starting Alpine MySQL/MariaDB container..."
export DOCKER_BUILDKIT=0
export COMPOSE_DOCKER_CLI_BUILD=0

if docker compose version >/dev/null 2>&1; then
    docker compose up -d
else
    docker-compose up -d
fi

echo "Database is running on localhost:3306 (database: perpustakaan, user: root, password: <empty>)"
