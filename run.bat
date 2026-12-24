@echo off
setlocal
title HomeCare
cd /d "%~dp0"
set "COMPOSE=docker compose -f infra/docker-compose.yml --profile full"
set "STAMP=backend\target\.last-build"

echo [1/5] Kiem tra Docker...
where docker >nul 2>&1
if errorlevel 1 (
  echo Chua cai Docker Desktop.
  goto fail
)
docker info >nul 2>&1
if not errorlevel 1 goto docker_ready
echo       Dang mo Docker Desktop, vui long doi...
docker desktop start >nul 2>&1
set /a TRIES=0
:wait_docker
ping -n 6 127.0.0.1 >nul
docker info >nul 2>&1
if not errorlevel 1 goto docker_ready
set /a TRIES+=1
if %TRIES% lss 48 goto wait_docker
echo Docker Desktop khong khoi dong duoc. Hay mo bang tay roi chay lai.
goto fail
:docker_ready

echo [2/5] Kiem tra infra\.env...
if exist infra\.env goto env_ready
docker run --rm -v "%cd%:/work" -w /work python:3.12-slim python3 scripts/init-dev-env.py
if errorlevel 1 goto fail
:env_ready

rem Build when asked ("run.bat build"), when code changed since the last build, or when it was never built.
echo [3/5] Kiem tra ban build...
set "HEAD="
set "BUILT="
set "DIRTY="
for /f %%h in ('git rev-parse HEAD 2^>nul') do set "HEAD=%%h"
for /f "delims=" %%s in ('git status --porcelain -- backend frontend 2^>nul') do set "DIRTY=1"
if exist "%STAMP%" set /p BUILT=<"%STAMP%"
if /i "%~1"=="build" goto build
if not defined HEAD goto build
if defined DIRTY goto build
if not "%HEAD%"=="%BUILT%" goto build
echo       Code khong doi, bo qua build.
goto start

:build
echo       Dang build, lan dau se lau...
rem Maven and 22 running containers do not fit in 8 GB of Docker memory.
%COMPOSE% stop >nul 2>&1
rem Build in a private copy: the IDE also writes to target\classes and would break a shared Maven build.
docker run --rm -v "%cd%\backend:/work" -v homecare-m2:/root/.m2 maven:3.9-eclipse-temurin-25 sh -c "mkdir /build && tar -C /work --exclude=target -cf - . | tar -C /build -xf - && cd /build && mvn -B -ntp -DskipTests package && for j in */target/*-0.1.0-SNAPSHOT.jar; do mkdir -p /work/$(dirname $j) && cp $j /work/$j || exit 1; done"
if errorlevel 1 goto fail
%COMPOSE% build
if errorlevel 1 goto fail
if not exist backend\target mkdir backend\target
if defined HEAD >"%STAMP%" echo %HEAD%

:start
echo [4/5] Khoi dong he thong...
%COMPOSE% up -d
if errorlevel 1 (
  echo Neu loi bao cong dang bi dung, hay tat chuong trinh chiem cong do roi chay lai.
  goto fail
)
rem Garage bucket for uploads; safe to repeat.
rem Git Bash must not rewrite the container path /garage.
set "MSYS_NO_PATHCONV=1"
if exist "%ProgramFiles%\Git\bin\bash.exe" "%ProgramFiles%\Git\bin\bash.exe" scripts/init-storage.sh >nul 2>&1
if errorlevel 1 echo       Canh bao: chua tao duoc kho luu file, upload file co the loi.

echo [5/5] Doi cac service san sang...
set /a TRIES=0
:wait_app
curl -fs -o nul http://localhost:5173 && curl -fs -o nul http://localhost:8080/actuator/health && curl -fs -o nul http://localhost:8761/eureka/apps/IDENTITY-SERVICE && goto ready
set /a TRIES+=1
if %TRIES% geq 60 (
  echo Qua lau chua san sang. Trang thai hien tai:
  %COMPOSE% ps -a
  goto fail
)
ping -n 6 127.0.0.1 >nul
goto wait_app

:ready
echo.
echo Da chay xong: http://localhost:5173
echo Tai khoan: dev.admin  -  mat khau: HOMECARE_DEV_USER_PASSWORD trong infra\.env
echo Tat du an: stop.bat
start "" http://localhost:5173
pause
exit /b 0

:fail
echo.
echo Co loi, xem thong bao o tren.
pause
exit /b 1
