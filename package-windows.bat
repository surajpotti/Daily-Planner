@echo off
setlocal
cd /d "%~dp0"

echo === Step 1/3: building the runnable jar ===
call mvnw.cmd clean package
if errorlevel 1 goto :fail

echo === Step 2/3: preparing input folder ===
if exist build-input rmdir /s /q build-input
mkdir build-input
copy /y target\daily-planner-fx-1.0.0.jar build-input\ >nul
if errorlevel 1 goto :fail

echo === Locating jpackage ===
set "JPACKAGE=jpackage"
where jpackage >nul 2>nul
if not errorlevel 1 goto :found
if defined JAVA_HOME if exist "%JAVA_HOME%\bin\jpackage.exe" set "JPACKAGE=%JAVA_HOME%\bin\jpackage.exe"
"%JPACKAGE%" --version >nul 2>nul
if not errorlevel 1 goto :found
rem Ask the Java that is running Maven where its home folder is
set "JH="
for /f "tokens=2 delims==" %%i in ('java -XshowSettings:properties -version 2^>^&1 ^| findstr /c:"java.home"') do set "JH=%%i"
if defined JH set "JH=%JH:~1%"
if defined JH if exist "%JH%\bin\jpackage.exe" set "JPACKAGE=%JH%\bin\jpackage.exe"
"%JPACKAGE%" --version >nul 2>nul
if errorlevel 1 goto :nojpackage

:found
echo Using: %JPACKAGE%
echo === Step 3/3: creating the Windows app with jpackage ===
if exist dist rmdir /s /q dist
"%JPACKAGE%" --type app-image --name "Daily Planner" --app-version 1.0.0 ^
  --input build-input --main-jar daily-planner-fx-1.0.0.jar --main-class com.planner.Launcher ^
  --add-modules java.se,jdk.unsupported --dest dist
if errorlevel 1 goto :fail

echo.
echo Done.
echo   Runnable jar : target\daily-planner-fx-1.0.0.jar
echo   Windows app  : dist\Daily Planner\Daily Planner.exe
pause
exit /b 0

:nojpackage
echo.
echo The jar was built (target\daily-planner-fx-1.0.0.jar) but jpackage was not found.
echo jpackage comes with a full JDK 17 or newer, not a JRE.
echo Install a JDK (for example Eclipse Temurin 21 from https://adoptium.net), reopen this window, and run the script again.
pause
exit /b 1

:fail
echo.
echo Something failed. Read the error message above, then copy it to Claude.
pause
exit /b 1
