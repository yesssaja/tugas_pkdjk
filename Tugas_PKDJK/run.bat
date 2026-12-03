@echo off
cd /d "%~dp0"
if not exist out mkdir out
echo [Build] Mengompilasi Java True P2P Chat...
powershell -NoProfile -Command "$files = Get-ChildItem -Recurse -Path 'src\main\java' -Filter '*.java' | ForEach-Object { $_.FullName }; javac -encoding UTF-8 -d out $files"
if errorlevel 1 (
    echo [ERROR] Kompilasi gagal!
    pause
    exit /b 1
)
if exist src\main\resources copy /Y src\main\resources\* out\ >nul
echo [Run] Menjalankan Java True P2P Chat...
start "" javaw -cp out com.p2pchat.Main
