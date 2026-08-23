@REM Maven Wrapper script for Windows
@echo off
setlocal

set MAVEN_PROJECTBASEDIR=%~dp0
set WRAPPER_JAR="%MAVEN_PROJECTBASEDIR%.mvn\wrapper\maven-wrapper.jar"
set WRAPPER_URL="https://repo.maven.apache.org/maven2/org/apache/maven/wrapper/maven-wrapper/3.2.0/maven-wrapper-3.2.0.jar"
set MAVEN_URL="https://repo.maven.apache.org/maven2/org/apache/maven/apache-maven/3.9.6/apache-maven-3.9.6-bin.zip"

if not exist %WRAPPER_JAR% (
    echo Downloading Maven Wrapper...
    powershell -Command "Invoke-WebRequest -Uri %WRAPPER_URL% -OutFile %WRAPPER_JAR% -UseBasicParsing"
)

set MAVEN_HOME=%MAVEN_PROJECTBASEDIR%.mvn\maven
if not exist "%MAVEN_HOME%\bin\mvn.cmd" (
    echo Downloading Maven...
    powershell -Command "Invoke-WebRequest -Uri '%MAVEN_URL%' -OutFile '%TEMP%\maven.zip' -UseBasicParsing; Expand-Archive -Path '%TEMP%\maven.zip' -DestinationPath '%MAVEN_PROJECTBASEDIR%.mvn' -Force; Rename-Item '%MAVEN_PROJECTBASEDIR%.mvn\apache-maven-3.9.6' 'maven'"
)

"%MAVEN_HOME%\bin\mvn.cmd" %*
