#!/bin/bash

# Load environment variables from .env file if it exists
if [ -f .env ]; then
    export $(cat .env | xargs)
fi

# Default values
IMAGE_NAME=${IMAGE_NAME:-"facebook-page-poster"}
IMAGE_TAG=${IMAGE_TAG:-"latest"}

# Override IMAGE_TAG if an argument is provided
if [ ! -z "$1" ]; then
    IMAGE_TAG=$1
fi

IMAGE_FILE="${IMAGE_NAME}-${IMAGE_TAG}.tar"

# Check if the specific tag file exists, otherwise try the generic one
if [ ! -f "${IMAGE_FILE}" ]; then
    IMAGE_FILE="${IMAGE_NAME}.tar"
fi

echo "🚀 Deploying ${IMAGE_NAME}:${IMAGE_TAG}..."

# 1. Load the image
if [ -f "${IMAGE_FILE}" ]; then
    echo "📥 Loading image from ${IMAGE_FILE}..."
    docker load -i ${IMAGE_FILE}
else
    echo "⚠️  No image tarball found. Attempting to pull or use existing..."
fi

# 2. Export variables for docker-compose
export IMAGE_NAME=${IMAGE_NAME}
export IMAGE_TAG=${IMAGE_TAG}

# 3. Start with Docker Compose
echo "🆙 Starting containers..."
docker-compose up -d

echo "✅ Deployment complete!"
docker ps | grep ${IMAGE_NAME}
