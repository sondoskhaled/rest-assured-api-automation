@echo off
setlocal
pushd "%~dp0"

set "REPORT=target\site\allure-maven-plugin\index.html"

call mvn -version
if errorlevel 1 (
    popd
    exit /b 1
)

call mvn -B clean test %*
set "TEST_STATUS=%ERRORLEVEL%"

call mvn -B -q allure:report
if errorlevel 1 goto report_failed

if /i "%CI%"=="true" (
    echo CI detected: report generated at %REPORT% ^(not opened^).
) else (
    start "" "%REPORT%"
)
goto done

:report_failed
echo Allure report generation failed. 1>&2
if "%TEST_STATUS%"=="0" set "TEST_STATUS=1"

:done
popd
exit /b %TEST_STATUS%
