#!/usr/bin/env bash
# ============================================================
# 心屿 · 一键构建脚本（Linux / macOS / Git Bash）
# 作用：前端 build -> 清空并复制 dist 到后端 static -> 后端 package
# ============================================================

set -e
cd "$(dirname "$0")"

echo "[1/4] 检查 JDK..."
java -version 2>&1 | head -n 1

echo "[2/4] 构建前端..."
(cd frontend && npm run build)

echo "[3/4] 同步前端产物到后端 static（先清空，避免旧 hash 堆积）..."
rm -rf backend/src/main/resources/static
mkdir -p backend/src/main/resources/static
cp -r frontend/dist/. backend/src/main/resources/static/

echo "[4/4] 打包后端 jar..."
(cd backend && ./mvnw package -DskipTests)

echo ""
echo "============================================================"
echo "  构建完成！"
echo "  jar 位置：backend/target/assistant-0.0.1-SNAPSHOT.jar"
echo "  运行：java -jar backend/target/assistant-0.0.1-SNAPSHOT.jar --spring.profiles.active=prod"
echo "============================================================"
