@echo off
chcp 65001 >nul
REM ============================================================
REM 心屿 · 一键启动（跨平台路径，prod profile 关闭自动停机）
REM 启动前请确保已设置 DB_PASSWORD 等环境变量（见 README）
REM ============================================================

setlocal
cd /d "%~dp0"

REM 数据库口令从本地文件读取（该文件已 gitignore，不会提交到仓库）
if exist "backend\.db-password" (
  for /f "usebackq delims=" %%p in ("backend\.db-password") do set "DB_PASSWORD=%%p"
  echo 已从 backend\.db-password 读取数据库口令
) else (
  echo [警告] 未找到 backend\.db-password，请设置 DB_PASSWORD 环境变量
)

REM AI Key 从本地文件读取（该文件已 gitignore，不会提交到仓库）
if exist "backend\.ai-key" (
  for /f "usebackq delims=" %%k in ("backend\.ai-key") do set "AI_API_KEY=%%k"
  echo 已从 backend\.ai-key 读取 AI Key
) else (
  echo [提示] 未找到 backend\.ai-key，AI 对话功能将不可用
)

set "JAR=backend\target\assistant-0.0.1-SNAPSHOT.jar"
if not exist "%JAR%" (
  echo [错误] 找不到 jar：%JAR%
  echo         请先运行 build.bat 构建
  exit /b 1
)

REM 若系统 JAVA_HOME 是 JDK 8，这里尝试切到 JDK 21
if exist "C:\Program Files\Java\jdk-21\bin\java.exe" (
  set "JAVA_EXE=C:\Program Files\Java\jdk-21\bin\java.exe"
) else (
  set "JAVA_EXE=java"
)

echo 正在启动心屿，端口 1236...
echo 提示：请确保已设置 DB_PASSWORD / AI_API_KEY / JWT_SECRET 环境变量
echo.

"%JAVA_EXE%" -jar "%JAR%" --spring.profiles.active=prod

endlocal
