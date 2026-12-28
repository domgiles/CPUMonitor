@echo off
setlocal
pushd "%~dp0" || exit /b 1
java -cp "..\lib\*" com.dom.cpumonitor.CPUMonitorMain %*
set "CPUMONITOR_EXIT=%ERRORLEVEL%"
popd
exit /b %CPUMONITOR_EXIT%
