@echo off
REM Tomcat 10.1 startup hook (Windows local setup)
REM Place this file in %CATALINA_HOME%\bin\setenv.bat and place applicationinsights-agent-3.7.10.jar + applicationinsights.json in C:\azure\

set AGENT_JAR=C:\azure\applicationinsights-agent-3.7.10.jar

if defined APPLICATIONINSIGHTS_CONNECTION_STRING (
    if exist "%AGENT_JAR%" (
        set "CATALINA_OPTS=%CATALINA_OPTS% -javaagent:%AGENT_JAR%"
        echo [OrderPulse] Application Insights Java Agent 3.7.10 attached.
    )
)
