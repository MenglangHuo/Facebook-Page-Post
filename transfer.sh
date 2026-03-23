#!/bin/bash

# Load environment variables from .env file if it exists
if [ -f .env ]; then
    export $(cat .env | xargs)
fi

# Configuration
REMOTE_USER=${REMOTE_USER:-"ubuntu"}
REMOTE_HOST=${REMOTE_HOST:-"your-server-ip"}
REMOTE_PATH=${REMOTE_PATH:-"~/facebook-poster"}
IMAGE_NAME=${IMAGE_NAME:-"facebook-page-poster"}
IMAGE_TAG=${IMAGE_TAG:-"latest"}

# Override IMAGE_TAG if an argument is provided
if [ ! -z "$1" ]; then
    IMAGE_TAG=$1
fi

IMAGE_FILE="${IMAGE_NAME}-${IMAGE_TAG}.tar"

# Check if image file exists
if [ ! -f "${IMAGE_FILE}" ]; then
    echo "⚠️  ${IMAGE_FILE} not found, checking for ${IMAGE_NAME}.tar..."
    IMAGE_FILE="${IMAGE_NAME}.tar"
fi

if [ ! -f "${IMAGE_FILE}" ]; then
    echo "❌ Image file not found! Please run ./save-image.sh first."
    exit 1
fi

FILES_TO_TRANSFER="${IMAGE_FILE} docker-compose.yml .env.example deploy.sh"

echo "🚚 Transferring files to ${REMOTE_USER}@${REMOTE_HOST}:${REMOTE_PATH}..."

# Create remote directory
ssh ${REMOTE_USER}@${REMOTE_HOST} "mkdir -p ${REMOTE_PATH}"

# Transfer files
scp ${FILES_TO_TRANSFER} ${REMOTE_USER}@${REMOTE_HOST}:${REMOTE_PATH}/

if [ $? -eq 0 ]; then
    echo "✅ Transfer complete!"
    echo "👉 Now log into your server and run: cd ${REMOTE_PATH} && ./deploy.sh ${IMAGE_TAG}"
else
    echo "❌ Transfer failed!"
    exit 1
fi
