@echo off
rem ============================================================
rem  Restaura la base de datos reposteria_jee desde un respaldo .sql
rem  creado con scripts\backup-bd.bat.
rem
rem  CUIDADO: reemplaza los datos actuales de la base por los del respaldo.
rem  Antes de restaurar, detiene Tomcat (o cierra la aplicacion).
rem
rem  Uso:  scripts\restore-bd.bat respaldos\reposteria_jee_AAAAMMDD_HHMM.sql
rem ============================================================
setlocal

set "MYSQL_BIN=C:\Program Files\MySQL\MySQL Server 8.4\bin"
set "RAIZ=%~dp0.."
set "PROPS=%RAIZ%\src\main\resources\db.properties"
set "ARCHIVO=%~1"

if "%ARCHIVO%"=="" (
    echo Uso: scripts\restore-bd.bat ruta\del\respaldo.sql
    exit /b 1
)
if not exist "%ARCHIVO%" (
    echo ERROR: no existe el archivo "%ARCHIVO%"
    exit /b 1
)
if not exist "%MYSQL_BIN%\mysql.exe" (
    echo ERROR: no se encontro mysql.exe en "%MYSQL_BIN%".
    exit /b 1
)
if not exist "%PROPS%" (
    echo ERROR: no se encontro %PROPS%
    exit /b 1
)

set "DB_USER="
for /f "usebackq tokens=1,* delims==" %%a in (`findstr /b /c:"db.user=" /c:"db.password=" "%PROPS%"`) do (
    if "%%a"=="db.user" set "DB_USER=%%b"
    if "%%a"=="db.password" set "MYSQL_PWD=%%b"
)

echo.
echo Se reemplazaran los datos actuales de la base por los de:
echo   %ARCHIVO%
set /p "CONFIRMA=Escribe SI para continuar: "
if /i not "%CONFIRMA%"=="SI" (
    echo Cancelado. No se cambio nada.
    exit /b 1
)

"%MYSQL_BIN%\mysql.exe" -u %DB_USER% --default-character-set=utf8mb4 < "%ARCHIVO%"
if errorlevel 1 (
    echo ERROR: la restauracion fallo.
    exit /b 1
)
echo.
echo Base de datos restaurada correctamente. Vuelve a iniciar Tomcat.
endlocal
