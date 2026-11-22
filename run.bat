@echo off
TITLE BBMP Digital Suggestion Box - Portal Launcher
color 0A

echo =======================================================================
echo   DIGITAL SUGGESTION BOX - BBMP CIVIC GOVERNANCE PORTAL
echo   Single Application Runtime: Spring Boot (demo profile)
echo =======================================================================
echo.

:: Detect Java
set JAVA_CMD=java
if exist "C:\Program Files\Java\jdk-26.0.1\bin\java.exe" (
    set JAVA_CMD="C:\Program Files\Java\jdk-26.0.1\bin\java.exe"
)

echo [1/3] Checking Java Runtime Environment...
%JAVA_CMD% -version >nul 2>&1
if %errorlevel% neq 0 (
    echo [ERROR] Java is not installed or not in PATH. Please install Java 17+ or JDK 26.
    pause
    exit /b 1
)
echo [OK] Java detected.

echo.
echo [2/3] Checking Maven...
set MVN_CMD=mvn
if exist "backend\mvnw.cmd" (
    set MVN_CMD=mvnw.cmd
)

echo.
echo [3/3] Starting BBMP Digital Suggestion Box Spring Boot on port 8080...
echo.
echo =======================================================================
echo   Server URL:      http://localhost:8080/index.html
echo   Citizen Login:   http://localhost:8080/citizen-login.html
echo   Official Portal: http://localhost:8080/official-login.html
echo   Admin Dashboard: http://localhost:8080/official-dashboard.html
echo.
echo   DEMO CREDENTIALS:
echo   - Citizen OTP: Enter mobile (e.g. 7483788227) - Instant Demo Simulator Banner
echo   - Official: admin@bbmp.gov.in / Admin@123
echo =======================================================================
echo.

start "" http://localhost:8080/citizen-login.html

cd backend
%MVN_CMD% spring-boot:run -Dspring-boot.run.profiles=demo
cd ..
pause
