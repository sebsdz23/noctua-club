@echo off
REM =====================================================================
REM  Noctua Club - Base de datos
REM
REM  La instancia del proyecto corre como servicio automatico "MySQLNoctua"
REM  en 127.0.0.1:3307 y arranca sola con Windows. Este script solo verifica
REM  el estado y, si hace falta, lo inicia.
REM =====================================================================
setlocal

sc query MySQLNoctua >nul 2>&1
if errorlevel 1 (
    echo [INFO] El servicio MySQLNoctua no esta instalado en este equipo.
    echo        Consulta la seccion "Base de datos local" del README.md
    echo        o configura tu propio MySQL en application.properties.
    exit /b 1
)

sc query MySQLNoctua | findstr /C:"RUNNING" >nul
if not errorlevel 1 (
    echo [OK] MySQLNoctua ya esta en ejecucion en 127.0.0.1:3307.
    exit /b 0
)

echo [INFO] Iniciando el servicio MySQLNoctua...
echo        Este paso requiere una consola con permisos de administrador.

net start MySQLNoctua
if errorlevel 1 (
    echo [ERROR] No se pudo iniciar el servicio.
    echo         Abre PowerShell como administrador y ejecuta:
    echo             net start MySQLNoctua
    exit /b 1
)

echo [OK] MySQL disponible en 127.0.0.1:3307.
endlocal
