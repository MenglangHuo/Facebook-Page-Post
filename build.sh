#!/bin/bash

# Load environment variables from .env file if it exists
if [ -f .env ]; then
    export $(cat .env | xargs)
fi

# Default values if not set in .env
IMAGE_NAME=${IMAGE_NAME:-"facebook-page-poster"}
IMAGE_TAG=${IMAGE_TAG:-"latest"}

# Override IMAGE_TAG if an argument is provided
if [ ! -z "$1" ]; then
    IMAGE_TAG=$1
fi

echo "🚀 Building Docker image: ${IMAGE_NAME}:${IMAGE_TAG}..."

# Build the image using Jib
# We pass the image name and tag to Jib via system properties
sh ./gradlew jibDockerBuild -Djib.to.image=${IMAGE_NAME}:${IMAGE_TAG}

if [ $? -eq 0 ]; then
    echo "✅ Image built successfully: ${IMAGE_NAME}:${IMAGE_TAG}"
else
    echo "❌ Build failed!"
    exit 1
fi
