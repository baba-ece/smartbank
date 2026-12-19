@echo off
cd /d "%~dp0backend"
if exist "C:\Program Files\Microsoft\jdk-21.0.12.101-hotspot\bin\java.exe" (
    "C:\Program Files\Microsoft\jdk-21.0.12.101-hotspot\bin\java.exe" -jar target\smartbank-backend-1.0.0.jar
) else (
    "C:\Program Files\Java\jdk-26.0.2\bin\java.exe" --enable-native-access=ALL-UNNAMED -jar target\smartbank-backend-1.0.0.jar
)
pause
