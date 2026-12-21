@echo off
setlocal
cd /d "%~dp0"
if exist "build\install\MathVisualisation\bin\MathVisualisation.bat" (
    call "build\install\MathVisualisation\bin\MathVisualisation.bat"
) else (
    call gradlew.bat run
)
if errorlevel 1 pause
