@echo off
title HomeCare - stop
cd /d "%~dp0"
docker compose -f infra/docker-compose.yml --profile full stop
if errorlevel 1 (echo Co loi, xem thong bao o tren.) else (echo Da tat. Du lieu van duoc giu lai.)
pause
