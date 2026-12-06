#!/usr/bin/env sh
# Tomcat 10.1 startup hook (Linux / Docker / Azure App Service)
# Attaches the Azure Monitor OpenTelemetry Java Agent when APPLICATIONINSIGHTS_CONNECTION_STRING is set.

AGENT_JAR="/opt/azure/applicationinsights-agent-3.7.10.jar"

if [ -n "$APPLICATIONINSIGHTS_CONNECTION_STRING" ] && [ -f "$AGENT_JAR" ]; then
    export CATALINA_OPTS="$CATALINA_OPTS -javaagent:$AGENT_JAR"
    echo "[OrderPulse] Application Insights Java Agent 3.7.10 attached."
else
    echo "[OrderPulse] Application Insights Java Agent skipped (APPLICATIONINSIGHTS_CONNECTION_STRING not set)."
fi
