@echo off
setlocal

echo.
echo =================================================
echo   Smart Job Tracker - Build ^& Run
echo =================================================

set "APP_PORT=%PORT%"
if "%APP_PORT%"=="" set "APP_PORT=8080"
set "APP_CP=target\classes;target\smart-job-tracker-1.0.jar"

where java >nul 2>nul
if errorlevel 1 (
    echo [ERROR] Java not found. Please install JDK 17+.
    pause
    exit /b 1
)

call mvn --version >nul 2>nul
if errorlevel 1 (
    echo [WARN] Maven not found. Using existing compiled classes and JAR.
    goto run_app
)

echo [INFO] Building project...
call mvn clean package -q

if errorlevel 1 (
    echo [ERROR] Build failed.
    pause
    exit /b 1
)

:run_app
if not exist target\smart-job-tracker-1.0.jar (
    echo [ERROR] target\smart-job-tracker-1.0.jar not found.
    echo [ERROR] Install Maven and run the build first.
    pause
    exit /b 1
)

echo [INFO] Starting server. Preferred URL: http://localhost:%APP_PORT%
echo.

set "PORT=%APP_PORT%"
java -cp "%APP_CP%" com.jobtracker.App
pause
