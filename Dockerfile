# syntax=docker/dockerfile:1
# GrowLibrary（InternalBooks）アプリのイメージ
# - 本番: GitHub Actions（arm64ランナー）がビルドして GHCR へ push する
# - 開発: docker compose --profile app up --build でローカルビルドする
# リポジトリ直下をビルドコンテキストにすること

# ---------- ビルド ----------
FROM eclipse-temurin:21-jdk AS build
WORKDIR /workspace

# 依存関係だけ先に取得してキャッシュを効かせる
COPY InternalBooks/gradlew InternalBooks/settings.gradle InternalBooks/build.gradle InternalBooks/gradle.properties ./
COPY InternalBooks/gradle ./gradle
# Windows で CRLF のまま clone されていても動くように、改行を LF に直す
RUN sed -i 's/\r$//' gradlew && chmod +x gradlew && ./gradlew dependencies --no-daemon > /dev/null

# ソースをコピーしてJARを作る（テストはCIの別ジョブで実行する）
COPY InternalBooks/src ./src
RUN ./gradlew bootJar --no-daemon -x test && cp build/libs/*.jar /workspace/app.jar

# ---------- 実行 ----------
FROM eclipse-temurin:21-jre

# ヘルスチェック用の curl
RUN apt-get update && apt-get install -y --no-install-recommends curl \
    && rm -rf /var/lib/apt/lists/*

# root以外のユーザーで動かす
RUN groupadd --system app && useradd --system --gid app --home-dir /app app

WORKDIR /app
COPY --from=build /workspace/app.jar /app/app.jar
# 書籍画像とボタン用アイコンの初期データ（画像ボリュームが空のときだけコピーする）
COPY InternalBooks/src/main/resources/static/images /app/seed/images
COPY --chmod=755 docker/app-entrypoint.sh /app/entrypoint.sh
RUN sed -i 's/\r$//' /app/entrypoint.sh \
    && mkdir -p /app/data/images && chown -R app:app /app/data

ENV TZ=Asia/Tokyo \
    APP_IMAGE_STORAGE_LOCAL_DIRECTORY=/app/data/images \
    JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=70 -XX:+UseSerialGC -Duser.timezone=Asia/Tokyo"

USER app
EXPOSE 8080

HEALTHCHECK --interval=30s --timeout=5s --start-period=90s --retries=3 \
  CMD curl -fsS http://localhost:8080/actuator/health || exit 1

ENTRYPOINT ["/app/entrypoint.sh"]
