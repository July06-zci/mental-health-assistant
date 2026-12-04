@echo off
chcp 65001 >nul
REM ============================================================
REM 心屿 · 一键构建脚本（Windows）
REM 作用：前端 build -> 清空并复制 dist 到后端 static -> 后端 package
REM 产出：backend/target/assistant-0.0.1-SNAPSHOT.jar（单 jar 含前端）
REM ============================================================

setlocal
cd /d "%~dp0"

echo.
echo [1/4] 检查 JDK 21...
java -version 2>&1 | findstr "21" >nul
if errorlevel 1 (
  echo   [警告] 当前 java 不是 21，尝试设置 JAVA_HOME...
  if exist "C:\Program Files\Java\jdk-21" set "JAVA_HOME=C:\Program Files\Java\jdk-21"
)

echo [2/4] 构建前端...
cd frontend
call npm run build
if errorlevel 1 (
  echo   [错误] 前端构建失败
  exit /b 1
)
cd ..

echo [3/4] 同步前端产物到后端 static（先清空，避免旧 hash 堆积）...
if exist "backend\src\main\resources\static" rmdir /s /q "backend\src\main\resources\static"
mkdir "backend\src\main\resources\static"
xcopy /e /y /q "frontend\dist\*" "backend\src\main\resources\static\" >nul
if errorlevel 1 (
  echo   [错误] 复制前端产物失败
  exit /b 1
)

echo [4/4] 打包后端 jar...
cd backend
call mvnw.cmd package -DskipTests
if errorlevel 1 (
  echo   [错误] 后端打包失败
  exit /b 1
)
cd ..

echo.
echo ============================================================
echo   构建完成！
echo   jar 位置：backend\target\assistant-0.0.1-SNAPSHOT.jar
echo   运行方式：双击 start.bat，或
echo   java -jar backend\target\assistant-0.0.1-SNAPSHOT.jar --spring.profiles.active=prod
echo ============================================================
endlocal
