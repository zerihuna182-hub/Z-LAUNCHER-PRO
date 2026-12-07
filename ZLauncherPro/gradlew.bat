@echo off
rem Z-LAUNCHER PRO wrapper launcher (see ./gradlew for details).
setlocal
set "APP_HOME=%~dp0"
set "WRAPPER_JAR=%APP_HOME%gradle\wrapper\gradle-wrapper.jar"

if not exist "%WRAPPER_JAR%" (
  where gradle >nul 2>nul
  if errorlevel 1 (
    echo gradle-wrapper.jar is missing and no "gradle" command was found.
    echo Open this folder in Android Studio and let it sync, or install Gradle 8.7+ and run:
    echo     gradle wrapper --gradle-version 8.7
    exit /b 1
  )
  echo gradle-wrapper.jar missing - generating it with the Gradle found on PATH...
  pushd "%APP_HOME%"
  call gradle wrapper --gradle-version 8.7 --distribution-type bin
  if errorlevel 1 (
    popd
    exit /b 1
  )
  popd
  call "%APP_HOME%gradlew.bat" %*
  exit /b
)

if defined JAVA_HOME (set "JAVACMD=%JAVA_HOME%\bin\java.exe") else (set "JAVACMD=java.exe")
"%JAVACMD%" -Dorg.gradle.appname=gradlew -classpath "%WRAPPER_JAR%" org.gradle.wrapper.GradleWrapperMain %*
exit /b %ERRORLEVEL%
