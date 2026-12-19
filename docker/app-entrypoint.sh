#!/bin/sh
# 画像ボリュームが空なら、イメージに同梱した初期画像をコピーしてから起動する
set -e

IMG_DIR="${APP_IMAGE_STORAGE_LOCAL_DIRECTORY:-/app/data/images}"
mkdir -p "$IMG_DIR"

if [ -z "$(ls -A "$IMG_DIR" 2>/dev/null)" ]; then
  echo "[entrypoint] 画像ディレクトリが空のため、初期画像をコピーします: $IMG_DIR"
  cp -R /app/seed/images/. "$IMG_DIR"/
fi

exec java -jar /app/app.jar "$@"
