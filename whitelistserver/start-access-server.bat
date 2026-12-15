@echo off
rem OalgoCraft access server: launcher whitelist and admin panel on port 6767.
cd /d "%~dp0"
python oalgo_access.py %*
if errorlevel 1 pause
