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

OUTPUT_FILE="${IMAGE_NAME}-${IMAGE_TAG}.tar"

echo "📦 Saving Docker image ${IMAGE_NAME}:${IMAGE_TAG} to ${OUTPUT_FILE}..."

# Save the image to a tarball
docker save -o ${OUTPUT_FILE} ${IMAGE_NAME}:${IMAGE_TAG}

if [ $? -eq 0 ]; then
    echo "✅ Image saved successfully to ${OUTPUT_FILE}"
    # Link as the default tar for transfer.sh if needed
    ln -sf ${OUTPUT_FILE} ${IMAGE_NAME}.tar
else
    echo "❌ Failed to save image!"
    exit 1
fi
