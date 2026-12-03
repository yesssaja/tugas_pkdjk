@echo off
cd /d "%~dp0"
if not exist out mkdir out
echo [Build] Mengompilasi Java P2P Chat GUI...
javac -encoding UTF-8 -d out src\p2p\*.java
if errorlevel 1 (
    echo [ERROR] Kompilasi gagal!
    pause
    exit /b 1
)
echo [Run] Menjalankan Java P2P Chat GUI...
start "" javaw -cp out p2p.P2PChatApp
