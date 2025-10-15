#!/bin/bash

# Build script for creating Docker image with current user's UID and GID
# This ensures the container runs with the same user permissions as the host

# Get current user's UID and GID
CURRENT_UID=$(id -u)
CURRENT_GID=$(id -g)

# Export CURRENT_USER environment variable in format uid:gid
export CURRENT_USER="${CURRENT_UID}:${CURRENT_GID}"

echo "Building Docker image with CURRENT_USER=${CURRENT_USER}"
echo "UID: ${CURRENT_UID}"
echo "GID: ${CURRENT_GID}"

# Build the Docker image
docker build --build-arg CURRENT_USER="${CURRENT_USER}" -t todo-app:latest .

echo "Build complete!"
echo "Image: todo-app:latest"
echo "User: ${CURRENT_USER}"
